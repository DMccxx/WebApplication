# 牛蛋商城 — 在线购物网站

网络应用架构与设计课程实验。基于 Spring Boot 3 + Thymeleaf + MyBatis-Plus + MySQL 8 的 B/S 架构在线购物网站。

> **段模雄/202430450559**。
>
> 代码仓库：<https://github.com/DMccxx/WebApplication.git>（main 分支）

## 一、功能清单

**顾客端**
- 用户注册（**两次密码一致性校验**）、登录（区分账号不存在/密码错误提示）、注销（Session 鉴权，密码 BCrypt 加密）
- 商品列表展示、按名称/分类搜索、商品详情
- 购物车：加入、改数量、删除、清空
- 购买流程：浏览/查询 → 加入购物车 → **模拟支付** → 生成订单 → 自动发确认邮件（可配置）→ 查看订单状态与历史
- 个人中心

**管理端（role=ADMIN）**
- 销售统计报表（总销售额、订单数、热销商品 TOP5、近 7 天趋势）
- 商品目录管理（新增、修改、删除、上下架）
- 订单管理与状态流转（已支付→已发货→已完成/取消）
- 客户管理（查看、禁用/启用、**重置用户密码**——密码 BCrypt 加密不可见，仅可重置）
- 浏览/购买行为日志审计

> 支付为**模拟支付**：点击"确认支付"即视为支付成功，订单状态直接置为 PAID，不跳转任何真实支付平台。

## 二、技术栈

| 层 | 技术 |
|----|------|
| 前端 | Thymeleaf 模板 + 原生 CSS |
| 后端 | Spring Boot 3.3.5 / Spring MVC |
| 持久层 | MyBatis-Plus 3.5.9 + mybatis-spring 3.0.3 |
| 数据库 | MySQL 8.0 |
| 安全 | 自定义 Session 拦截器 + BCrypt 密码加密 |
| 构建 | Maven Wrapper（无需本机装 Maven） |

## 三、本地启动

**前置条件**：已安装 JDK 17+（本项目用 JDK 21）、MySQL 8.0。

1. 创建数据库：
   ```sql
   CREATE DATABASE IF NOT EXISTS shop_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
   ```

2. 修改数据库密码（二选一）：
   - 方式 A：设置环境变量 `DB_PASSWORD=你的MySQL密码`
   - 方式 B：直接改 `src/main/resources/application.yml` 中 `spring.datasource.password`

3. 启动应用（项目根目录下）：
   ```bash
   # Windows
   mvnw.cmd spring-boot:run
   # macOS / Linux
   ./mvnw spring-boot:run
   ```
   或打包后运行：
   ```bash
   mvnw.cmd clean package -DskipTests
   java -jar target/shop-1.0.0.jar
   ```

4. 浏览器访问 <http://localhost:8080>

首次启动会自动建表（`schema.sql`）并初始化种子数据（24 件商品 + 2 个账号）。商品覆盖 6 大类（数码配件、服饰鞋包、家居生活、文具办公、美妆个护、食品生鲜），每类 4 件，均配有 AI 生成的商品图片，图片经压缩后打包在 `static/images/products/` 下，不依赖外网。

> 本地默认 8080 端口；线上服务器已配置为 **80 端口**（网址无需带 `:8080`）。

## 四、测试账号

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 管理员 | admin | admin123 |
| 顾客 | demo | demo123 |

也可自行注册新顾客账号。

## 五、确认邮件说明

未配置 SMTP 时，支付成功后邮件以**模拟方式**记录到后台行为日志（`MAIL_SIMULATED`），不影响下单。如需真实发送，在启动时设置环境变量：

```
MAIL_HOST=smtp.qq.com  MAIL_PORT=465  MAIL_USERNAME=你的邮箱  MAIL_PASSWORD=邮箱授权码
```

## 六、目录说明

```
shop/
├── pom.xml                      依赖与构建配置
├── mvnw / mvnw.cmd              Maven 包装器
├── DESIGN.md                    系统设计说明（报告素材）
├── REPORT素材.md                实验报告各章节素材
├── README.md                    本文件
├── deploy.sh                    阿里云一键部署脚本
├── update.sh                    代码更新脚本（传新 jar 后执行）
├── 阿里云部署操作手册.md         服务器部署逐步操作指引
├── src/main/java/com/example/shop/
│   ├── entity/                  数据库实体（6 张表）
│   ├── mapper/                  MyBatis-Plus 数据访问 + 统计 SQL
│   ├── service/                 业务层（下单事务、统计、邮件、日志）
│   ├── controller/              前台与后台控制器
│   ├── interceptor/             登录鉴权拦截器
│   └── config/                  Web 配置、密码器、种子数据、模板属性
└── src/main/resources/
    ├── application.yml          应用配置（数据库/邮件/模板）
    ├── schema.sql               建表脚本
    ├── templates/               Thymeleaf 页面
    └── static/css/style.css     样式
```
