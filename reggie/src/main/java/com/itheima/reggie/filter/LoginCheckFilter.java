package com.itheima.reggie.filter;

import com.itheima.reggie.common.BaseContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.AntPathMatcher;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 检查用户是否已经完成登录
 */
@WebFilter(filterName = "loginCheckFilter", urlPatterns = "/*")
@Slf4j
public class LoginCheckFilter implements Filter {

    // 路径匹配器，支持通配符
    public static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        // 1. 获取本次请求的 URI
        String requestURI = request.getRequestURI();
        log.info("拦截到请求：{}", requestURI);

        // 2. 定义不需要处理的请求路径
        String[] urls = new String[]{
                "/employee/login",
                "/employee/logout",
                "/admin/**",
                "/backend/**",
                "/front/**",
                "/common/**",
                "/libs/**",
                "/upload/**",
                "/",
                "/user/sendMsg",
                "/user/sendCode",
                "/user/info",
                "/user/login",
                "/user/loginout",
                "/category/list",
                "/dish/list",
                "/setmeal/list"
        };

        // 3. 判断本次请求是否需要处理
        boolean check = check(urls, requestURI);

        // 4. 不需要处理则直接放行
        if (check) {
            filterChain.doFilter(request, response);
            return;
        }

        // 5. 已登录则放行，并将当前登录用户 id 存入 ThreadLocal
        Long employeeId = (Long) request.getSession().getAttribute("employee");
        if (employeeId != null) {
            BaseContext.setCurrentId(employeeId);
            filterChain.doFilter(request, response);
            return;
        }

        // 用户端已登录则放行
        Object userId = request.getSession().getAttribute("user");
        if (userId != null) {
            BaseContext.setCurrentId((Long) userId);
            filterChain.doFilter(request, response);
            return;
        }

        // 6. 未登录则通过输出流的方式向客户端页面响应数据
        log.info("用户未登录，拦截请求：{}", requestURI);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":0,\"msg\":\"NOTLOGIN\"}");
    }

    /**
     * 判断本次请求是否需要处理
     */
    public boolean check(String[] urls, String requestURI) {
        for (String url : urls) {
            if (PATH_MATCHER.match(url, requestURI)) {
                return true;
            }
        }
        return false;
    }
}