package com.example.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shop.entity.Cart;
import com.example.shop.entity.Product;
import com.example.shop.mapper.CartMapper;
import com.example.shop.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 购物车服务：加入、修改数量、删除、清空、带商品信息查询 */
@Service
@RequiredArgsConstructor
public class CartService {
    private final CartMapper cartMapper;
    private final ProductMapper productMapper;

    /** 查询购物车，附带商品快照与小计 */
    public List<Map<String, Object>> listWithProduct(Long userId) {
        List<Cart> carts = cartMapper.selectList(
                new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, userId).orderByDesc(Cart::getId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Cart c : carts) {
            Product p = productMapper.selectById(c.getProductId());
            if (p == null) continue;
            Map<String, Object> m = new HashMap<>();
            m.put("cartId", c.getId());
            m.put("productId", p.getId());
            m.put("name", p.getName());
            m.put("price", p.getPrice());
            m.put("image", p.getImage());
            m.put("quantity", c.getQuantity());
            m.put("stock", p.getStock());
            m.put("subtotal", p.getPrice().multiply(BigDecimal.valueOf(c.getQuantity())));
            result.add(m);
        }
        return result;
    }

    /** 加入购物车：已存在则累加数量，否则新增 */
    public String add(Long userId, Long productId, int quantity) {
        Product p = productMapper.selectById(productId);
        if (p == null || p.getStatus() == 0) return "product_unavailable";
        LambdaQueryWrapper<Cart> qw = new LambdaQueryWrapper<>();
        qw.eq(Cart::getUserId, userId).eq(Cart::getProductId, productId);
        Cart exist = cartMapper.selectOne(qw);
        if (exist == null) {
            Cart cart = new Cart();
            cart.setUserId(userId);
            cart.setProductId(productId);
            cart.setQuantity(quantity);
            cartMapper.insert(cart);
        } else {
            exist.setQuantity(exist.getQuantity() + quantity);
            cartMapper.updateById(exist);
        }
        return null;
    }

    public void updateQuantity(Long userId, Long productId, int quantity) {
        LambdaQueryWrapper<Cart> qw = new LambdaQueryWrapper<>();
        qw.eq(Cart::getUserId, userId).eq(Cart::getProductId, productId);
        Cart cart = cartMapper.selectOne(qw);
        if (cart != null) {
            cart.setQuantity(Math.max(1, quantity));
            cartMapper.updateById(cart);
        }
    }

    public void remove(Long userId, Long productId) {
        LambdaQueryWrapper<Cart> qw = new LambdaQueryWrapper<>();
        qw.eq(Cart::getUserId, userId).eq(Cart::getProductId, productId);
        cartMapper.delete(qw);
    }

    public void clear(Long userId) {
        cartMapper.delete(new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, userId));
    }

    public int count(Long userId) {
        return Math.toIntExact(cartMapper.selectCount(new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, userId)));
    }
}
