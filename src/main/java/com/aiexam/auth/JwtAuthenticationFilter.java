package com.aiexam.auth;

import java.io.IOException;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 统一 JWT 鉴权：除登录接口外，/api/v1/** 必须携带有效 Bearer token。
 * 认证失败统一返回 401 UNAUTHORIZED；身份只取自 token，不读取请求体字段。
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String AUTH_USER_ATTRIBUTE = "authUser";

    private final JwtService jwtService;
    private final UserRepository users;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository users) {
        this.jwtService = jwtService;
        this.users = users;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return (request.getContextPath() + "/api/v1/auth/login").equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            writeUnauthorized(response);
            return;
        }
        User user;
        try {
            Claims claims = jwtService.parse(header.substring("Bearer ".length()));
            user = users.findById(claims.getSubject()).orElse(null);
        } catch (Exception ex) {
            writeUnauthorized(response);
            return;
        }
        if (user == null) {
            writeUnauthorized(response);
            return;
        }
        request.setAttribute(AUTH_USER_ATTRIBUTE, user);
        // 认证通过后才进入下游；下游异常不得被本过滤器改写为 401
        chain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":\"UNAUTHORIZED\",\"message\":\"未登录或凭证失效\"}");
    }
}
