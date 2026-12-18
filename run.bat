@echo off
chcp 65001 >nul
REM ============================================================
REM 牛蛋商城 一键启动脚本（Windows）
REM 使用前请先：1) 创建数据库 shop_db  2) 设置 DB_PASSWORD
REM ============================================================
setlocal

if "%DB_PASSWORD%"=="" (
    echo [提示] 未设置 DB_PASSWORD 环境变量，将使用 application.yml 中的默认密码。
    echo        如需修改，请执行：set DB_PASSWORD=你的MySQL密码
)

if not exist "target\shop-1.0.0.jar" (
    echo [1/2] 正在打包项目...
    call mvnw.cmd clean package -DskipTests
    if errorlevel 1 goto :fail
)

echo [2/2] 正在启动应用，浏览器访问 http://localhost:8080
REM 显式指定端口，避免被环境变量 SERVER__PORT 覆盖
java -jar target\shop-1.0.0.jar --server.port=8080 --server.address=0.0.0.0
goto :eof

:fail
echo 打包失败，请检查 Java 环境和 pom.xml 配置。
pause
