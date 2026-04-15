@echo off
chcp 65001
echo ========================================
echo    文件共享管理系统 - Docker部署
echo ========================================
echo.

echo [1/3] 检查Docker环境...
docker --version >nul 2>&1
if %errorlevel% neq 0 (
    echo 错误: 未检测到Docker，请先安装Docker Desktop
    pause
    exit /b 1
)

echo [2/3] 构建并启动容器...
docker-compose up -d --build

echo [3/3] 等待服务启动...
timeout /t 30 /nobreak >nul

echo.
echo ========================================
echo    部署完成！
echo ========================================
echo 前端访问地址: http://localhost:7500
echo 后端API地址: http://localhost:7502
echo MySQL地址: localhost:7503
echo.
echo 默认账号: admin / admin123
echo ========================================
pause
