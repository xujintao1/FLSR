#!/bin/bash
# 部署脚本 - 在253服务器上执行

# 加载镜像
docker load -i file-share-backend.tar
docker load -i file-share-frontend.tar

# 启动服务
docker-compose -f docker-compose-prod.yml up -d

echo "部署完成！"
echo "前端访问: http://localhost:7800"
echo "后端API: http://localhost:7801"
