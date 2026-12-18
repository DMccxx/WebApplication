#!/bin/bash
# ============================================================
# 牛蛋商城 一键部署脚本
# 适用：Alibaba Cloud Linux 3/4、CentOS 7/8/9、Ubuntu 20.04+
# 用法：把本脚本和 shop-1.0.0.jar 上传到服务器的 /root/ 后，执行：
#       bash /root/deploy.sh
# ============================================================

echo "=========================================="
echo "        牛蛋商城  一键部署"
echo "=========================================="

# ---------- 配置区 ----------
APP_DIR=/opt/shop
JAR_SRC=/root/shop-1.0.0.jar
JAR_DST=$APP_DIR/shop.jar
DB_PASS='请填写服务器数据库root密码'
APP_PORT=80

# ---------- 1. 检测包管理器 ----------
if command -v dnf >/dev/null 2>&1; then
    PKG="dnf"
elif command -v yum >/dev/null 2>&1; then
    PKG="yum"
else
    PKG="apt"
fi
echo "包管理器: $PKG"

# ---------- 2. 安装 JDK 21 ----------
echo ""
echo "[1/6] 安装 JDK 21 ..."
JAVA_BIN=/usr/bin/java
if ! $JAVA_BIN -version 2>&1 | grep -Eq '"21\.'; then
    if [ "$PKG" = "apt" ]; then
        apt update -y >/dev/null 2>&1
        apt install -y openjdk-21-jdk >/dev/null 2>&1
    else
        $PKG install -y java-21-openjdk >/dev/null 2>&1
    fi
fi
if ! $JAVA_BIN -version 2>&1 | grep -Eq '"21\.'; then
    echo "  软件源无 JDK21，改用下载方式 ..."
    cd /tmp
    curl -sL --noproxy '*' -o jdk21.tar.gz "https://api.adoptium.net/v3/binary/latest/21/ga/linux/x64/jdk/hotspot/normal/eclipse"
    mkdir -p /opt/jdk21
    tar -xzf jdk21.tar.gz -C /opt/jdk21 --strip-components=1
    JAVA_BIN=/opt/jdk21/bin/java
fi
echo "  Java 版本: $($JAVA_BIN -version 2>&1 | head -1)"

# ---------- 3. 安装数据库 ----------
echo ""
echo "[2/6] 安装 MySQL / MariaDB ..."
if ! command -v mysqld >/dev/null 2>&1 && ! command -v mariadbd >/dev/null 2>&1; then
    if [ "$PKG" = "apt" ]; then
        apt install -y mysql-server >/dev/null 2>&1 || apt install -y mariadb-server >/dev/null 2>&1
    else
        $PKG install -y mysql-server >/dev/null 2>&1 || $PKG install -y mariadb-server >/dev/null 2>&1
    fi
fi
echo "  数据库安装完成"

# ---------- 4. 启动数据库 ----------
echo ""
echo "[3/6] 启动数据库 ..."
if command -v systemctl >/dev/null 2>&1; then
    systemctl start mysqld 2>/dev/null || systemctl start mariadb 2>/dev/null || systemctl start mysql 2>/dev/null
    systemctl enable mysqld 2>/dev/null || systemctl enable mariadb 2>/dev/null || systemctl enable mysql 2>/dev/null
else
    service mysqld start 2>/dev/null || service mariadb start 2>/dev/null || service mysql start 2>/dev/null
fi
sleep 3

# 判断数据库登录方式（空密码 / 临时密码）
if mysql -uroot -e "SELECT 1" >/dev/null 2>&1; then
    MYSQL_CMD="mysql -uroot"
else
    TEMP=""
    for LOG in /var/log/mysqld.log /var/log/mysql/error.log /var/log/mariadb/mariadb.log; do
        if [ -f "$LOG" ]; then
            TEMP=$(grep -i 'temporary password' "$LOG" 2>/dev/null | tail -1 | sed 's/.*: //')
            [ -n "$TEMP" ] && break
        fi
    done
    if [ -n "$TEMP" ]; then
        MYSQL_CMD="mysql -uroot -p${TEMP}"
    else
        MYSQL_CMD="mysql -uroot"
    fi
fi

# ---------- 5. 建库并设密码 ----------
echo ""
echo "[4/6] 创建数据库并设置密码 ..."
$MYSQL_CMD <<SQL 2>/dev/null
ALTER USER 'root'@'localhost' IDENTIFIED BY '${DB_PASS}';
CREATE DATABASE IF NOT EXISTS shop_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
FLUSH PRIVILEGES;
SQL
if [ $? -eq 0 ]; then
    echo "  数据库准备完成"
else
    echo "  [警告] 数据库设置可能未成功，请把本页截图发我"
fi

# ---------- 6. 部署 jar ----------
echo ""
echo "[5/6] 部署应用文件 ..."
if [ ! -f "$JAR_SRC" ]; then
    echo "  [错误] 没找到 $JAR_SRC"
    echo "  请先把 shop-1.0.0.jar 上传到 /root/ 目录"
    exit 1
fi
mkdir -p $APP_DIR
cp $JAR_SRC $JAR_DST
echo "  已部署到: $JAR_DST"

# ---------- 7. 注册服务并启动 ----------
echo ""
echo "[6/6] 注册后台服务并启动 ..."
cat > /etc/systemd/system/shop.service <<EOF
[Unit]
Description=Yungou Online Shop
After=network.target mysqld.service mariadb.service mysql.service

[Service]
Type=simple
User=root
WorkingDirectory=$APP_DIR
Environment=DB_PASSWORD=${DB_PASS}
ExecStart=${JAVA_BIN} -jar $JAR_DST --server.port=${APP_PORT} --server.address=0.0.0.0
Restart=always
RestartSec=5

[Install]
WantedBy=multi-user.target
EOF
systemctl daemon-reload
systemctl enable shop >/dev/null 2>&1
systemctl restart shop
echo "  应用启动中，请稍候 ..."
sleep 30

# ---------- 8. 结果验证 ----------
echo ""
echo "=========================================="
echo "            部署结果"
echo "=========================================="
if systemctl is-active --quiet shop; then
    echo "  应用状态: 运行中"
else
    echo "  应用状态: 启动失败"
    echo "  最近日志："
    journalctl -u shop -n 30 --no-pager 2>/dev/null | tail -30
fi
HTTP=$(curl -s --noproxy '*' -o /dev/null -w '%{http_code}' http://127.0.0.1:${APP_PORT}/ 2>/dev/null)
echo "  本机访问码: $HTTP  （200 表示网站正常）"
PUB=$(curl -s --noproxy '*' --max-time 5 ifconfig.me 2>/dev/null)
echo "  公网地址: http://${PUB}:${APP_PORT}"
echo "  测试账号: admin/admin123（管理员） demo/demo123（顾客）"
echo "=========================================="
echo "  最后一步：去阿里云控制台防火墙放行 ${APP_PORT} 端口"
echo "=========================================="
