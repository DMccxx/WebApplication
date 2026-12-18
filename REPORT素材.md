# 实验报告素材（牛蛋商城）

> 按实验报告模板组织，把本文件内容填入 `实验报告模板.docx` 对应章节即可。截图部分用本机浏览器实际操作后截取（见"功能测试"章节的操作路径）。

---

## 一、实验题目和要求

**题目**：设计并实现一个在线购物网站的开发和在线部署。

**基本功能要求**：
- 顾客：注册/登录/注销；展示产品列表（浏览/查询）；购买流程（浏览查询→加入购物车→付款→发送电子邮件确认发货）；查看订单状态和历史。
- 销售管理：商品目录管理（增删改）；订单管理与销售统计报表；浏览/购买日志记录。

**本实验完成情况**：以上基本功能全部实现，支付按题目要求采用模拟方式，数据库使用 MySQL 8.0。

---

## 二、设计思路（系统整体架构与模块介绍）

采用 B/S 三层架构，前端 Thymeleaf 服务端渲染，后端 Spring Boot 单体应用，MySQL 持久化，一次打包为一个 jar 部署。

```
浏览器 → Spring Boot 应用（Controller → Service → Mapper）→ MySQL
横切关注点：Session 登录鉴权拦截器、行为日志、确认邮件
```

**六大模块**：用户模块、商品模块、购物车模块、订单模块、统计模块、日志模块。各模块职责与顾客/管理员权限划分详见 `DESIGN.md`。

**数据库设计**：6 张表 —— user（用户）、product（商品）、cart（购物车）、orders（订单）、order_item（订单明细）、behavior_log（行为日志）。各表字段、类型与索引见 `src/main/resources/schema.sql`。

**核心业务流程**：
浏览/查询商品 → 加入购物车 → 填写收货信息 → 模拟支付 → 生成订单（状态 PAID）→ 事务内扣减库存 → 清空购物车 → 写行为日志 → 发送确认邮件 → 顾客查看订单历史。

---

## 三、实验代码（关键代码与说明）

代码托管地址：`https://github.com/DMccxx/WebApplication.git`（main 分支，提交 `c955b24`）
readme.md 中已注明学号姓名及文件说明。

### 关键代码 1：下单事务（OrderService.checkout）

这是整个系统的核心，用 `@Transactional` 保证"生成订单—扣库存—清购物车"的原子性，库存用带条件的 UPDATE 防超卖。

```java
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
    order.setStatus("PAID");                    // 模拟支付：直接已支付
    order.setPayTime(LocalDateTime.now());
    orderMapper.insert(order);

    for (Map<String, Object> item : items) {
        OrderItem oi = new OrderItem();
        // ... 填充明细（保存商品快照）...
        orderItemMapper.insert(oi);

        // 条件扣减库存：stock >= qty 才更新，防止超卖
        int rows = productMapper.deductStock(oi.getProductId(), oi.getQuantity());
        if (rows == 0) throw new IllegalStateException("扣减库存失败：" + oi.getProductName());
    }

    cartService.clear(user.getId());            // 清空购物车
    logService.record(user.getId(), user.getUsername(), "ORDER", "PURCHASE", "...");
    mailService.sendOrderConfirm(order);        // 确认邮件（未配 SMTP 则模拟）
    return order;
}
```

### 关键代码 2：登录鉴权拦截器（AuthInterceptor）

保护购物车、订单和管理端；未登录跳转登录页，非管理员拒绝访问管理端。

```java
public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
    String path = request.getRequestURI();
    User user = (User) request.getSession().getAttribute("loginUser");
    if (path.startsWith("/admin")) {
        if (user == null) { response.sendRedirect("/login?error=admin_required"); return false; }
        if (!"ADMIN".equals(user.getRole())) { response.sendRedirect("/?error=no_permission"); return false; }
    } else {
        if (user == null) { response.sendRedirect("/login?error=login_required"); return false; }
    }
    return true;
}
```

> 说明：错误提示用**英文错误码**（如 `login_required`）通过 URL 传递，登录页再用 `th:switch` 映射成中文文案。
> 若把中文直接拼进重定向 URL，Tomcat 10 会因未编码字符返回 400（白屏）——这是开发中实际遇到并修复的问题。登录页映射示例：
> ```html
> <span th:case="'login_required'">请先登录账号后再查看购物车 / 订单。</span>
> <span th:case="'no_user'">账号不存在，请检查用户名，或先注册新账号。</span>
> <span th:case="'bad_credentials'">用户名或密码错误，请重新输入。</span>
> ```

### 关键代码 3：模拟支付确认邮件（MailService）

配置了 SMTP 则真实发送；未配置则降级为模拟，仅写日志，保证实验环境无邮箱也能完整跑通购买流程。

```java
public void sendOrderConfirm(Orders order) {
    String to = order.getEmail();
    if (to == null || to.isBlank()) return;
    // ... 构造主题与正文 ...
    if (fromAddress.isBlank()) {
        log.info("[模拟邮件] 收件人={} 主题={}", to, subject);
        logService.record(..., "MAIL_SIMULATED", "模拟发送确认邮件至 " + to);
        return;
    }
    mailSender.send(msg);   // 真实发送
}
```

### 关键代码 4：注册确认密码与登录错误区分（UserController / UserService）

注册时要求两次输入密码一致；登录时用 `existsByUsername` 区分「账号不存在」与「密码错误」两种提示，避免用户困惑。

```java
// 注册：两次密码一致性校验
@PostMapping("/user/register")
public String register(@RequestParam String username, @RequestParam String password,
                       @RequestParam String confirmPassword, ..., Model model) {
    if (!password.equals(confirmPassword)) {
        model.addAttribute("error", "两次输入的密码不一致，请重新输入");
        model.addAttribute("username", username);   // 失败时回填用户名
        return "register";
    }
    ...
}

// 登录：区分账号不存在 / 密码错误 / 被禁用，返回不同英文错误码
String code = userService.login(username, password);
if (code != null) return "redirect:/login?error=" + code;
```

### 关键代码 5：管理员重置密码（UserService.resetPassword）

客户管理页提供「重置密码」入口（BCrypt 覆盖，**不存储、不显示明文**）。原需求"查看所有人密码"因违反安全原则改为更规范的"重置"方案。

```java
public void resetPassword(Long userId, String newPassword) {
    User user = new User();
    user.setId(userId);
    user.setPassword(passwordEncoder.encode(newPassword));  // BCrypt 加密后覆盖
    userMapper.updateById(user);
}
```

其余代码（Controller、Mapper、实体、模板）见项目源码，均有中文注释。

---

## 四、功能测试

**测试方法**：本地启动应用，用浏览器按用户角色走完整流程，并结合 MySQL 查询验证数据一致性；用 curl 做接口级回归测试。

**测试过程与结果**（每一项均可用浏览器截图作为报告截图）：

| 序号 | 测试项 | 操作路径 | 预期结果 | 实测结果 |
|------|--------|----------|----------|----------|
| 1 | 商品列表 | 访问首页 | 显示 8 件商品 | ✅ 通过 |
| 2 | 商品搜索 | 首页搜索框输入"耳机" | 显示"无线蓝牙耳机" | ✅ 通过（1 件）|
| 3 | 用户注册 | 注册 testuser | 注册成功跳转登录 | ✅ 通过 |
| 3b | 注册确认密码 | 两次密码输入不一致 | 拦截并提示"两次输入的密码不一致"，不创建账号 | ✅ 通过 |
| 4 | 登录/注销 | 用 testuser 登录 | 跳转首页，导航栏显示用户名 | ✅ 通过 |
| 4b | 登录错误提示 | 账号不存在 / 密码错误 | 分别提示"账号不存在"/"用户名或密码错误"，不再白屏 | ✅ 通过 |
| 5 | 加入购物车 | 商品详情加 2 件耳机 | 购物车显示小计 598.00 | ✅ 通过 |
| 6 | 修改/删除购物车 | 改数量、删除 | 小计同步更新 | ✅ 通过 |
| 7 | 模拟支付下单 | 结算页填信息并确认支付 | 跳转订单详情，状态 PAID | ✅ 通过 |
| 8 | 库存扣减 | 下单后查数据库 | 耳机库存 50→48 | ✅ 通过 |
| 9 | 购物车自动清空 | 下单后再看购物车 | 显示"购物车还是空的" | ✅ 通过 |
| 10 | 订单状态与历史 | 我的订单/订单详情 | 可见订单号、金额、状态 | ✅ 通过 |
| 11 | 管理端鉴权 | 游客访问 /cart、/admin | 跳转登录页 | ✅ 通过 |
| 12 | 管理员登录 | admin 登录 | 跳转 /admin 统计页 | ✅ 通过 |
| 13 | 销售统计报表 | 管理后台首页 | 总销售额 598.00、热销 TOP5 | ✅ 通过 |
| 14 | 商品管理 | 新增/编辑/删除商品 | 数据库与列表同步 | ✅ 通过 |
| 15 | 订单管理 | 更新订单状态为已发货 | 状态变更、发货时间写入 | ✅ 通过 |
| 16 | 客户管理 | 禁用某用户 | 该用户无法登录 | ✅ 通过 |
| 16b | 管理员重置密码 | 客户管理页重置某用户密码 | 新密码可登录、旧密码失效，明文不可逆 | ✅ 通过 |
| 17 | 行为日志 | 管理端查看日志 | 记录 REGISTER/LOGIN/ADD/PURCHASE/MAIL | ✅ 通过 |
| 18 | 确认邮件 | 下单后查日志 | 记录 MAIL_SIMULATED | ✅ 通过 |

**建议截图清单**：①首页商品列表 ②购物车 ③结算页 ④订单详情（PAID）⑤管理端销售统计 ⑥商品管理 ⑦行为日志。

---

## 五、应用部署

**部署方案**：打包为可执行 jar，部署到阿里云轻量应用服务器（Alibaba Cloud Linux 4），MySQL 同机部署，应用直接监听 80 端口（以 root 运行，无需 Nginx 反向代理），用 systemd 托管服务实现开机自启与崩溃重启。整个环境安装、建库、部署由 `deploy.sh` 一键脚本完成。

**详细步骤**（完整逐字操作见 `阿里云部署操作手册.md`）：

1. 在阿里云控制台放行防火墙 TCP 80 端口（授权对象 `0.0.0.0/0`）。

2. 把 `shop-1.0.0.jar` 和 `deploy.sh` 上传到服务器 `/root/`，执行一键部署：
   ```bash
   bash /root/deploy.sh
   ```
   脚本自动完成：安装 JDK 21、安装并启动 MySQL、创建 `shop_db` 数据库与账号、把 jar 部署到 `/opt/shop/shop.jar`、注册 systemd 服务并启动。

3. systemd 服务配置 `/etc/systemd/system/shop.service`（应用直接监听 80，数据库密码经环境变量注入，不写死在配置文件）：
   ```ini
   [Unit]
   Description=牛蛋商城 Online Shop
   After=network.target mysqld.service
   [Service]
   User=root
   Environment=DB_PASSWORD=数据库密码
   ExecStart=/usr/bin/java -jar /opt/shop/shop.jar --server.port=80 --server.address=0.0.0.0
   Restart=always
   [Install]
   WantedBy=multi-user.target
   ```

4. 服务管理常用命令：
   ```bash
   systemctl restart shop      # 重启
   systemctl status shop       # 查看状态
   journalctl -u shop -n 50    # 查看日志
   ```

5. 浏览器访问 `http://服务器公网IP/` 验证（80 端口，网址无需带 `:8080`）；在报告填写部署地址与测试账号口令。

**版本更新**：代码改动后只需上传新 jar 到 `/root/`，执行 `bash /root/update.sh`，脚本自动复制到 `/opt/shop/shop.jar`、重启并自检（服务实际只读取 `/opt/shop/shop.jar`，这是必须注意的一点）。

> 若无云服务器，可先用本机 `java -jar` + 内网穿透（如 cpolar/ngrok）生成临时公网地址用于演示。

---

## 六、参考文献

1. Spring Boot 官方文档：https://docs.spring.io/spring-boot/docs/3.3.5/reference/
2. MyBatis-Plus 官方文档：https://baomidou.com/
3. Thymeleaf 官方文档：https://www.thymeleaf.org/documentation.html
4. MySQL 8.0 官方文档：https://dev.mysql.com/doc/
5. 《Spring Boot 实战》（Craig Walls 著）
6. RESTful API 设计规范（Roy Fielding 论文）

---

## 七、小结（AI 辅助完成的心得体会）

**提示词使用**：把实验说明（ex.html 幻灯片 + 实验报告模板）交给 AI 阅读，让其先输出需求清单与系统设计，再按"先设计后编码"逐个模块生成代码；遇到编译/启动错误时，把报错日志直接贴给 AI 定位（如 mybatis-spring 版本冲突、端口被环境变量覆盖）。

**效率提升**：原本需要手写的前后端代码、SQL、页面模板和排错，AI 在数十分钟内完成初版并跑通；联调阶段 AI 用脚本自动模拟注册→下单→后台验证的完整链路，快速发现并修复了依赖兼容问题。

**能力提高**：通过本实验加深了对 B/S 三层架构、Spring Boot 自动配置、事务与库存并发、Session 鉴权、REST 路由的理解；学会了用 Maven Wrapper 管理构建、用环境变量治理配置。

**局限性与展望**：AI 生成的代码需要人工审查安全性与边界条件（如 CSRF 防护、支付幂等、并发超卖的更严格处理）；复杂业务仍需人工设计。未来可引入 Redis 缓存、消息队列解耦邮件发送、JWT 无状态鉴权，并补充单元测试覆盖率。

---

## 八、代码托管与交付清单

- [x] GitHub 仓库地址：`https://github.com/DMccxx/WebApplication.git`（main 分支）
- [x] readme.md 已注明学号和姓名（段模雄 / 202430450559）
- [ ] 部署在线地址：`http://服务器公网IP/`（在报告填写你的实际公网 IP）
- [x] 测试账号口令：管理员 `admin` / `admin123`，顾客 `demo` / `demo123`
- [ ] 电子版报告文件名：`学号_姓名.doc` 或 `学号_姓名.pdf`
