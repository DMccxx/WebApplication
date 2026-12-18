package com.example.shop.config;

import com.example.shop.entity.Product;
import com.example.shop.entity.User;
import com.example.shop.mapper.ProductMapper;
import com.example.shop.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** 启动时初始化种子数据：管理员、测试顾客、若干商品（仅当表为空时插入） */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private final UserMapper userMapper;
    private final ProductMapper productMapper;
    private final BCryptPasswordEncoder encoder;

    @Override
    public void run(String... args) {
        if (userMapper.selectCount(null) == 0) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(encoder.encode("admin123"));
            admin.setRealName("管理员");
            admin.setEmail("admin@example.com");
            admin.setRole("ADMIN");
            admin.setStatus(1);
            userMapper.insert(admin);

            User demo = new User();
            demo.setUsername("demo");
            demo.setPassword(encoder.encode("demo123"));
            demo.setRealName("演示顾客");
            demo.setEmail("demo@example.com");
            demo.setRole("USER");
            demo.setStatus(1);
            userMapper.insert(demo);
            log.info("初始化账号：admin/admin123（管理员）、demo/demo123（顾客）");
        }

        if (productMapper.selectCount(null) == 0) {
            insertProduct("无线蓝牙耳机", "数码配件", "主动降噪 长续航 通勤必备", new BigDecimal("299.00"), 50);
            insertProduct("机械键盘 87键", "数码配件", "青轴手感 游戏办公两用", new BigDecimal("399.00"), 30);
            insertProduct("纯棉宽松T恤", "服饰鞋包", "夏季透气 简约百搭", new BigDecimal("89.00"), 100);
            insertProduct("智能手环 运动版", "数码配件", "心率监测 睡眠分析 50米防水", new BigDecimal("199.00"), 60);
            insertProduct("陶瓷马克杯", "家居生活", "400ml 简约北欧风", new BigDecimal("39.90"), 200);
            insertProduct("精装笔记本", "文具办公", "A5 加厚 商务记录本", new BigDecimal("29.90"), 150);
            insertProduct("便携的移动电源 20000mAh", "数码配件", "快充 大容量 出行必备", new BigDecimal("159.00"), 80);
            insertProduct("防晒遮阳伞", "家居生活", "晴雨两用 防紫外线", new BigDecimal("69.00"), 120);
            log.info("初始化商品：8 件");
        }
    }

    private void insertProduct(String name, String category, String desc, BigDecimal price, int stock) {
        Product p = new Product();
        p.setName(name);
        p.setCategory(category);
        p.setDescription(desc);
        p.setPrice(price);
        p.setStock(stock);
        p.setStatus(1);
        p.setImage(null);
        productMapper.insert(p);
    }
}
