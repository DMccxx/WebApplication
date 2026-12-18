package com.example.shop.controller;

import com.example.shop.entity.Orders;
import com.example.shop.entity.User;
import com.example.shop.service.CartService;
import com.example.shop.service.OrderService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** 订单：结算页、模拟支付下单、订单列表与详情 */
@Controller
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;
    private final CartService cartService;

    @GetMapping("/order/checkout")
    public String checkoutPage(Model model, HttpSession session) {
        User user = (User) session.getAttribute("loginUser");
        model.addAttribute("items", cartService.listWithProduct(user.getId()));
        model.addAttribute("user", user);
        return "checkout";
    }

    /** 模拟支付：点击提交即支付成功，不跳转第三方支付 */
    @PostMapping("/order/checkout")
    public String checkout(@RequestParam String receiverName, @RequestParam String receiverPhone,
                           @RequestParam String receiverAddress, @RequestParam(required = false) String email,
                           HttpSession session, Model model) {
        User user = (User) session.getAttribute("loginUser");
        try {
            Orders order = orderService.checkout(user, receiverName, receiverPhone, receiverAddress, email);
            return "redirect:/orders/" + order.getId() + "?success=1";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("items", cartService.listWithProduct(user.getId()));
            model.addAttribute("user", user);
            return "checkout";
        }
    }

    @GetMapping("/orders")
    public String orders(Model model, HttpSession session) {
        User user = (User) session.getAttribute("loginUser");
        model.addAttribute("orders", orderService.listByUser(user.getId()));
        return "orders";
    }

    @GetMapping("/orders/{id}")
    public String detail(@PathVariable Long id, Model model, HttpSession session) {
        User user = (User) session.getAttribute("loginUser");
        Orders order = orderService.getById(id);
        if (order == null || !order.getUserId().equals(user.getId())) return "redirect:/orders";
        model.addAttribute("order", order);
        model.addAttribute("items", orderService.itemsOf(id));
        return "order-detail";
    }
}
