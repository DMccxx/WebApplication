package com.example.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shop.entity.*;
import com.example.shop.mapper.OrderItemMapper;
import com.example.shop.mapper.OrderMapper;
import com.example.shop.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 订单服务：模拟支付下单、状态流转、订单查询（核心事务） */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final CartService cartService;
    private final LogService logService;
    private final MailService mailService;

    /**
     * 模拟支付下单：购物车 → 订单 → 扣库存 → 清购物车 → 日志 → 确认邮件
     * 模拟支付：点击即视为支付成功，订单状态直接为 PAID，不跳转第三方支付。
     */
    @Transactional(rollbackFor = Exception.class)
    public Orders checkout(User user, String receiverName, String receiverPhone,
                           String receiverAddress, String email) {
        List<Map<String, Object>> items = cartService.listWithProduct(user.getId());
        if (items.isEmpty()) throw new IllegalStateException("购物车为空，无法下单");

        BigDecimal total = BigDecimal.ZERO;
        for (Map<String, Object> item : items) {
            int qty = (Integer) item.get("quantity");
            int stock = (Integer) item.get("stock");
            if (qty > stock) throw new IllegalStateException("库存不足：" + item.get("name"));
            total = total.add((BigDecimal) item.get("subtotal"));
        }

        Orders order = new Orders();
        order.setOrderNo("OD" + System.currentTimeMillis()
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        order.setUserId(user.getId());
        order.setUsername(user.getUsername());
        order.setTotalAmount(total);
        order.setStatus("PAID");
        order.setReceiverName(receiverName);
        order.setReceiverPhone(receiverPhone);
        order.setReceiverAddress(receiverAddress);
        order.setEmail(email);
        order.setPayTime(LocalDateTime.now());
        orderMapper.insert(order);

        for (Map<String, Object> item : items) {
            OrderItem oi = new OrderItem();
            oi.setOrderId(order.getId());
            oi.setProductId((Long) item.get("productId"));
            oi.setProductName((String) item.get("name"));
            oi.setPrice((BigDecimal) item.get("price"));
            oi.setQuantity((Integer) item.get("quantity"));
            oi.setSubtotal((BigDecimal) item.get("subtotal"));
            orderItemMapper.insert(oi);

            int rows = productMapper.deductStock(oi.getProductId(), oi.getQuantity());
            if (rows == 0) throw new IllegalStateException("扣减库存失败：" + oi.getProductName());
        }

        cartService.clear(user.getId());
        logService.record(user.getId(), user.getUsername(), "ORDER", "PURCHASE",
                "模拟支付下单 " + order.getOrderNo() + "，金额 ￥" + total);

        try {
            mailService.sendOrderConfirm(order);
        } catch (Exception e) {
            log.warn("下单成功但确认邮件处理异常（不影响订单）：{}", e.getMessage());
        }
        return order;
    }

    public List<Orders> listByUser(Long userId) {
        return orderMapper.selectList(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getUserId, userId).orderByDesc(Orders::getId));
    }

    public List<Orders> listAll() {
        return orderMapper.selectList(new LambdaQueryWrapper<Orders>().orderByDesc(Orders::getId));
    }

    public Orders getById(Long id) {
        return orderMapper.selectById(id);
    }

    public List<OrderItem> itemsOf(Long orderId) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
    }

    public void updateStatus(Long id, String status) {
        Orders order = new Orders();
        order.setId(id);
        order.setStatus(status);
        if ("SHIPPED".equals(status)) order.setShipTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }
}
