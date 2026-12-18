package com.example.shop.interceptor;

import com.example.shop.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** 登录鉴权拦截器：保护购物车/订单/管理端，未登录跳转登录页，非管理员拒绝访问管理端 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String path = request.getRequestURI();
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("loginUser");

        // 注意：URL 里不能直接拼中文，否则 Tomcat 会返回 400 导致白屏，统一用英文错误码
        if (path.startsWith("/admin")) {
            if (user == null) {
                response.sendRedirect("/login?error=admin_required");
                return false;
            }
            if (!"ADMIN".equals(user.getRole())) {
                response.sendRedirect("/?error=no_permission");
                return false;
            }
        } else {
            if (user == null) {
                response.sendRedirect("/login?error=login_required");
                return false;
            }
        }
        return true;
    }
}
