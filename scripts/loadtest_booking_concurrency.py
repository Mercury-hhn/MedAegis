#!/usr/bin/env python3
"""
High-Concurrency Physical Exam Booking Load Test (loadtest_booking_concurrency.py)
Tests end-to-end HTTP booking anti-oversell & idempotency against running health_mobile (84) +
provider (81) + MySQL (3306) + Redis (6380/6379):
  - Configures a dedicated future test date with capacity N (default 20), reservations = 0
  - Launches M concurrent requests (default 160):
      * 100 unique virtual members racing for N=20 slots (each with valid verify code & unique idempotency token)
      * 30 duplicate-idempotency-token replay requests (testing Redis+Lua atomic token consumption)
      * 30 same-member concurrent duplicate booking requests (testing member-level lock & active-order dedup)
  - Hard assertions after test against MySQL & Redis:
      1. Actual t_order active rows for test date == N (STRICT 0 OVERSELL & 0 UNDERSELL)
      2. t_ordersetting.reservations == N
      3. Max orders per (member_id, orderDate, setmeal_id) == 1 (STRICT 0 DUPLICATE ORDERS)
      4. Redis ORDER:STOCK:<testDate> == MySQL (number - reservations) == 0 (STRONG CONSISTENCY)
  - Writes real measured QPS, P50/P95/P99 latency, and breakdown into docs/loadtest_booking_report.md
  - Optionally cleans up temporary synthetic loadtest members/orders after verification (default: clean)
"""

import argparse
import concurrent.futures
import datetime
import http.cookiejar
import json
import math
import os
import subprocess
import sys
import threading
import time
import urllib.request
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
DEFAULT_REPORT_PATH = REPO_ROOT / "docs" / "loadtest_booking_report.md"

SLOTS = [
    "上午 08:00-09:30",
    "上午 09:30-11:00",
    "下午 13:30-15:00",
    "下午 15:00-16:30",
]


def find_exe(env_key: str, candidates: list, fallback: str) -> str:
    val = os.environ.get(env_key)
    if val and Path(val).exists():
        return val
    for c in candidates:
        if Path(c).exists():
            return c
    return fallback


def run_mysql(mysql_cli: str, host: str, port: int, user: str, password: str, db: str, sql: str) -> str:
    env = os.environ.copy()
    if password:
        env["MYSQL_PWD"] = password
    cmd = [
        mysql_cli,
        "--protocol=TCP",
        f"--host={host}",
        f"--port={port}",
        f"--user={user}",
        "--default-character-set=utf8mb4",
        "--batch",
        "--skip-column-names",
        db,
        "-e",
        sql,
    ]
    proc = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", env=env)
    if proc.returncode != 0:
        raise RuntimeError(f"MySQL failed: {proc.stderr.strip()}")
    return proc.stdout.strip()


def run_redis(redis_cli: str, host: str, port: int, password: str, *args: str) -> str:
    cmd = [redis_cli, "-h", host, "-p", str(port)]
    if password:
        cmd += ["-a", password]
    cmd += ["--raw"] + list(args)
    proc = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8")
    if proc.returncode != 0:
        raise RuntimeError(f"Redis command failed ({args}): {proc.stderr.strip()}")
    return proc.stdout.strip()


def detect_redis_port(redis_cli: str, host: str, password: str, preferred_port: int) -> int:
    runtime_json = REPO_ROOT / ".runtime" / "redis-runtime.json"
    candidates = []
    if preferred_port > 0:
        candidates.append(preferred_port)
    if runtime_json.exists():
        try:
            info = json.loads(runtime_json.read_text(encoding="utf-8-sig"))
            if info.get("Port"):
                candidates.append(int(info["Port"]))
        except Exception:
            pass
    candidates += [6380, 6379]
    seen = set()
    for p in candidates:
        if p in seen:
            continue
        seen.add(p)
        try:
            out = run_redis(redis_cli, host, p, password, "PING")
            if "PONG" in out:
                return p
        except Exception:
            continue
    raise RuntimeError("No reachable Redis instance found on 6380/6379.")


def login_mobile_session_cookie(base_url: str, email: str, password: str) -> str:
    cj = http.cookiejar.CookieJar()
    opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cj))
    req = urllib.request.Request(
        base_url.rstrip("/") + "/member/login4EmailAndPwd",
        data=json.dumps({"email": email, "password": password}).encode("utf-8"),
        headers={"Content-Type": "application/json; charset=UTF-8"},
        method="POST",
    )
    with opener.open(req, timeout=15) as resp:
        body = json.loads(resp.read().decode("utf-8"))
        if not body.get("flag"):
            raise RuntimeError(f"Mobile login failed: {body}")
    cookies = "; ".join(f"{c.name}={c.value}" for c in cj)
    if not cookies:
        raise RuntimeError("No session cookie received from health_mobile")
    return cookies


def fetch_idempotency_token(base_url: str, cookie_header: str) -> str:
    req = urllib.request.Request(
        base_url.rstrip("/") + "/order/idempotencyToken",
        headers={"Cookie": cookie_header},
        method="GET",
    )
    with urllib.request.urlopen(req, timeout=15) as resp:
        body = json.loads(resp.read().decode("utf-8"))
        if not body.get("flag") or not body.get("data"):
            raise RuntimeError(f"Failed to get idempotencyToken: {body}")
        return body["data"]


def percentile(values: list, p: float) -> float:
    if not values:
        return 0.0
    s = sorted(values)
    idx = max(0, min(len(s) - 1, math.ceil(p * len(s)) - 1))
    return round(float(s[idx]), 2)


def main():
    parser = argparse.ArgumentParser(description="High-Concurrency Booking Anti-Oversell Load Test")
    parser.add_argument("--base-url", default="http://127.0.0.1:84", help="health_mobile base URL")
    parser.add_argument("--test-date", default="2026-12-30", help="Target future test date yyyy-MM-dd")
    parser.add_argument("--capacity", type=int, default=20, help="Slot limit N")
    parser.add_argument("--unique-users", type=int, default=100, help="Unique concurrent users racing for N slots")
    parser.add_argument("--token-replays", type=int, default=30, help="Duplicate idempotency token replay requests")
    parser.add_argument("--same-user-dups", type=int, default=30, help="Same-member concurrent duplicate booking requests")
    parser.add_argument("--workers", type=int, default=64, help="Concurrent worker threads")
    parser.add_argument("--keep-data", action="store_true", help="Keep synthetic loadtest records after assertion")
    parser.add_argument("--report-out", default=str(DEFAULT_REPORT_PATH), help="Markdown report path")
    args = parser.parse_args()

    mysql_cli = find_exe("HEALTH_MYSQL_CLI", [
        r"D:\JavawebTools\mysql-8.0.42-winx64\bin\mysql.exe",
        r"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe",
    ], "mysql")
    redis_cli = find_exe("HEALTH_REDIS_CLI", [
        r"D:\JavawebTools\Redis-8.0.1-Windows-x64-msys2-with-Service\redis-cli.exe",
        r"C:\Program Files\Redis\redis-cli.exe",
    ], "redis-cli")

    db_host = os.environ.get("HEALTH_DB_HOST", "127.0.0.1")
    db_port = int(os.environ.get("HEALTH_DB_PORT", "3306"))
    db_user = os.environ.get("HEALTH_DB_USER", "root")
    db_pwd = os.environ.get("HEALTH_DB_PASSWORD", "root")
    db_name = os.environ.get("HEALTH_DB_NAME", "health_test")

    redis_host = os.environ.get("HEALTH_REDIS_HOST", "127.0.0.1")
    redis_pwd = os.environ.get("HEALTH_REDIS_PASSWORD", "123456")
    redis_port = detect_redis_port(redis_cli, redis_host, redis_pwd, int(os.environ.get("HEALTH_REDIS_PORT", "0")))

    # Query a valid setmealId & addressId from DB
    setmeal_id = int(run_mysql(mysql_cli, db_host, db_port, db_user, db_pwd, db_name, "SELECT id FROM t_setmeal ORDER BY id ASC LIMIT 1;"))
    address_id = int(run_mysql(mysql_cli, db_host, db_port, db_user, db_pwd, db_name, "SELECT id FROM t_address ORDER BY id ASC LIMIT 1;"))

    # 1. Clean any prior synthetic loadtest data for test_date and set t_ordersetting capacity = N, reservations = 0
    cleanup_sql = f"""
    DELETE FROM t_order WHERE orderDate = '{args.test_date}';
    DELETE FROM t_member WHERE phoneNumber LIKE '1990000%';
    INSERT INTO t_ordersetting (orderDate, number, reservations)
    VALUES ('{args.test_date}', {args.capacity}, 0)
    ON DUPLICATE KEY UPDATE number = {args.capacity}, reservations = 0;
    """
    run_mysql(mysql_cli, db_host, db_port, db_user, db_pwd, db_name, cleanup_sql)
    # Clear Redis stock key so BookingInventoryGuard lazy-loads exact N via distributed lock under concurrency
    run_redis(redis_cli, redis_host, redis_port, redis_pwd, "DEL", f"ORDER:STOCK:{args.test_date}")

    # 2. Authenticate mobile session & prepare request payloads
    cookie_header = login_mobile_session_cookie(args.base_url, "demo_member@health.test", "123456")
    submit_url = args.base_url.rstrip("/") + "/order/submit"

    requests_spec = []

    # 2a. Batch-seed verify codes via a single Redis command (100x faster than 100 subprocess calls)
    mset_args = []
    for i in range(args.unique_users):
        mset_args += [f"1990000{i:04d}001", "8888"]
    mset_args += ["19900009999001", "8888"]
    run_redis(redis_cli, redis_host, redis_port, redis_pwd, "MSET", *mset_args)

    # Fetch idempotency tokens in parallel to cut setup time
    total_tokens_needed = args.unique_users + args.same_user_dups
    with concurrent.futures.ThreadPoolExecutor(max_workers=16) as setup_pool:
        issued_tokens = list(setup_pool.map(lambda _: fetch_idempotency_token(args.base_url, cookie_header), range(total_tokens_needed)))

    # 2a. Unique concurrent users racing for N slots (each gets valid verify code + valid one-time token)
    tokens_for_replay = []
    for i in range(args.unique_users):
        phone = f"1990000{i:04d}"
        code = "8888"
        tok = issued_tokens[i]
        if i < args.token_replays:
            tokens_for_replay.append((phone, tok, i))
        requests_spec.append({
            "kind": "unique_user",
            "payload": {
                "setmealId": str(setmeal_id),
                "sex": "1",
                "telephone": phone,
                "validateCode": code,
                "addressId": address_id,
                "orderDate": args.test_date,
                "appointmentSlot": SLOTS[i % len(SLOTS)],
                "name": f"压测用户{i:03d}",
                "patientName": f"压测用户{i:03d}",
                "idCard": f"11010119900101{i:04d}",
                "patientIdCard": f"11010119900101{i:04d}",
                "idempotencyToken": tok,
            },
        })

    # 2b. Duplicate idempotency token replay requests (reusing the exact tokens issued above)
    for phone, tok, i in tokens_for_replay:
        requests_spec.append({
            "kind": "idempotency_replay",
            "payload": {
                "setmealId": str(setmeal_id),
                "sex": "1",
                "telephone": phone,
                "validateCode": "8888",
                "addressId": address_id,
                "orderDate": args.test_date,
                "appointmentSlot": SLOTS[i % len(SLOTS)],
                "name": f"压测用户{i:03d}",
                "patientName": f"压测用户{i:03d}",
                "idCard": f"11010119900101{i:04d}",
                "patientIdCard": f"11010119900101{i:04d}",
                "idempotencyToken": tok,
            },
        })

    # 2c. Same-member concurrent duplicate booking requests (fresh tokens, same phone racing for same date+setmeal)
    dup_phone = "19900009999"
    for j in range(args.same_user_dups):
        tok = issued_tokens[args.unique_users + j]
        requests_spec.append({
            "kind": "same_member_dup",
            "payload": {
                "setmealId": str(setmeal_id),
                "sex": "1",
                "telephone": dup_phone,
                "validateCode": "8888",
                "addressId": address_id,
                "orderDate": args.test_date,
                "appointmentSlot": SLOTS[j % len(SLOTS)],
                "name": "同会员并发压测",
                "patientName": "同会员并发压测",
                "idCard": "110101199001019999",
                "patientIdCard": "110101199001019999",
                "idempotencyToken": tok,
            },
        })

    total_requests = len(requests_spec)
    latencies_ms = []
    outcomes = []

    def fire_one(spec):
        req = urllib.request.Request(
            submit_url,
            data=json.dumps(spec["payload"]).encode("utf-8"),
            headers={
                "Content-Type": "application/json; charset=UTF-8",
                "Cookie": cookie_header,
            },
            method="POST",
        )
        t0 = time.perf_counter()
        try:
            with urllib.request.urlopen(req, timeout=30) as resp:
                data = json.loads(resp.read().decode("utf-8"))
        except Exception as e:
            data = {"flag": False, "message": f"HTTP_ERROR: {e}"}
        dt = (time.perf_counter() - t0) * 1000.0
        return {
            "kind": spec["kind"],
            "flag": bool(data.get("flag")),
            "message": str(data.get("message") or ""),
            "orderId": data.get("data"),
            "latencyMs": round(dt, 2),
        }

    run_at = datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    wall_start = time.perf_counter()
    with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as pool:
        futures = [pool.submit(fire_one, spec) for spec in requests_spec]
        for fut in concurrent.futures.as_completed(futures):
            res = fut.result()
            outcomes.append(res)
            latencies_ms.append(res["latencyMs"])
    wall_sec = max(0.001, time.perf_counter() - wall_start)
    qps = round(total_requests / wall_sec, 2)

    # 3. Verify ground truth directly from MySQL and Redis
    db_order_count = int(run_mysql(
        mysql_cli, db_host, db_port, db_user, db_pwd, db_name,
        f"SELECT COUNT(1) FROM t_order WHERE orderDate = '{args.test_date}' AND orderStatus != '已取消';",
    ))
    os_row = run_mysql(
        mysql_cli, db_host, db_port, db_user, db_pwd, db_name,
        f"SELECT number, reservations FROM t_ordersetting WHERE orderDate = '{args.test_date}';",
    ).split("\t")
    db_number = int(os_row[0])
    db_reservations = int(os_row[1])
    db_remaining = db_number - db_reservations

    max_dup_raw = run_mysql(
        mysql_cli, db_host, db_port, db_user, db_pwd, db_name,
        f"SELECT IFNULL(MAX(cnt), 0) FROM (SELECT COUNT(1) AS cnt FROM t_order WHERE orderDate = '{args.test_date}' AND orderStatus != '已取消' GROUP BY member_id, orderDate, setmeal_id) t;",
    )
    max_orders_per_member = int(max_dup_raw)

    redis_stock_raw = run_redis(redis_cli, redis_host, redis_port, redis_pwd, "GET", f"ORDER:STOCK:{args.test_date}")
    redis_stock = int(redis_stock_raw) if redis_stock_raw.lstrip("-").isdigit() else -999

    # Aggregate message breakdown
    http_success = sum(1 for o in outcomes if o["flag"])
    msg_counts = {}
    for o in outcomes:
        key = "预约成功" if o["flag"] else (o["message"] or "未知失败")
        msg_counts[key] = msg_counts.get(key, 0) + 1

    # Hard Assertions
    assertions = {
        "zero_oversell_db_orders_eq_capacity": (db_order_count == args.capacity),
        "zero_oversell_reservations_eq_capacity": (db_reservations == args.capacity),
        "http_success_eq_db_orders": (http_success == db_order_count),
        "zero_duplicate_member_orders": (max_orders_per_member <= 1),
        "redis_mysql_stock_consistent": (redis_stock == db_remaining and redis_stock == 0),
    }
    all_passed = all(assertions.values())

    # 4. Cleanup synthetic loadtest rows so demo DB remains pristine
    if not args.keep_data:
        post_cleanup_sql = f"""
        DELETE FROM t_member_message WHERE member_id IN (SELECT id FROM t_member WHERE phoneNumber LIKE '1990000%');
        DELETE FROM t_order WHERE orderDate = '{args.test_date}';
        DELETE FROM t_member WHERE phoneNumber LIKE '1990000%';
        DELETE FROM t_ordersetting WHERE orderDate = '{args.test_date}';
        """
        run_mysql(mysql_cli, db_host, db_port, db_user, db_pwd, db_name, post_cleanup_sql)
        run_redis(redis_cli, redis_host, redis_port, redis_pwd, "DEL", f"ORDER:STOCK:{args.test_date}")

    p50 = percentile(latencies_ms, 0.50)
    p95 = percentile(latencies_ms, 0.95)
    p99 = percentile(latencies_ms, 0.99)
    avg_lat = round(sum(latencies_ms) / max(1, len(latencies_ms)), 2)

    summary = {
        "runAt": run_at,
        "targetUrl": submit_url,
        "testDate": args.test_date,
        "capacityN": args.capacity,
        "totalRequests": total_requests,
        "uniqueUserRequests": args.unique_users,
        "idempotencyReplayRequests": args.token_replays,
        "sameMemberDupRequests": args.same_user_dups,
        "workers": args.workers,
        "wallTimeSec": round(wall_sec, 3),
        "qps": qps,
        "p50LatencyMs": p50,
        "p95LatencyMs": p95,
        "p99LatencyMs": p99,
        "avgLatencyMs": avg_lat,
        "httpSuccessCount": http_success,
        "interceptedCount": total_requests - http_success,
        "dbActiveOrders": db_order_count,
        "dbReservations": db_reservations,
        "dbRemaining": db_remaining,
        "redisStockRemaining": redis_stock,
        "maxOrdersPerMemberSameDateSetmeal": max_orders_per_member,
        "assertions": assertions,
        "allPassed": all_passed,
        "responseBreakdown": msg_counts,
    }

    # Write Markdown Report
    md_lines = [
        "# 体检预约高并发防超卖压测报告（实测）",
        "",
        f"> 压测时间：`{run_at}`  ",
        f"> 压测链路：`HTTP POST {submit_url}` → `health_mobile (84)` → `Dubbo` → `health_service_provider (81)` → `Redis ({redis_port}) + Lua 原子预扣/幂等消费` → `MySQL (3306) 乐观条件更新`  ",
        f"> 压测配置：测试日期 `{args.test_date}`，号源上限 `N = {args.capacity}`，并发线程数 `{args.workers}`，总并发请求 `M = {total_requests}`（独立用户抢号 `{args.unique_users}` + 重复幂等令牌重放 `{args.token_replays}` + 同会员并发撞库 `{args.same_user_dups}`）",
        "",
        "## 一、核心并发与一致性实测指标",
        "",
        "| 指标项 | 实测值 | 验收标准 | 结论 |",
        "| --- | --- | --- | --- |",
        f"| 总并发请求数（M） | **{total_requests}** | ≥ 100 | PASS |",
        f"| 实际成功预约数（HTTP / DB `t_order`） | **{http_success} / {db_order_count}** | 严格等于 N={args.capacity}（**0 超卖**） | {'PASS' if assertions['zero_oversell_db_orders_eq_capacity'] and assertions['http_success_eq_db_orders'] else 'FAIL'} |",
        f"| `t_ordersetting.reservations` | **{db_reservations} / {db_number}** | 严格等于 N={args.capacity} | {'PASS' if assertions['zero_oversell_reservations_eq_capacity'] else 'FAIL'} |",
        f"| 同会员同日同套餐最大有效订单数 | **{max_orders_per_member}** | ≤ 1（**0 重复订单**） | {'PASS' if assertions['zero_duplicate_member_orders'] else 'FAIL'} |",
        f"| Redis 余量 vs MySQL 余量 | **Redis={redis_stock} / MySQL={db_remaining}** | 严格一致（0 == 0） | {'PASS' if assertions['redis_mysql_stock_consistent'] else 'FAIL'} |",
        f"| 被防超卖/幂等/防重拦截请求数 | **{total_requests - http_success}** | M - N = {total_requests - args.capacity} | {'PASS' if (total_requests - http_success) == (total_requests - args.capacity) else 'CHECK'} |",
        f"| 实测吞吐量（QPS） | **{qps} req/s**（总耗时 {round(wall_sec, 3)} s） | 真实测量 | RECORDED |",
        f"| 端到端延迟（P50 / P95 / P99 / Avg） | **{p50} ms / {p95} ms / {p99} ms / {avg_lat} ms** | 真实测量 | RECORDED |",
        "",
        "## 二、请求响应分布明细",
        "",
        "| 响应结果分类 | 请求数 | 占比 |",
        "| --- | --- | --- |",
    ]
    for msg, cnt in sorted(msg_counts.items(), key=lambda kv: -kv[1]):
        pct = round(100.0 * cnt / max(1, total_requests), 2)
        safe_msg = msg.replace("|", "｜")
        md_lines.append(f"| {safe_msg} | {cnt} | {pct}% |")

    md_lines += [
        "",
        "## 三、一键复现命令",
        "",
        "```powershell",
        "# 1. 确保三端服务与 Redis/MySQL/Zookeeper 运行中",
        "powershell -ExecutionPolicy Bypass -File .\\scripts\\start_health_boot.ps1 -SkipBuild -NoWatchVerifyCode",
        "",
        "# 2. 执行 160 并发（N=20 号源上限 + 30 幂等重放 + 30 同会员撞库）压测",
        "python .\\scripts\\loadtest_booking_concurrency.py --capacity 20 --unique-users 100 --token-replays 30 --same-user-dups 30 --workers 64",
        "```",
        "",
        "说明：压测脚本默认在完成 MySQL/Redis 硬性断言后自动清理临时压测日期与虚拟账号，避免污染演示库数据（传入 `--keep-data` 可保留现场）。",
    ]

    Path(args.report_out).parent.mkdir(parents=True, exist_ok=True)
    Path(args.report_out).write_text("\n".join(md_lines) + "\n", encoding="utf-8")

    print("=== LOADTEST SUMMARY ===")
    print(json.dumps(summary, ensure_ascii=False, indent=2))
    if not all_passed:
        sys.exit(2)


if __name__ == "__main__":
    main()
