const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');

const root = 'D:/biyesheji/yiliao/health_boot';
const outDir = path.join(root, 'test-results', 'backend-responsive-full');
fs.mkdirSync(outDir, { recursive: true });

const desktopViewport = { width: 1440, height: 1024 };
const mobileViewport = { width: 390, height: 844 };
const backendPages = [
  'address.html',
  'advice_audit.html',
  'ai_governance.html',
  'booking.html',
  'checkgroup.html',
  'checkitem.html',
  'consult_manage.html',
  'followup_workbench.html',
  'food.html',
  'intervention_control.html',
  'intervention_scheme.html',
  'map.html',
  'notification_manage.html',
  'ordersetting.html',
  'peopleclass.html',
  'report_age.html',
  'report_audit.html',
  'report_health_metrics.html',
  'report_interpretation.html',
  'report_manager.html',
  'report_member.html',
  'report_person.html',
  'resource_manage.html',
  'sport.html',
  'syslog.html',
  'system_setting.html'
];

function sanitize(name) {
  return name.replace(/[^a-zA-Z0-9-_]+/g, '-');
}

function shouldIgnoreConsoleText(text) {
  return text.indexOf('[Vue warn]: Unknown custom element: <el-') !== -1;
}

function shouldIgnoreResponse(url) {
  return url.endsWith('/favicon.ico');
}

async function attachCollectors(page, bucket, label, state) {
  page.on('console', (msg) => {
    if (msg.type() === 'error') {
      const text = msg.text();
      if (!shouldIgnoreConsoleText(text)) {
        bucket.push(label + ' [' + state.currentPage + '] console: ' + text);
      }
    }
  });

  page.on('pageerror', (err) => {
    bucket.push(label + ' [' + state.currentPage + '] pageerror: ' + err.message);
  });

  page.on('response', (res) => {
    if (res.status() >= 400 && !shouldIgnoreResponse(res.url())) {
      bucket.push(label + ' [' + state.currentPage + '] response ' + res.status() + ': ' + res.url());
    }
  });
}

async function loginBackend(page) {
  await page.goto('http://127.0.0.1:82/login.html', { waitUntil: 'networkidle' });
  const inputs = page.locator('input.el-input__inner');
  await inputs.nth(0).fill('admin');
  await inputs.nth(1).fill('123456');
  await Promise.all([
    page.waitForResponse((res) => res.url().includes('/login.do') && res.status() === 302, { timeout: 15000 }),
    page.locator('button.el-button--primary').click()
  ]);
  await page.waitForURL('**/pages/main.html', { timeout: 15000 });
  await page.waitForLoadState('networkidle');
  await page.waitForTimeout(1200);
}

async function capturePage(page, name, viewport, waitMs) {
  await page.setViewportSize(viewport);
  await page.waitForTimeout(waitMs || 1200);
  await page.screenshot({
    path: path.join(outDir, sanitize(name) + '.png'),
    fullPage: true
  });
}

(async () => {
  const issues = [];
  const browser = await chromium.launch({ headless: true });
  const desktopState = { currentPage: 'login' };
  const mobileState = { currentPage: 'login' };

  const desktop = await browser.newContext({ viewport: desktopViewport });
  const desktopPage = await desktop.newPage();
  await attachCollectors(desktopPage, issues, 'desktop', desktopState);
  await loginBackend(desktopPage);
  desktopState.currentPage = 'main';
  await capturePage(desktopPage, 'desktop-main', desktopViewport, 1000);

  const statePath = path.join(outDir, 'backend-storage-state.json');
  await desktop.storageState({ path: statePath });

  const mobile = await browser.newContext({ viewport: mobileViewport, storageState: statePath });
  const mobilePage = await mobile.newPage();
  await attachCollectors(mobilePage, issues, 'mobile', mobileState);

  for (const pageName of backendPages) {
    const url = 'http://127.0.0.1:82/pages/' + pageName;

    desktopState.currentPage = pageName;
    await desktopPage.goto(url, { waitUntil: 'networkidle' });
    await capturePage(desktopPage, 'desktop-' + pageName.replace('.html', ''), desktopViewport, 1400);

    mobileState.currentPage = pageName;
    await mobilePage.goto(url, { waitUntil: 'networkidle' });
    await capturePage(mobilePage, 'mobile-' + pageName.replace('.html', ''), mobileViewport, 1400);
  }

  await browser.close();

  const issueFile = path.join(outDir, 'issues.txt');
  if (issues.length) {
    fs.writeFileSync(issueFile, issues.join('\n'), 'utf8');
  } else {
    fs.writeFileSync(issueFile, 'NO_RUNTIME_ISSUES', 'utf8');
  }

  console.log('Screenshots:', outDir);
  console.log('Issue file:', issueFile);
})().catch((err) => {
  console.error(err);
  process.exit(1);
});
