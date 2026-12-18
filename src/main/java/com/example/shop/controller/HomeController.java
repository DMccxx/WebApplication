package com.example.shop.controller;

import com.example.shop.entity.Product;
import com.example.shop.entity.User;
import com.example.shop.service.LogService;
import com.example.shop.service.ProductService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** 前台：首页商品列表、商品详情 */
@Controller
@RequiredArgsConstructor
public class HomeController {
    private final ProductService productService;
    private final LogService logService;

    @GetMapping("/")
    public String index(@RequestParam(required = false) String keyword, Model model) {
        model.addAttribute("products", productService.listOnSale(keyword));
        model.addAttribute("keyword", keyword);
        return "index";
    }

    @GetMapping("/product/{id}")
    public String detail(@PathVariable Long id, Model model, HttpSession session) {
        Product product = productService.getById(id);
        if (product == null || product.getStatus() == 0) return "redirect:/";
        User user = (User) session.getAttribute("loginUser");
        logService.record(user == null ? null : user.getId(),
                user == null ? null : user.getUsername(),
                "PRODUCT", "VIEW", "浏览商品：" + product.getName());
        model.addAttribute("product", product);
        return "product-detail";
    }
}
