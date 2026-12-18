package com.example.shop.config;

import com.example.shop.entity.User;
import com.example.shop.service.CartService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ControllerAdvice;

/** 向所有模板注入当前登录用户与购物车数量，供导航栏显示 */
@ControllerAdvice
public class GlobalControllerAdvice {
    @Autowired
    private CartService cartService;

    @ModelAttribute("loginUser")
    public User loginUser(HttpSession session) {
        return (User) session.getAttribute("loginUser");
    }

    @ModelAttribute("cartCount")
    public int cartCount(HttpSession session) {
        User user = (User) session.getAttribute("loginUser");
        return user == null ? 0 : cartService.count(user.getId());
    }
}
