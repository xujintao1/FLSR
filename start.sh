#!/bin/bash

echo "========================================"
echo "   文件共享管理系统 - Docker部署"
echo "========================================"
echo ""

echo "[1/3] 检查Docker环境..."
if ! command -v docker &> /dev/null; then
    echo "错误: 未检测到Docker，请先安装Docker"
    exit 1
fi

echo "[2/3] 构建并启动容器..."
docker-compose up -d --build

echo "[3/3] 等待服务启动..."
sleep 30

echo ""
echo "========================================"
echo "   部署完成！"
echo "========================================"
echo "前端访问地址: http://localhost:7500"
echo "后端API地址: http://localhost:7502"
echo "MySQL地址: localhost:7503"
echo ""
echo "默认账号: admin / admin123"
echo "========================================"
