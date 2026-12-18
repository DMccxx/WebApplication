package com.example.shop.controller;

import com.example.shop.entity.User;
import com.example.shop.service.CartService;
import com.example.shop.service.LogService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** 购物车：加入、查看、修改数量、删除、清空 */
@Controller
@RequiredArgsConstructor
public class CartController {
    private final CartService cartService;
    private final LogService logService;

    @GetMapping("/cart")
    public String cart(Model model, HttpSession session) {
        User user = (User) session.getAttribute("loginUser");
        model.addAttribute("items", cartService.listWithProduct(user.getId()));
        return "cart";
    }

    @PostMapping("/cart/add")
    public String add(@RequestParam Long productId, @RequestParam(defaultValue = "1") int quantity,
                      HttpSession session) {
        User user = (User) session.getAttribute("loginUser");
        String error = cartService.add(user.getId(), productId, quantity);
        logService.record(user.getId(), user.getUsername(), "CART", "ADD",
                "加入购物车 商品ID=" + productId + " 数量=" + quantity);
        return error == null ? "redirect:/cart" : "redirect:/?error=" + error;
    }

    @PostMapping("/cart/update")
    public String update(@RequestParam Long productId, @RequestParam int quantity, HttpSession session) {
        User user = (User) session.getAttribute("loginUser");
        cartService.updateQuantity(user.getId(), productId, quantity);
        return "redirect:/cart";
    }

    @PostMapping("/cart/remove")
    public String remove(@RequestParam Long productId, HttpSession session) {
        User user = (User) session.getAttribute("loginUser");
        cartService.remove(user.getId(), productId);
        return "redirect:/cart";
    }

    @PostMapping("/cart/clear")
    public String clear(HttpSession session) {
        User user = (User) session.getAttribute("loginUser");
        cartService.clear(user.getId());
        return "redirect:/cart";
    }
}
