package com.itheima.reggie.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.reggie.common.BaseContext;
import com.itheima.reggie.common.JwtUtil;
import com.itheima.reggie.common.Result;
import com.itheima.reggie.entity.Employee;
import com.itheima.reggie.service.EmployeeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 管理端登录 / 当前登录人 / 修改密码
 * <p>
 * 与课程作业的接口约定一致：
 * POST /admin/login        账号密码登录，返回 token
 * GET  /admin/info         带 token 查询当前登录人（password 置空）
 * PUT  /admin/password     修改密码
 */
@Slf4j
@RestController
@RequestMapping("/admin")
public class AdminAuthController {

    @Autowired
    private EmployeeService employeeService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Employee employee) {
        String username = employee.getUsername();
        String password = employee.getPassword();
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            // 账号不存在与密码错误返回同一句话，避免被枚举出哪些账号是真实存在的
            return Result.error("账号或密码错误");
        }

        LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Employee::getUsername, username);
        Employee emp = employeeService.getOne(wrapper);

        if (emp == null) {
            return Result.error("账号或密码错误");
        }
        if (!DigestUtils.md5DigestAsHex(password.getBytes()).equals(emp.getPassword())) {
            return Result.error("账号或密码错误");
        }
        if (emp.getStatus() == null || emp.getStatus() != 1) {
            return Result.error("该账号已被禁用，请联系管理员");
        }

        String token = JwtUtil.create(emp.getId(), JwtUtil.ROLE_ADMIN);
        Map<String, Object> data = AdminEmployeeController.toAccount(emp);
        data.put("token", token);
        log.info("管理端登录成功：{}", username);
        return Result.success(data);
    }

    @GetMapping("/info")
    public Result<Map<String, Object>> info() {
        Employee emp = employeeService.getById(BaseContext.getCurrentId());
        if (emp == null) {
            return Result.unauthorized();
        }
        return Result.success(AdminEmployeeController.toAccount(emp));
    }

    @PutMapping("/password")
    public Result<String> updatePassword(@RequestBody Map<String, String> body) {
        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        if (!StringUtils.hasText(newPassword)) {
            return Result.error("新密码不能为空");
        }
        Employee emp = employeeService.getById(BaseContext.getCurrentId());
        if (emp == null) {
            return Result.unauthorized();
        }
        if (!DigestUtils.md5DigestAsHex(String.valueOf(oldPassword).getBytes()).equals(emp.getPassword())) {
            return Result.error("原密码不正确");
        }
        emp.setPassword(DigestUtils.md5DigestAsHex(newPassword.getBytes()));
        employeeService.updateById(emp);
        return Result.success("密码修改成功");
    }
}