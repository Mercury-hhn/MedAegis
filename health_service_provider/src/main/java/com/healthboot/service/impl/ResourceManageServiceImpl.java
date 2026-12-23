package com.healthboot.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.healthboot.dao.DepartmentDao;
import com.healthboot.dao.DoctorDao;
import com.healthboot.dao.DoctorScheduleDao;
import com.healthboot.dao.OrderSettingDao;
import com.healthboot.dto.DoctorScheduleResponse;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Department;
import com.healthboot.pojo.Doctor;
import com.healthboot.pojo.DoctorSchedule;
import com.healthboot.pojo.OrderSetting;
import com.healthboot.service.ResourceManageService;
import com.healthboot.utils.DateUtils;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;

@Service(interfaceClass = ResourceManageService.class)
@Transactional
public class ResourceManageServiceImpl implements ResourceManageService {

    @Autowired(required = false)
    private DepartmentDao departmentDao;

    @Autowired(required = false)
    private DoctorDao doctorDao;

    @Autowired(required = false)
    private DoctorScheduleDao doctorScheduleDao;

    @Autowired(required = false)
    private OrderSettingDao orderSettingDao;

    @Override
    public PageResult listDepartments(Integer page, Integer pageSize, String keyword) {
        if (departmentDao == null) {
            return new PageResult(0L, Collections.emptyList());
        }
        int currentPage = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        PageHelper.startPage(currentPage, size);
        Page<Department> pageData = departmentDao.findByPage(trim(keyword));
        List rows = pageData == null ? Collections.emptyList() : pageData.getResult();
        long total = pageData == null ? 0L : pageData.getTotal();
        return new PageResult(total, rows);
    }

    @Override
    public void saveDepartment(Department department) {
        if (departmentDao == null) {
            throw new IllegalStateException("departmentDao not configured");
        }
        if (department == null) {
            throw new IllegalArgumentException("department不能为空");
        }
        String name = trim(department.getName());
        if (!StringUtils.hasText(name)) {
            throw new IllegalArgumentException("name不能为空");
        }
        department.setName(name);
        department.setRemark(department.getRemark() == null ? "" : department.getRemark().trim());

        Department exists = departmentDao.findByName(name);
        if (exists != null && (department.getId() == null || !exists.getId().equals(department.getId()))) {
            throw new IllegalArgumentException("科室名称已存在：" + name);
        }

        if (department.getId() == null) {
            departmentDao.insert(department);
        } else {
            int updated = departmentDao.update(department);
            if (updated <= 0) {
                throw new IllegalArgumentException("科室不存在或已删除");
            }
        }
    }

    @Override
    public void deleteDepartment(Integer id) {
        if (departmentDao == null) {
            throw new IllegalStateException("departmentDao not configured");
        }
        if (id == null) {
            throw new IllegalArgumentException("id不能为空");
        }
        departmentDao.deleteById(id);
    }

    @Override
    public List<Department> findAllDepartments() {
        if (departmentDao == null) {
            return Collections.emptyList();
        }
        List<Department> data = departmentDao.findAll();
        return data == null ? Collections.emptyList() : data;
    }

    @Override
    public PageResult listDoctors(Integer page, Integer pageSize, String keyword, Integer departmentId) {
        if (doctorDao == null) {
            return new PageResult(0L, Collections.emptyList());
        }
        int currentPage = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        PageHelper.startPage(currentPage, size);
        Page<Map<String, Object>> pageData = doctorDao.findByPage(trim(keyword), departmentId);
        List rows = pageData == null ? Collections.emptyList() : pageData.getResult();
        long total = pageData == null ? 0L : pageData.getTotal();
        return new PageResult(total, rows);
    }

    @Override
    public void saveDoctor(Doctor doctor) {
        if (doctorDao == null) {
            throw new IllegalStateException("doctorDao not configured");
        }
        if (doctor == null) {
            throw new IllegalArgumentException("doctor不能为空");
        }
        if (doctor.getDepartmentId() == null) {
            throw new IllegalArgumentException("departmentId不能为空");
        }
        String name = trim(doctor.getName());
        if (!StringUtils.hasText(name)) {
            throw new IllegalArgumentException("name不能为空");
        }
        doctor.setName(name);
        doctor.setTitle(doctor.getTitle() == null ? "" : doctor.getTitle().trim());
        doctor.setPhone(doctor.getPhone() == null ? "" : doctor.getPhone().trim());
        doctor.setStatus(StringUtils.hasText(doctor.getStatus()) ? doctor.getStatus().trim() : "ACTIVE");

        if (doctor.getId() == null) {
            doctorDao.insert(doctor);
        } else {
            int updated = doctorDao.update(doctor);
            if (updated <= 0) {
                throw new IllegalArgumentException("医生不存在或已删除");
            }
        }
    }

    @Override
    public void deleteDoctor(Integer id) {
        if (doctorDao == null) {
            throw new IllegalStateException("doctorDao not configured");
        }
        if (id == null) {
            throw new IllegalArgumentException("id不能为空");
        }
        doctorDao.deleteById(id);
    }

    @Override
    public List<Doctor> findDoctorsByDepartment(Integer departmentId) {
        if (doctorDao == null || departmentId == null) {
            return Collections.emptyList();
        }
        List<Doctor> data = doctorDao.findByDepartment(departmentId);
        return data == null ? Collections.emptyList() : data;
    }

    @Override
    public PageResult listSchedules(Integer page,
                                    Integer pageSize,
                                    Integer departmentId,
                                    Integer doctorId,
                                    String startDate,
                                    String endDate) {
        if (doctorScheduleDao == null) {
            return new PageResult(0L, Collections.emptyList());
        }
        int currentPage = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        PageHelper.startPage(currentPage, size);
        Page<Map<String, Object>> pageData = doctorScheduleDao.findByPage(departmentId,
                doctorId,
                trim(startDate),
                trim(endDate));
        List rows = pageData == null ? Collections.emptyList() : pageData.getResult();
        long total = pageData == null ? 0L : pageData.getTotal();
        return new PageResult(total, rows);
    }

    @Override
    public Result saveGeneratedSchedule(Integer departmentId, Integer defaultCapacity, List<DoctorScheduleResponse.Assignment> assignments) {
        if (departmentId == null) {
            return new Result(false, "departmentId不能为空");
        }
        if (doctorDao == null || doctorScheduleDao == null) {
            return new Result(false, "资源模块未配置");
        }
        if (CollectionUtils.isEmpty(assignments)) {
            return new Result(false, "assignments不能为空");
        }

        int capacity = defaultCapacity == null ? 0 : Math.max(0, Math.min(defaultCapacity, 999));

        List<Doctor> doctors = doctorDao.findByDepartment(departmentId);
        if (doctors == null || doctors.isEmpty()) {
            return new Result(false, "该科室暂无医生，请先维护医生信息");
        }
        Map<String, Doctor> doctorByName = new HashMap<>();
        for (Doctor d : doctors) {
            if (d == null || d.getId() == null || !StringUtils.hasText(d.getName())) {
                continue;
            }
            if (!"ACTIVE".equalsIgnoreCase(trim(d.getStatus()))) {
                continue;
            }
            doctorByName.put(d.getName().trim(), d);
        }

        List<String> missingDoctors = new ArrayList<>();
        int skipped = 0;
        List<DoctorSchedule> records = new ArrayList<>();
        Set<Date> touchedDates = new HashSet<>();
        for (DoctorScheduleResponse.Assignment a : assignments) {
            if (a == null || !StringUtils.hasText(a.getDate()) || !StringUtils.hasText(a.getSlot()) || !StringUtils.hasText(a.getDoctor())) {
                skipped++;
                continue;
            }
            Doctor doctor = doctorByName.get(a.getDoctor().trim());
            if (doctor == null) {
                missingDoctors.add(a.getDoctor().trim());
                skipped++;
                continue;
            }
            Date scheduleDate;
            try {
                scheduleDate = DateUtils.parseString2Date(a.getDate().trim(), "yyyy-MM-dd");
            } catch (Exception e) {
                skipped++;
                continue;
            }
            Date day = normalizeDate(scheduleDate);
            touchedDates.add(day);

            DoctorSchedule record = new DoctorSchedule();
            record.setDepartmentId(departmentId);
            record.setDoctorId(doctor.getId());
            record.setScheduleDate(day);
            record.setSlot(a.getSlot().trim());
            record.setCapacity(capacity);
            records.add(record);
        }

        if (records.isEmpty()) {
            return new Result(false, "无可保存的排班记录，缺失医生：" + missingDoctors);
        }

        int inserted;
        try {
            inserted = doctorScheduleDao.insertBatch(records);
        } catch (Exception e) {
            return new Result(false, "保存失败：" + e.getMessage());
        }

        // A10: 排班容量 -> 预约名额联动（按天汇总 capacity 写入 t_ordersetting.number）
        int syncedDays = 0;
        try {
            for (Date d : touchedDates) {
                if (syncOrderSettingCapacityByDate(d)) {
                    syncedDays++;
                }
            }
        } catch (Exception ignored) {
        }

        Map<String, Object> data = new HashMap<>();
        data.put("totalAssignments", assignments.size());
        data.put("inserted", inserted);
        data.put("skipped", skipped);
        data.put("missingDoctors", missingDoctors);
        data.put("defaultCapacity", capacity);
        data.put("syncedDays", syncedDays);
        return new Result(true, "保存成功", data);
    }

    @Override
    public Result updateScheduleCapacity(Integer scheduleId, Integer capacity) {
        if (scheduleId == null) {
            return new Result(false, "scheduleId不能为空");
        }
        if (doctorScheduleDao == null) {
            return new Result(false, "资源模块未配置");
        }
        int cap = capacity == null ? 0 : Math.max(0, Math.min(capacity, 999));

        DoctorSchedule schedule = doctorScheduleDao.findById(scheduleId);
        if (schedule == null) {
            return new Result(false, "排班不存在或已删除");
        }
        int updated = doctorScheduleDao.updateCapacityById(scheduleId, cap);
        if (updated <= 0) {
            return new Result(false, "保存失败");
        }
        try {
            syncOrderSettingCapacityByDate(schedule.getScheduleDate());
        } catch (Exception ignored) {
        }
        return new Result(true, "保存成功");
    }

    private String trim(String s) {
        if (!StringUtils.hasText(s)) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private Date normalizeDate(Date date) {
        if (date == null) {
            return null;
        }
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private boolean syncOrderSettingCapacityByDate(Date scheduleDate) {
        if (scheduleDate == null || doctorScheduleDao == null || orderSettingDao == null) {
            return false;
        }
        Date day = normalizeDate(scheduleDate);
        Integer sum = doctorScheduleDao.sumCapacityByDate(day);
        int totalCapacity = sum == null ? 0 : Math.max(0, sum);

        OrderSetting exists = orderSettingDao.findByOrderDate(day);
        if (exists == null) {
            OrderSetting created = new OrderSetting();
            created.setOrderDate(day);
            created.setNumber(totalCapacity);
            created.setReservations(0);
            orderSettingDao.add(created);
            return true;
        }
        int reservations = exists.getReservations();
        int newNumber = Math.max(totalCapacity, reservations);
        if (newNumber == exists.getNumber()) {
            return false;
        }
        exists.setNumber(newNumber);
        orderSettingDao.undate(exists);
        return true;
    }
}
