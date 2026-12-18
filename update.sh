#!/bin/bash
# ============================================================
# 牛蛋商城 一键更新脚本（已部署过、只改代码时用）
# 用法：
#   1. 把新的 shop-1.0.0.jar 上传到服务器 /root/ 覆盖旧文件
#   2. 在服务器执行： bash /root/update.sh
# 说明：服务实际读取的是 /opt/shop/shop.jar，本脚本负责把新 jar
#       复制过去、彻底杀掉旧进程、重启服务并自检。
# ============================================================

APP_DIR=/opt/shop
JAR_SRC=/root/shop-1.0.0.jar
JAR_DST=$APP_DIR/shop.jar
APP_PORT=80

echo "=========================================="
echo "        牛蛋商城  一键更新"
echo "=========================================="

if [ ! -f "$JAR_SRC" ]; then
    echo "[错误] 没找到 $JAR_SRC，请先把新 jar 上传到 /root/"
    exit 1
fi

echo "[1/4] 复制新 jar 到服务目录 $JAR_DST"
mkdir -p "$APP_DIR"
cp "$JAR_SRC" "$JAR_DST"
echo "  新 jar 指纹: $(md5sum "$JAR_DST" | awk '{print $1}')"

echo "[2/4] 停止服务并清理旧进程"
systemctl stop shop 2>/dev/null
sleep 2
ps -ef | grep '[s]hop.jar' | awk '{print $2}' | xargs -r kill -9
sleep 1

echo "[3/4] 启动服务"
systemctl start shop
sleep 12

echo "[4/4] 自检"
echo "  服务状态: $(systemctl is-active shop)"
echo "  游客访问购物车的跳转（应含 login_required）:"
curl -s -D - -o /dev/null "http://127.0.0.1:${APP_PORT}/cart" | grep -iE 'HTTP/|Location:'

echo "=========================================="
echo "更新完成。若上面 Location 含 login_required，"
echo "请在浏览器按 Ctrl+F5 强制刷新后验证。"
echo "=========================================="
