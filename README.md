# 文件共享管理系统

基于 Vue3 + Spring Boot + MySQL + MinIO 的企业级文件共享管理系统，支持 Docker 一键部署。

## 功能模块

### 1. 文件管理
- **我的文件**: 个人文件/文件夹管理
- **部门文件**: 部门级文件共享
- **公司文件**: 全公司文件共享
- **最近访问**: 快速访问最近打开的文件
- **收藏夹**: 收藏重要文件
- **回收站**: 已删除文件恢复

### 2. 权限管理
- **文件权限**: 预览/下载/编辑/删除/分享/再授权
- **授权对象**: 指定用户、部门、全员
- **权限继承**: 文件夹权限自动继承

### 3. 分享功能
- **分享链接**: 生成外链分享文件
- **密码保护**: 可设置访问密码
- **有效期**: 可设置链接过期时间
- **访问限制**: 可限制最大访问次数

### 4. 系统管理
- **用户管理**: 用户账号管理
- **角色管理**: 角色权限配置
- **部门管理**: 组织架构管理
- **菜单管理**: 系统菜单配置

## 技术栈

- **前端**: Vue 3 + Element Plus + Vite + Pinia
- **后端**: Spring Boot 2.7 + MyBatis Plus + JWT
- **数据库**: MySQL 8.0
- **部署**: Docker + Docker Compose

## 快速开始

### Docker 部署（推荐）

```bash
# 克隆项目后，在项目根目录执行
docker-compose up -d

# 查看运行状态
docker-compose ps

# 查看日志
docker-compose logs -f
```

### 访问地址

- 前端(Nginx): http://localhost:7500
- 前端(开发): http://localhost:7501
- 后端API: http://localhost:7502
- MySQL: localhost:7503

### 默认账号

- 管理员: admin / admin123
- 普通用户: user / user123

## 目录结构

```
├── backend/                # 后端项目
│   ├── src/
│   ├── pom.xml
│   └── Dockerfile
├── frontend/               # 前端项目
│   ├── src/
│   ├── package.json
│   └── Dockerfile
├── sql/                    # 数据库脚本
│   └── init.sql
├── docker-compose.yml      # Docker编排文件
├── start.bat              # Windows启动脚本
└── start.sh               # Linux启动脚本
```

## 开发环境

### 后端开发
```bash
cd backend
mvn spring-boot:run
```

### 前端开发
```bash
cd frontend
npm install
npm run dev
```
