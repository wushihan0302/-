package com.itheima.reggie.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.reggie.common.R;
import com.itheima.reggie.entity.Employee;
import com.itheima.reggie.service.EmployeeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;

/**
 * 员工管理
 */
@Slf4j
@RestController
@RequestMapping("/employee")
public class EmployeeController {

    @Autowired
    private EmployeeService employeeService;

    /**
     * 员工登录
     */
    @PostMapping("/login")
    public R<Employee> login(HttpServletRequest request, @RequestBody Employee employee) {
        // 1. 将页面提交的密码进行 MD5 加密
        String password = employee.getPassword();
        password = DigestUtils.md5DigestAsHex(password.getBytes());

        // 2. 根据用户名查询数据库
        LambdaQueryWrapper<Employee> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Employee::getUsername, employee.getUsername());
        Employee emp = employeeService.getOne(queryWrapper);

        // 3. 没有查询到则返回登录失败
        if (emp == null) {
            return R.error("登录失败");
        }

        // 4. 密码比对
        if (!emp.getPassword().equals(password)) {
            return R.error("登录失败");
        }

        // 5. 查看员工状态，如果为禁用状态则返回禁用结果
        if (emp.getStatus() == 0) {
            return R.error("账号已禁用");
        }

        // 6. 登录成功，将员工 id 存入 Session
        request.getSession().setAttribute("employee", emp.getId());
        return R.success(emp);
    }

    /**
     * 员工退出
     */
    @PostMapping("/logout")
    public R<String> logout(HttpServletRequest request) {
        request.getSession().removeAttribute("employee");
        return R.success("退出成功");
    }

    /**
     * 根据编号查询员工信息（作业接口：7. 根据ID查询员工信息）
     * <p>
     * 编号存在：code=1，data 是员工对象，password 置空后返回
     * 编号不存在：code=1，msg 为 null，data 为 null（不报错）
     */
    @GetMapping("/{id}")
    public R<Employee> getById(@PathVariable Long id) {
        Employee employee = employeeService.getById(id);
        if (employee != null) {
            // 密码不能返回给前端
            employee.setPassword(null);
        }
        return R.success(employee);
    }

    /**
     * 员工列表查询（作业接口：正常2 带可选条件的列表，按姓名+状态组合查询）
     * <p>
     * name、status 都是可选参数，四种组合都要能查：
     * 都不带（全员工查询）、只带 name、只带 status、name 和 status 都带
     * 返回 code=1、data 是员工数组，password 一律置空
     */
    @GetMapping("/list")
    public R<List<Employee>> list(@RequestParam(required = false) String name,
                                  @RequestParam(required = false) Integer status) {
        log.info("按条件查询员工列表：name={}, status={}", name, status);

        LambdaQueryWrapper<Employee> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StringUtils.hasText(name), Employee::getName, name);
        queryWrapper.eq(status != null, Employee::getStatus, status);
        queryWrapper.orderByAsc(Employee::getId);

        List<Employee> list = employeeService.list(queryWrapper);
        for (Employee employee : list) {
            employee.setPassword(null);
        }
        return R.success(list);
    }

    /**
     * 员工信息分页查询
     */
    @GetMapping("/page")
    public R<Page> page(int page, int pageSize, String name) {
        Page<Employee> pageInfo = new Page<>(page, pageSize);

        LambdaQueryWrapper<Employee> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StringUtils.hasText(name), Employee::getName, name);
        queryWrapper.orderByDesc(Employee::getUpdateTime);
        employeeService.page(pageInfo, queryWrapper);

        return R.success(pageInfo);
    }

    /**
     * 新增员工
     */
    @PostMapping
    public R<String> save(@RequestBody Employee employee) {
        log.info("新增员工，员工信息：{}", employee.toString());
        // 设置初始密码为 123456，并进行 MD5 加密
        employee.setPassword(DigestUtils.md5DigestAsHex("123456".getBytes()));
        employeeService.save(employee);
        return R.success("新增员工成功");
    }

    /**
     * 修改员工信息
     */
    @PutMapping
    public R<String> update(@RequestBody Employee employee) {
        employeeService.updateById(employee);
        return R.success("员工信息修改成功");
    }

    /**
     * 批量停用员工账号（作业接口：正常3 / 异常2）
     * <p>
     * 请求体直接是一个 id 数组：[2] 或 [2,3]，命中的员工 status 全部改成 0
     * 请求体是空数组或 null：返回 code=0、msg=请选择要停用的员工
     */
    @PutMapping("/disable")
    public R<String> disable(@RequestBody List<Long> ids) {
        log.info("批量停用员工：{}", ids);
        if (ids == null || ids.isEmpty()) {
            return R.error("请选择要停用的员工");
        }

        List<Employee> list = new ArrayList<>();
        for (Long id : ids) {
            Employee employee = new Employee();
            employee.setId(id);
            employee.setStatus(0);
            list.add(employee);
        }
        employeeService.updateBatchById(list);
        return R.success("批量停用成功");
    }

    /**
     * 启用/禁用员工账号
     */
    @PostMapping("/status/{status}")
    public R<String> status(@PathVariable Integer status, @RequestParam List<Long> ids) {
        List<Employee> list = new ArrayList<>();
        for (Long id : ids) {
            Employee employee = new Employee();
            employee.setId(id);
            employee.setStatus(status);
            list.add(employee);
        }
        employeeService.updateBatchById(list);
        return R.success("员工状态修改成功");
    }
}