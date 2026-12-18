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
            // 数码配件
            insertProduct("无线蓝牙耳机", "数码配件", "主动降噪 长续航 通勤必备", new BigDecimal("299.00"), 50, "/images/products/p01.jpg");
            insertProduct("机械键盘 87键", "数码配件", "青轴手感 游戏办公两用", new BigDecimal("399.00"), 30, "/images/products/p02.jpg");
            insertProduct("智能手环 运动版", "数码配件", "心率监测 睡眠分析 50米防水", new BigDecimal("199.00"), 60, "/images/products/p03.jpg");
            insertProduct("便携移动电源 20000mAh", "数码配件", "快充 大容量 出行必备", new BigDecimal("159.00"), 80, "/images/products/p04.jpg");
            // 服饰鞋包
            insertProduct("纯棉宽松T恤", "服饰鞋包", "夏季透气 简约百搭", new BigDecimal("89.00"), 100, "/images/products/p05.jpg");
            insertProduct("帆布双肩包", "服饰鞋包", "大容量 学生通勤休闲背包", new BigDecimal("129.00"), 70, "/images/products/p06.jpg");
            insertProduct("棒球帽", "服饰鞋包", "纯棉透气  adjustable 遮阳", new BigDecimal("49.00"), 120, "/images/products/p07.jpg");
            insertProduct("透气运动跑步鞋", "服饰鞋包", "轻量缓震 春夏通勤跑鞋", new BigDecimal("259.00"), 45, "/images/products/p08.jpg");
            // 家居生活
            insertProduct("陶瓷马克杯", "家居生活", "400ml 简约北欧风", new BigDecimal("39.90"), 200, "/images/products/p09.jpg");
            insertProduct("防晒遮阳伞", "家居生活", "晴雨两用 防紫外线", new BigDecimal("69.00"), 120, "/images/products/p10.jpg");
            insertProduct("香薰蜡烛", "家居生活", "天然大豆蜡 舒缓助眠", new BigDecimal("59.00"), 90, "/images/products/p11.jpg");
            insertProduct("布艺抱枕", "家居生活", "柔软亲肤 客厅沙发靠垫", new BigDecimal("79.00"), 80, "/images/products/p12.jpg");
            // 文具办公
            insertProduct("精装笔记本", "文具办公", "A5 加厚 商务记录本", new BigDecimal("29.90"), 150, "/images/products/p13.jpg");
            insertProduct("中性笔套装", "文具办公", "0.5mm 黑色签字笔 12支装", new BigDecimal("19.90"), 300, "/images/products/p14.jpg");
            insertProduct("LED桌面台灯", "文具办公", "护眼可调光 学习办公", new BigDecimal("139.00"), 50, "/images/products/p15.jpg");
            insertProduct("文件收纳盒", "文具办公", "多层整理 桌面文件盒", new BigDecimal("35.00"), 180, "/images/products/p16.jpg");
            // 美妆个护
            insertProduct("氨基酸洗面奶", "美妆个护", "温和清洁 保湿不紧绷", new BigDecimal("68.00"), 110, "/images/products/p17.jpg");
            insertProduct("电动牙刷", "美妆个护", "声波震动 四种模式 防水", new BigDecimal("199.00"), 60, "/images/products/p18.jpg");
            insertProduct("滋润护手霜", "美妆个护", "秋冬保湿 不油腻 便携", new BigDecimal("39.00"), 200, "/images/products/p19.jpg");
            insertProduct("不锈钢保温杯", "美妆个护", "316内胆 长效保温 500ml", new BigDecimal("89.00"), 130, "/images/products/p20.jpg");
            // 食品生鲜
            insertProduct("挂耳咖啡", "食品生鲜", "现磨醇香 便携滤挂 10袋装", new BigDecimal("88.00"), 100, "/images/products/p21.jpg");
            insertProduct("坚果礼盒", "食品生鲜", "混合坚果 每日营养 送礼佳品", new BigDecimal("128.00"), 80, "/images/products/p22.jpg");
            insertProduct("天然蜂蜜", "食品生鲜", "农家土蜂蜜 纯正无添加 500g", new BigDecimal("79.00"), 90, "/images/products/p23.jpg");
            insertProduct("黑巧克力", "食品生鲜", "72%可可 醇香微苦 休闲零食", new BigDecimal("45.00"), 150, "/images/products/p24.jpg");
            log.info("初始化商品：24 件（6 大类）");
        }
    }

    private void insertProduct(String name, String category, String desc, BigDecimal price, int stock, String image) {
        Product p = new Product();
        p.setName(name);
        p.setCategory(category);
        p.setDescription(desc);
        p.setPrice(price);
        p.setStock(stock);
        p.setStatus(1);
        p.setImage(image);
        productMapper.insert(p);
    }
}
