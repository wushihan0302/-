package com.itheima.reggie.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.reggie.common.JwtUtil;
import com.itheima.reggie.common.R;
import com.itheima.reggie.common.Result;
import com.itheima.reggie.common.ValidateCodeUtils;
import com.itheima.reggie.entity.User;
import com.itheima.reggie.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 用户端用户管理
 */
@RestController
@RequestMapping("/user")
@Slf4j
public class UserController {

    /** 手机号格式：11 位，1 开头，第二位 3-9 */
    private static final String PHONE_REGEX = "^1[3-9]\\d{9}$";

    @Autowired
    private UserService userService;

    /**
     * 发送手机短信验证码（本系统不接入真实短信，验证码直接输出到控制台）
     */
    @PostMapping("/sendMsg")
    public R<String> sendMsg(@RequestBody User user, HttpSession session) {
        String phone = user.getPhone();
        if (!StringUtils.hasText(phone)) {
            return R.error("手机号不能为空");
        }
        if (!phone.matches(PHONE_REGEX)) {
            return R.error("手机号格式不正确");
        }

        String code = ValidateCodeUtils.generateValidateCode();
        log.info("手机号 {} 的验证码为：{}", phone, code);

        // 将验证码保存到 Session 中，供登录时比对
        session.setAttribute(phone, code);

        // 课程实验环境无法接收短信，将验证码一并返回，方便测试
        return R.success("验证码发送成功").add("code", code);
    }

    /**
     * 发送验证码（作业接口形式：POST /user/sendCode?phone=xxx）
     * 演示环境验证码固定为 123456，便于接口测试
     */
    @PostMapping("/sendCode")
    public R<String> sendCode(@RequestParam("phone") String phone, HttpSession session) {
        if (!StringUtils.hasText(phone)) {
            return R.error("手机号不能为空");
        }
        if (!phone.matches(PHONE_REGEX)) {
            return R.error("手机号格式不正确");
        }
        session.setAttribute(phone, "123456");
        log.info("手机号 {} 的验证码为：123456", phone);
        return R.success("验证码发送成功").add("code", "123456");
    }

    /**
     * 用户登录（验证码校验通过后自动注册）
     * 登录成功后额外返回一个用户端令牌，管理端用另一套密钥校验，互相不能冒用
     */
    @PostMapping("/login")
    public R<User> login(@RequestBody Map<String, String> map, HttpSession session) {
        String phone = map.get("phone");
        String code = map.get("code");

        // 1. 校验验证码
        Object codeInSession = session.getAttribute(phone);
        if (codeInSession == null || !codeInSession.toString().equals(code)) {
            return R.error("验证码错误");
        }

        // 2. 根据手机号查询用户
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getPhone, phone);
        User user = userService.getOne(queryWrapper);

        // 3. 新用户自动注册
        if (user == null) {
            user = new User();
            user.setPhone(phone);
            user.setName("用户" + phone.substring(phone.length() - 4));
            user.setCreateTime(LocalDateTime.now());
            user.setUpdateTime(LocalDateTime.now());
            userService.save(user);
        }

        // 4. 将用户 id 存入 Session
        session.setAttribute("user", user.getId());
        // 演示环境不删除验证码，方便连续调用登录接口做测试；生产环境应在此处 removeAttribute 保证一次一用

        // 5. 附带用户端令牌
        return R.success(user).add("token", JwtUtil.create(user.getId(), JwtUtil.ROLE_USER));
    }

    /**
     * 查当前登录用户（令牌方式，作业接口 GET /user/info）
     */
    @GetMapping("/info")
    public Result<Map<String, Object>> info(HttpServletRequest request) {
        Long userId = JwtUtil.parse(request.getHeader("token"), JwtUtil.ROLE_USER);
        if (userId == null) {
            return Result.unauthorized();
        }
        User user = userService.getById(userId);
        if (user == null) {
            return Result.unauthorized();
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("phone", user.getPhone());
        data.put("name", user.getName());
        return Result.success(data);
    }

    /**
     * 用户退出
     */
    @PostMapping("/loginout")
    public R<String> logout(HttpSession session) {
        session.removeAttribute("user");
        return R.success("退出成功");
    }
}