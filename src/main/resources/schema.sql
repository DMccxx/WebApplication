-- ============================================================
-- 在线购物网站 数据库建表脚本 (MySQL 8.0)
-- 执行方式：应用启动时 Spring Boot 自动执行本脚本 (spring.sql.init.mode=always)
-- 前置条件：请先手动创建数据库 shop_db（见 README.md）
-- ============================================================

-- 用户表：顾客与管理员共用，role 区分角色
CREATE TABLE IF NOT EXISTS `user` (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(50)  NOT NULL COMMENT '登录用户名',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密后的密码',
    real_name   VARCHAR(50)  DEFAULT NULL COMMENT '真实姓名',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    email       VARCHAR(100) DEFAULT NULL COMMENT '邮箱（用于确认邮件）',
    role        VARCHAR(10)  NOT NULL DEFAULT 'USER' COMMENT '角色：USER 顾客 / ADMIN 管理员',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 正常 / 0 禁用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

-- 商品表
CREATE TABLE IF NOT EXISTS product (
    id          BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    name        VARCHAR(100)   NOT NULL COMMENT '商品名称',
    category    VARCHAR(50)    DEFAULT NULL COMMENT '商品分类',
    description TEXT           DEFAULT NULL COMMENT '商品描述',
    price       DECIMAL(10, 2) NOT NULL COMMENT '单价',
    stock       INT            NOT NULL DEFAULT 0 COMMENT '库存',
    image       VARCHAR(255)   DEFAULT NULL COMMENT '图片地址',
    status      TINYINT        NOT NULL DEFAULT 1 COMMENT '状态：1 上架 / 0 下架',
    create_time DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_product_category (category)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品表';

-- 购物车表：一个用户对一个商品只有一条记录
CREATE TABLE IF NOT EXISTS cart (
    id         BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id    BIGINT   NOT NULL COMMENT '用户 ID',
    product_id BIGINT   NOT NULL COMMENT '商品 ID',
    quantity   INT      NOT NULL DEFAULT 1 COMMENT '数量',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_cart_user_product (user_id, product_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '购物车表';

-- 订单表
CREATE TABLE IF NOT EXISTS orders (
    id               BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_no         VARCHAR(32)    NOT NULL COMMENT '订单编号',
    user_id          BIGINT         NOT NULL COMMENT '用户 ID',
    username         VARCHAR(50)    DEFAULT NULL COMMENT '下单用户名（冗余，便于统计）',
    total_amount     DECIMAL(10, 2) NOT NULL COMMENT '订单总金额',
    status           VARCHAR(20)    NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING 待支付 / PAID 已支付 / SHIPPED 已发货 / COMPLETED 已完成 / CANCELLED 已取消',
    receiver_name    VARCHAR(50)    DEFAULT NULL COMMENT '收货人',
    receiver_phone   VARCHAR(20)    DEFAULT NULL COMMENT '收货手机号',
    receiver_address VARCHAR(200)   DEFAULT NULL COMMENT '收货地址',
    email            VARCHAR(100)   DEFAULT NULL COMMENT '确认邮件接收邮箱',
    create_time      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
    pay_time         DATETIME       DEFAULT NULL COMMENT '支付时间',
    ship_time        DATETIME       DEFAULT NULL COMMENT '发货时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_orders_no (order_no),
    KEY idx_orders_user (user_id),
    KEY idx_orders_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单表';

-- 订单明细表
CREATE TABLE IF NOT EXISTS order_item (
    id           BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_id     BIGINT         NOT NULL COMMENT '订单 ID',
    product_id   BIGINT         NOT NULL COMMENT '商品 ID',
    product_name VARCHAR(100)   NOT NULL COMMENT '商品名称（冗余快照）',
    price        DECIMAL(10, 2) NOT NULL COMMENT '下单单价（冗余快照）',
    quantity     INT            NOT NULL COMMENT '数量',
    subtotal     DECIMAL(10, 2) NOT NULL COMMENT '小计',
    PRIMARY KEY (id),
    KEY idx_item_order (order_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单明细表';

-- 行为日志表：记录浏览 / 购买 / 登录等行为
CREATE TABLE IF NOT EXISTS behavior_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT       DEFAULT NULL COMMENT '用户 ID（游客为空）',
    username    VARCHAR(50)  DEFAULT NULL COMMENT '用户名',
    module      VARCHAR(30)  DEFAULT NULL COMMENT '模块：PRODUCT / CART / ORDER / USER',
    action      VARCHAR(50)  DEFAULT NULL COMMENT '动作：VIEW / ADD / PURCHASE / LOGIN 等',
    detail      VARCHAR(255) DEFAULT NULL COMMENT '描述',
    ip          VARCHAR(50)  DEFAULT NULL COMMENT '访问 IP',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '时间',
    PRIMARY KEY (id),
    KEY idx_log_user (user_id),
    KEY idx_log_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '行为日志表';
