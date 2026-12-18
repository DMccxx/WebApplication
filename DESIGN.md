# 在线购物网站 — 系统设计

> 本文件对应实验报告「系统设计」部分，可直接引用。

## 1. 系统整体架构

采用典型 B/S 三层架构，单体应用部署：

```
浏览器 (Browser)
   │  HTTP
   ▼
┌─────────────────────────────────────────────┐
│ Spring Boot 应用（单体 jar）                 │
│  ┌───────────────────────────────────────┐  │
│  │ 表现层：Thymeleaf 模板 + Controller    │  │
│  ├───────────────────────────────────────┤  │
│  │ 业务层：Service（事务、校验、统计）     │  │
│  ├───────────────────────────────────────┤  │
│  │ 数据层：MyBatis-Plus Mapper            │  │
│  └───────────────────────────────────────┘  │
│  横切：Session 鉴权拦截器 / 行为日志 / 邮件  │
└─────────────────────────────────────────────┘
   │  JDBC
   ▼
MySQL 8.0 (shop_db)
```

## 2. 模块划分

| 模块 | 主要功能 | 顾客 | 管理员 |
|------|----------|:----:|:------:|
| 用户模块 | 注册（确认密码校验）、登录（错误类型区分）、注销、Session 管理、管理员重置密码 | ✓ | ✓ |
| 商品模块 | 商品列表/搜索/详情、商品增删改 | 浏览 | 管理 |
| 购物车模块 | 加入、改数量、删除、清空 | ✓ | — |
| 订单模块 | 模拟支付下单、状态流转、历史查询 | ✓ | 管理 |
| 统计模块 | 销售额、订单数、热销商品报表 | — | ✓ |
| 日志模块 | 浏览/购买/登录行为记录与查询 | 产生 | 查看 |
| 邮件模块 | 支付成功后发送确认邮件（可配置，无 SMTP 时模拟） | ✓ | — |

## 3. 数据库设计

共 6 张表（详见 `src/main/resources/schema.sql`）：

- `user`：用户/管理员，BCrypt 密码，role 字段区分角色。
- `product`：商品，含价格、库存、上下架状态。
- `cart`：购物车，(user_id, product_id) 唯一。
- `orders`：订单，订单编号唯一，状态字段记录流转。
- `order_item`：订单明细，保存商品快照。
- `behavior_log`：行为日志，记录浏览/购买/登录。

## 4. 核心业务流程

```
浏览/查询商品 → 加入购物车 → 填写收货信息 → 模拟支付
   → 生成订单（状态 PAID）→ 扣减库存 → 清空购物车
   → 写行为日志 → 发送确认邮件 → 顾客查看订单状态/历史
```

订单状态：`PENDING → PAID → SHIPPED → COMPLETED`，另支持 `CANCELLED`。

## 5. 接口约定

采用 RESTful 风格，统一返回视图或重定向。主要路由：

| 路由 | 说明 |
|------|------|
| GET / | 首页（商品列表） |
| GET /product/{id} | 商品详情 |
| GET /login, /register | 登录/注册页 |
| POST /user/login, /user/register, /user/logout | 用户操作（注册含 confirmPassword 校验） |
| GET /cart, POST /cart/add, POST /cart/update, POST /cart/remove | 购物车 |
| POST /order/checkout | 模拟支付下单 |
| GET /orders, /orders/{id} | 订单列表/详情 |
| GET /admin/** | 管理端页面（需 ADMIN 角色） |
| POST /admin/product/save, /delete | 商品管理 |
| POST /admin/order/status | 订单状态更新 |
| POST /admin/user/status | 用户禁用/启用 |
| POST /admin/user/resetPassword | 管理员重置用户密码（BCrypt 覆盖） |

> 鉴权失败时用英文错误码重定向（`login_required` / `admin_required` / `no_permission` / `no_user` / `bad_credentials`），
> 由模板映射为中文提示，避免未编码中文进入 URL 导致 Tomcat 400 白屏。

## 6. 目录结构

```
shop/
├── pom.xml
├── mvnw / mvnw.cmd          # Maven Wrapper，无需本机安装 Maven
├── src/main/resources/
│   ├── application.yml
│   ├── schema.sql
│   ├── templates/           # Thymeleaf 页面
│   └── static/css/style.css
└── src/main/java/com/example/shop/
    ├── entity/              # 实体类
    ├── mapper/              # MyBatis-Plus Mapper
    ├── service/             # 业务逻辑
    ├── controller/          # 页面与接口
    ├── interceptor/         # 登录鉴权
    └── config/              # 拦截器注册、种子数据初始化
```
