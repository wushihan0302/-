package com.itheima.reggie.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 首页跳转：访问根路径时进入管理端登录页
 */
@RestController
public class PageController {

    @GetMapping("/")
    public void root(HttpServletResponse response) throws IOException {
        response.sendRedirect("/backend/page/login/login.html");
    }
}
