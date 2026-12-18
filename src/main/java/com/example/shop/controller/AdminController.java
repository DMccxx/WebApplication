package com.example.shop.controller;

import com.example.shop.entity.Product;
import com.example.shop.service.LogService;
import com.example.shop.service.OrderService;
import com.example.shop.service.ProductService;
import com.example.shop.service.StatService;
import com.example.shop.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** 管理端：统计报表、商品管理、订单管理、客户管理、行为日志 */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {
    private final StatService statService;
    private final ProductService productService;
    private final OrderService orderService;
    private final UserService userService;
    private final LogService logService;

    @GetMapping({"", "/"})
    public String dashboard(Model model) {
        model.addAllAttributes(statService.dashboard());
        return "admin/dashboard";
    }

    @GetMapping("/products")
    public String products(Model model) {
        model.addAttribute("products", productService.listAll());
        return "admin/products";
    }

    @GetMapping("/product/new")
    public String newProduct(Model model) {
        model.addAttribute("product", new Product());
        return "admin/product-form";
    }

    @GetMapping("/product/edit/{id}")
    public String editProduct(@PathVariable Long id, Model model) {
        model.addAttribute("product", productService.getById(id));
        return "admin/product-form";
    }

    @PostMapping("/product/save")
    public String saveProduct(Product product) {
        productService.save(product);
        return "redirect:/admin/products";
    }

    @GetMapping("/product/delete/{id}")
    public String deleteProduct(@PathVariable Long id) {
        productService.delete(id);
        return "redirect:/admin/products";
    }

    @GetMapping("/orders")
    public String orders(Model model) {
        model.addAttribute("orders", orderService.listAll());
        return "admin/orders";
    }

    @GetMapping("/order/{id}")
    public String orderDetail(@PathVariable Long id, Model model) {
        model.addAttribute("order", orderService.getById(id));
        model.addAttribute("items", orderService.itemsOf(id));
        return "admin/order-detail";
    }

    @PostMapping("/order/status")
    public String updateStatus(@RequestParam Long orderId, @RequestParam String status) {
        orderService.updateStatus(orderId, status);
        return "redirect:/admin/order/" + orderId;
    }

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userService.listAll());
        return "admin/users";
    }

    @PostMapping("/user/status")
    public String updateUserStatus(@RequestParam Long userId, @RequestParam Integer status) {
        userService.updateStatus(userId, status);
        return "redirect:/admin/users";
    }

    /** 管理员重置用户密码，重置后跳转带成功提示 */
    @PostMapping("/user/resetPassword")
    public String resetUserPassword(@RequestParam Long userId, @RequestParam String newPassword,
                                    @RequestParam String confirmPassword,
                                    org.springframework.web.servlet.mvc.support.RedirectAttributes ra) {
        if (newPassword == null || newPassword.length() < 6) {
            ra.addFlashAttribute("resetError", "新密码长度不能少于 6 位");
            return "redirect:/admin/users";
        }
        if (!newPassword.equals(confirmPassword)) {
            ra.addFlashAttribute("resetError", "两次输入的新密码不一致");
            return "redirect:/admin/users";
        }
        userService.resetPassword(userId, newPassword);
        ra.addFlashAttribute("resetOk", "密码已重置");
        return "redirect:/admin/users";
    }

    @GetMapping("/logs")
    public String logs(Model model) {
        model.addAttribute("logs", logService.listLatest(200));
        return "admin/logs";
    }
}
