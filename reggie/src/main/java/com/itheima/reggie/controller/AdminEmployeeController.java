package com.itheima.reggie.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.reggie.common.Result;
import com.itheima.reggie.entity.Employee;
import com.itheima.reggie.service.EmployeeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端账号接口
 * <p>
 * GET  /admin/employee(s)/{id}   按编号查询管理端账号（编号存在返回账号，不存在返回 data=null）
 * GET  /admin/employee(s)        带可选条件查询账号列表（name、status 都可选）
 * PUT  /admin/employee(s)/disable 批量停用账号（请求体是 id 数组）
 * POST /admin/employee(s)        新增管理端账号
 * <p>
 * 老师课件里列表和批量停用写的是复数 /admin/employees，按编号查写的是单数 /admin/employee，
 * 这里两种前缀都映射到同一个 Controller，避免因为单复数不一致 404
 */
@Slf4j
@RestController
@RequestMapping({"/admin/employee", "/admin/employees"})
public class AdminEmployeeController {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private EmployeeService employeeService;

    /**
     * 按编号查询账号（作业接口 1，两种情况都在这一个方法里给出，但返回结构完全不同，便于分别截图）
     * <p>
     * 情况一：编号存在 —— code=200，data 是账号对象（password 置空）
     * 情况二：编号不存在 —— code=200，data 是 null，msg 仍是「操作成功」，不抛异常
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getById(@PathVariable("id") Long id) {
        log.info("按编号查询管理端账号：{}", id);
        Employee employee = employeeService.getById(id);
        return Result.success(employee == null ? null : toAccount(employee));
    }

    /**
     * 带可选条件的列表查询（作业接口 2）
     * <p>
     * name、status 都是可选参数，四种组合都要能查：
     * 无 name 无 status、只有 name、只有 status、name 和 status 都有
     */
    @GetMapping
    public Result<List<Map<String, Object>>> list(@RequestParam(value = "name", required = false) String name,
                                                  @RequestParam(value = "status", required = false) Integer status) {
        log.info("按条件查询管理端账号：name={}, status={}", name, status);
        LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(name), Employee::getName, name)
                .eq(status != null, Employee::getStatus, status)
                .orderByAsc(Employee::getId);
        List<Map<String, Object>> data = new ArrayList<>();
        for (Employee employee : employeeService.list(wrapper)) {
            data.add(toAccount(employee));
        }
        return Result.success(data);
    }

    /**
     * 批量停用账号（作业接口 3）
     * <p>
     * 请求体直接是一个 id 数组：[2,3]，把命中的账号 status 全部改成 0
     */
    @PutMapping("/disable")
    public Result<String> disable(@RequestBody List<Long> ids) {
        log.info("批量停用管理端账号：{}", ids);
        if (ids == null || ids.isEmpty()) {
            return Result.error("请传入要停用的账号编号");
        }
        for (Long id : ids) {
            Employee employee = new Employee();
            employee.setId(id);
            employee.setStatus(0);
            employeeService.updateById(employee);
        }
        return Result.success("已停用 " + ids.size() + " 个账号");
    }

    /**
     * 新增管理端账号
     */
    @PostMapping
    public Result<String> save(@RequestBody Employee employee) {
        if (!StringUtils.hasText(employee.getUsername())) {
            return Result.error("账号不能为空");
        }
        LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Employee::getUsername, employee.getUsername());
        if (employeeService.count(wrapper) > 0) {
            return Result.error("账号已存在，请更换");
        }
        String password = StringUtils.hasText(employee.getPassword()) ? employee.getPassword() : "123456";
        employee.setPassword(DigestUtils.md5DigestAsHex(password.getBytes()));
        if (employee.getStatus() == null) {
            employee.setStatus(1);
        }
        // employee 表里 sex、id_number 是必填列，接口没传时给个默认值，否则会报 Field doesn't have a default value
        if (!StringUtils.hasText(employee.getSex())) {
            employee.setSex("1");
        }
        if (!StringUtils.hasText(employee.getIdNumber())) {
            employee.setIdNumber("110101199001010000");
        }
        employeeService.save(employee);
        return Result.success("账号创建成功");
    }

    /**
     * 启用 / 停用账号，status=1 启用，status=0 停用
     */
    @PutMapping("/status/{status}")
    public Result<String> updateStatus(@PathVariable("status") Integer status, @RequestParam("ids") List<Long> ids) {
        for (Long id : ids) {
            Employee employee = new Employee();
            employee.setId(id);
            employee.setStatus(status);
            employeeService.updateById(employee);
        }
        return Result.success(status == 1 ? "账号已启用" : "账号已停用");
    }

    /**
     * 把员工实体转成返回给前端的账号信息，password 一律置空，避免密码泄露
     */
    public static Map<String, Object> toAccount(Employee employee) {
        Map<String, Object> data = new LinkedHashMap<>();
        // id 用 BigDecimal 输出，避免全局 Long→String 配置把它变成字符串，与作业截图保持一致
        data.put("id", employee.getId() == null ? null : new BigDecimal(employee.getId()));
        data.put("username", employee.getUsername());
        data.put("password", null);
        data.put("name", employee.getName());
        data.put("phone", employee.getPhone());
        data.put("role", "admin".equalsIgnoreCase(employee.getUsername()) ? "ADMIN" : "EMPLOYEE");
        data.put("status", employee.getStatus());
        data.put("createTime", format(employee.getCreateTime()));
        data.put("updateTime", format(employee.getUpdateTime()));
        return data;
    }

    private static String format(LocalDateTime time) {
        return time == null ? null : time.format(TIME_FORMAT);
    }
}