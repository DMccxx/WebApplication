package com.example.shop.service;

import com.example.shop.mapper.OrderMapper;
import com.example.shop.mapper.ProductMapper;
import com.example.shop.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/** 统计服务：为后台销售统计报表提供数据 */
@Service
@RequiredArgsConstructor
public class StatService {
    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final ProductMapper productMapper;

    public Map<String, Object> dashboard() {
        Map<String, Object> m = new HashMap<>();
        m.put("totalSales", orderMapper.sumSales());
        m.put("paidOrders", orderMapper.countPaidOrders());
        m.put("allOrders", orderMapper.countAllOrders());
        m.put("userCount", userMapper.selectCount(null));
        m.put("productCount", productMapper.selectCount(null));
        m.put("hotProducts", orderMapper.hotProducts());
        m.put("dailySales", orderMapper.dailySales());
        return m;
    }
}
