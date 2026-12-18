package com.example.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shop.entity.Product;
import com.example.shop.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** 商品服务：前台浏览查询 + 后台增删改 */
@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductMapper productMapper;

    /** 前台：上架商品列表，支持按名称/分类模糊搜索 */
    public List<Product> listOnSale(String keyword) {
        LambdaQueryWrapper<Product> qw = new LambdaQueryWrapper<>();
        qw.eq(Product::getStatus, 1);
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(Product::getName, keyword).or().like(Product::getCategory, keyword));
        }
        qw.orderByDesc(Product::getId);
        return productMapper.selectList(qw);
    }

    /** 后台：全部商品（含下架） */
    public List<Product> listAll() {
        return productMapper.selectList(new LambdaQueryWrapper<Product>().orderByDesc(Product::getId));
    }

    public Product getById(Long id) {
        return productMapper.selectById(id);
    }

    /** 新增或修改商品 */
    public void save(Product product) {
        if (product.getId() == null) {
            if (product.getStatus() == null) product.setStatus(1);
            if (product.getStock() == null) product.setStock(0);
            productMapper.insert(product);
        } else {
            productMapper.updateById(product);
        }
    }

    public void delete(Long id) {
        productMapper.deleteById(id);
    }

    public int deductStock(Long id, int qty) {
        return productMapper.deductStock(id, qty);
    }
}
