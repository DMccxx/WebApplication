package com.example.shop.controller;

import com.example.shop.entity.User;
import com.example.shop.service.UserService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** 用户：注册、登录、注销、个人中心 */
@Controller
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error, Model model) {
        model.addAttribute("error", error);
        return "login";
    }

    @PostMapping("/user/login")
    public String login(@RequestParam String username, @RequestParam String password,
                        HttpSession session) {
        User user = userService.login(username, password);
        if (user == null) {
            // 区分"账号不存在"和"密码错误"，用英文错误码避免 URL 中文导致 400 白屏
            String code = userService.existsByUsername(username) ? "bad_credentials" : "no_user";
            return "redirect:/login?error=" + code;
        }
        session.setAttribute("loginUser", user);
        return "ADMIN".equals(user.getRole()) ? "redirect:/admin" : "redirect:/";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/user/register")
    public String register(@RequestParam String username, @RequestParam String password,
                           @RequestParam String confirmPassword,
                           @RequestParam(required = false) String email,
                           @RequestParam(required = false) String phone, Model model) {
        // 两次密码一致性校验
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "两次输入的密码不一致，请重新输入");
            model.addAttribute("username", username);
            return "register";
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        user.setEmail(email);
        user.setPhone(phone);
        String error = userService.register(user);
        if (error != null) {
            model.addAttribute("error", error);
            model.addAttribute("username", username);
            return "register";
        }
        return "redirect:/login?registered=1";
    }

    @GetMapping("/user/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    @GetMapping("/user/center")
    public String center() {
        return "user-center";
    }
}
