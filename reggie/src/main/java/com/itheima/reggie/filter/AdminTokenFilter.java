package com.itheima.reggie.filter;

import com.itheima.reggie.common.BaseContext;
import com.itheima.reggie.common.JwtUtil;
import com.itheima.reggie.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.AntPathMatcher;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 管理端令牌校验过滤器
 * <p>
 * 只拦截 /admin/**。登录接口放行，其余接口必须带上请求头 token，
 * 校验不过一律返回 {"code":401,"msg":"登录已失效，请重新登录","data":null}，
 * HTTP 状态码仍然是 200 —— 这一点和作业里的截图一致。
 */
@Slf4j
@WebFilter(filterName = "adminTokenFilter", urlPatterns = "/admin/*")
public class AdminTokenFilter implements Filter {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 不需要令牌的路径 */
    private static final String[] WHITE_LIST = new String[]{
            "/admin/login"
    };

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;
        String uri = request.getRequestURI();

        for (String white : WHITE_LIST) {
            if (PATH_MATCHER.match(white, uri)) {
                chain.doFilter(request, response);
                return;
            }
        }

        // 令牌既可以放在 token 头，也兼容 Authorization: Bearer xxx
        String token = request.getHeader("token");
        if (token == null || token.trim().isEmpty()) {
            String authorization = request.getHeader("Authorization");
            if (authorization != null && authorization.startsWith("Bearer ")) {
                token = authorization.substring(7);
            }
        }

        Long adminId = JwtUtil.parse(token, JwtUtil.ROLE_ADMIN);
        if (adminId == null) {
            log.info("管理端令牌无效，拦截请求：{}", uri);
            writeJson(response, Result.unauthorized());
            return;
        }

        BaseContext.setCurrentId(adminId);
        try {
            chain.doFilter(request, response);
        } finally {
            BaseContext.remove();
        }
    }

    private void writeJson(HttpServletResponse response, Result<?> result) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(MAPPER.writeValueAsString(result));
    }
}