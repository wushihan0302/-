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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端账号接口
 * <p>
 * GET  /admin/employee/{id}   按编号查询管理端账号（作业新增接口）
 * POST /admin/employee        新增管理端账号
 */
@Slf4j
@RestController
@RequestMapping("/admin/employee")
public class AdminEmployeeController {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private EmployeeService employeeService;

    /**
     * 按编号查询账号
     * 查到返回账号信息（password 置空），查不到返回 data 为 null —— 而不是抛异常
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getById(@PathVariable("id") Long id) {
        log.info("按编号查询管理端账号：{}", id);
        Employee employee = employeeService.getById(id);
        return Result.success(employee == null ? null : toAccount(employee));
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