# Cloud Drive 网盘系统项目文档

## 项目简介

Cloud Drive 是一个功能完善的企业级网盘系统,具备文件存储、分享、备份、在线预览以及AI智能客服等核心功能。系统采用前后端分离架构,后端基于 Spring Boot,前端基于 Vue 3,提供类似百度网盘、阿里云盘的用户体验。

### 核心功能
- 📁 文件管理 - 上传、下载、重命名、移动、删除、搜索
- 🔗 文件分享 - 公开/私密链接、密码保护、有效期设置
- 💾 文件备份 - 自动定时备份、手动备份、任务管理
- 👁️ 在线预览 - 图片、视频、音频、文档预览
- 🤖 AI智能客服 - 基于Spring AI + DeepSeek的智能问答
- 🔔 消息通知 - 实时消息推送、未读提醒
- 👥 用户系统 - 注册、登录、JWT认证、权限管理

---

## 技术栈

### 后端技术栈

| 技术 | 版本 | 说明 |
|------|------|------|
| Java | 21 | 开发语言 |
| Spring Boot | 3.2.1 | 核心框架 |
| Spring Security | 6.2.1 | 安全认证 |
| Spring Data JPA | - | 数据持久化 |
| Spring AI | 1.0.0-M1 | AI集成 |
| MySQL | 8.0 | 关系型数据库 |
| Redis | - | 缓存与会话管理 |
| JWT | 0.12.3 | Token认证 |
| WebSocket | - | 实时通信 |
| SSE | - | 服务端推送 |
| H2 Database | - | 内存数据库(测试用) |
| Apache POI | 5.2.5 | Office文档处理 |
| PDFBox | 3.0.1 | PDF文档处理 |
| Commons IO | 2.15.1 | 文件操作工具 |
| Lombok | - | 简化代码 |
| Maven | - | 项目构建 |

### 前端技术栈

| 技术 | 版本 | 说明 |
|------|------|------|
| Vue.js | 3.4.15 | 前端框架 |
| TypeScript | 5.3.3 | 类型系统 |
| Vite | 5.0.11 | 构建工具 |
| Element Plus | 2.5.3 | UI组件库 |
| TailwindCSS | 3.4.1 | CSS框架 |
| Pinia | 2.1.7 | 状态管理 |
| Vue Router | 4.2.5 | 路由管理 |
| Axios | 1.6.5 | HTTP客户端 |
| Marked.js | 5.1.2 | Markdown渲染 |
| Lucide Icons | 0.575.0 | 图标库 |

---

## 项目架构

### 系统架构图

```
┌─────────────────────────────────────────────────────────┐
│                      浏览器客户端                          │
│  ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐        │
│  │文件管理  │ │ 文件分享 │ │  AI客服 │ │ 消息通知 │        │
│  └────┬────┘ └────┬────┘ └────┬────┘ └────┬────┘        │
└───────┼───────────┼───────────┼───────────┼──────────────┘
        │           │           │           │
┌───────┼───────────┼───────────┼───────────┼──────────────┐
│       │    Vue 3  │           │  Axios/   │  WebSocket  │
│       └─────┬─────┘           │  HTTP     │  / SSE      │
└─────────────┼─────────────────┴───────────┴──────────────┘
              │
┌─────────────┼─────────────────────────────────────────────┐
│             │       Spring Boot Backend                   │
│             ├─────────────────────────────────────────────┤
│             │  ┌──────────┐  ┌──────────┐  ┌──────────┐  │
│             │  │Controller│  │ Service  │  │Repository│  │
│             │  │  Layer   │──│  Layer   │──│  Layer   │  │
│             │  └─────┬────┘  └─────┬────┘  └─────┬────┘  │
│             │        │             │             │         │
│             │  ┌─────┴─────┐ ┌─────┴─────┐ ┌─────┴─────┐   │
│             │  │Security   │ │  Spring   │ │  Spring   │   │
│             │  │ & JWT     │ │    AI     │ │  Data JPA │   │
│             │  └───────────┘ └───────────┘ └───────────┘   │
└─────────────┼─────────────────────────────────────────────┘
              │
┌─────────────┼─────────────────────────────────────────────┐
│             ▼                                             │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐  │
│  │  MySQL   │  │  Redis   │  │DeepSeek  │  │ 文件存储  │  │
│  │  数据库  │  │  缓存    │  │  AI API  │  │  本地盘   │  │
│  └──────────┘  └──────────┘  └──────────┘  └──────────┘  │
└───────────────────────────────────────────────────────────┘
```

### 目录结构

```
codebuddy-test/
├── backend/                           # Spring Boot 后端
│   ├── src/main/java/com/clouddrive/
│   │   ├── CloudDriveApplication.java        # 应用启动类
│   │   │
│   │   ├── config/                           # 配置类
│   │   │   ├── SecurityConfig.java           # Spring Security安全配置
│   │   │   ├── RedisConfig.java              # Redis配置
│   │   │   ├── WebSocketConfig.java          # WebSocket配置
│   │   │   └── AIConfig.java                 # AI配置
│   │   │
│   │   ├── controller/                       # 控制器层
│   │   │   ├── AuthController.java           # 用户认证接口
│   │   │   ├── FileController.java           # 文件管理接口
│   │   │   ├── ShareController.java          # 文件分享接口
│   │   │   ├── BackupController.java         # 备份管理接口
│   │   │   ├── PreviewController.java        # 在线预览接口
│   │   │   ├── ChatController.java           # AI聊天接口
│   │   │   ├── NotificationController.java   # 消息通知接口
│   │   │   └── ChatWebSocketHandler.java     # WebSocket处理器
│   │   │
│   │   ├── service/                          # 业务逻辑层
│   │   │   ├── UserService.java              # 用户服务
│   │   │   ├── FileService.java              # 文件服务
│   │   │   ├── ShareService.java             # 分享服务
│   │   │   ├── BackupService.java            # 备份服务
│   │   │   ├── PreviewService.java           # 预览服务
│   │   │   ├── ChatService.java              # AI聊天服务
│   │   │   └── NotificationService.java      # 通知服务
│   │   │
│   │   ├── repository/                       # 数据访问层
│   │   │   ├── UserRepository.java            # 用户数据访问
│   │   │   ├── FileRepository.java           # 文件数据访问
│   │   │   ├── ShareLinkRepository.java      # 分享链接数据访问
│   │   │   ├── BackupTaskRepository.java     # 备份任务数据访问
│   │   │   ├── ChatMessageRepository.java    # 聊天消息数据访问
│   │   │   └── NotificationRepository.java   # 通知数据访问
│   │   │
│   │   ├── entity/                           # 实体类
│   │   │   ├── User.java                     # 用户实体
│   │   │   ├── File.java                     # 文件实体
│   │   │   ├── ShareLink.java                # 分享链接实体
│   │   │   ├── BackupTask.java               # 备份任务实体
│   │   │   ├── ChatMessage.java              # 聊天消息实体
│   │   │   └── Notification.java             # 通知实体
│   │   │
│   │   ├── dto/                              # 数据传输对象
│   │   │   ├── AuthResponse.java
│   │   │   ├── LoginRequest.java
│   │   │   ├── RegisterRequest.java
│   │   │   ├── FileDTO.java
│   │   │   ├── ShareLinkDTO.java
│   │   │   ├── ChatMessageDTO.java
│   │   │   └── NotificationDTO.java
│   │   │
│   │   ├── security/                         # 安全认证
│   │   │   ├── JwtTokenProvider.java         # JWT Token生成与验证
│   │   │   ├── JwtAuthenticationFilter.java  # JWT认证过滤器
│   │   │   └── CustomUserDetailsService.java # 用户详情服务
│   │   │
│   │   ├── exception/                        # 异常处理
│   │   │   └── GlobalExceptionHandler.java  # 全局异常处理器
│   │   │
│   │   └── scheduler/                        # 定时任务
│   │       └── CleanupScheduler.java        # 清理任务调度器
│   │
│   ├── src/main/resources/
│   │   └── application.yml                  # 应用配置文件
│   ├── pom.xml                              # Maven依赖配置
│   └── START_GUIDE.md                       # 后端启动指南
│
├── front/                                 # Vue 3 前端
│   ├── src/
│   │   ├── main.ts                         # 应用入口
│   │   ├── App.vue                         # 根组件
│   │   │
│   │   ├── api/
│   │   │   └── index.ts                    # API接口封装
│   │   │
│   │   ├── router/
│   │   │   └── index.ts                    # 路由配置
│   │   │
│   │   ├── store/
│   │   │   └── auth.ts                     # 认证状态管理
│   │   │
│   │   ├── views/                          # 页面组件
│   │   │   ├── Login.vue                   # 登录页面
│   │   │   ├── Register.vue                # 注册页面
│   │   │   ├── MainLayout.vue              # 主布局(含导航栏)
│   │   │   ├── Files.vue                   # 文件管理页面
│   │   │   ├── Share.vue                   # 文件分享页面
│   │   │   ├── Backup.vue                  # 文件备份页面
│   │   │   ├── Chat.vue                    # AI客服页面
│   │   │   ├── Messages.vue                # 消息通知页面
│   │   │   └── SharedFile.vue              # 分享文件访问页面
│   │   │
│   │   └── components/                     # 公共组件
│   │
│   ├── package.json                        # NPM依赖配置
│   ├── vite.config.ts                      # Vite构建配置
│   └── tsconfig.json                       # TypeScript配置
│
├── storage/                               # 文件存储目录
│   ├── files/                              # 用户文件存储
│   └── thumbnails/                         # 缩略图存储
│
├── package.json                            # 根项目配置
├── README.md                              # 项目说明文档
└── PROJECT_DOC.md                          # 项目文档(本文件)
```

---

## 功能模块详解

### 1. 用户认证与授权

#### 功能特性
- 用户注册(用户名、邮箱、密码)
- 用户登录(JWT Token认证)
- Token自动刷新
- 用户信息管理
- Spring Security权限控制

#### 技术实现
- 使用 Spring Security + JWT 进行认证授权
- 密码使用 BCrypt 加密存储
- Token 有效期 24 小时
- 支持跨域请求(CORS)

#### API接口
```
POST   /api/auth/register     # 用户注册
POST   /api/auth/login        # 用户登录
GET    /api/auth/user         # 获取当前用户信息
```

---

### 2. 文件管理

#### 功能特性
- 文件上传(支持大文件,最大1GB)
- 文件下载
- 文件/文件夹创建
- 文件/文件夹重命名
- 文件/文件夹移动
- 文件/文件夹删除(软删除)
- 文件搜索(按名称、类型)
- 文件夹树形结构导航
- 存储空间统计
- 重复文件自动编号(如 文件名(1).txt)

#### 技术实现
- 支持本地文件系统存储
- 使用 JPA 进行数据库操作
- 文件分片上传(断点续传)
- 软删除机制(isDeleted字段)
- 递归文件夹查询

#### API接口
```
GET    /api/files                # 获取文件列表
POST   /api/files/upload         # 上传文件
PUT    /api/files/{id}           # 更新文件信息
DELETE /api/files/{id}           # 删除文件
POST   /api/files/folder         # 创建文件夹
```

---

### 3. 文件分享

#### 功能特性
- 创建公开分享链接(无需密码)
- 创建私密分享链接(密码保护)
- 设置分享链接有效期
- 访问次数统计
- 分享链接管理(删除、更新)
- 分享文件下载
- 分享历史记录

#### 技术实现
- 使用 UUID 生成唯一分享Token
- 密码使用 BCrypt 加密存储
- 支持设置过期时间
- 访问统计功能

#### API接口
```
POST   /api/share                # 创建分享链接
GET    /api/share                # 获取我的分享列表
GET    /api/share/{token}        # 访问分享文件
DELETE /api/share/{id}           # 删除分享
PUT    /api/share/{id}           # 更新分享信息
```

---

### 4. 文件备份

#### 功能特性
- 创建备份任务
- 手动触发备份
- 定时自动备份
- 备份任务管理
- 备份历史记录
- 备份状态监控
- 文件恢复功能

#### 技术实现
- 使用 Spring Scheduler 实现定时任务
- 支持多种备份策略(全量、增量)
- 备份文件存储在独立目录
- 备份状态实时更新

#### API接口
```
POST   /api/backup               # 创建备份任务
GET    /api/backup               # 获取备份任务列表
POST   /api/backup/{id}/trigger  # 手动触发备份
DELETE /api/backup/{id}           # 删除备份任务
```

---

### 5. 在线预览

#### 功能特性
- 图片预览(JPG, PNG, GIF等)
- 视频播放(MP4, AVI等)
- 音频播放(MP3, WAV等)
- 文档预览
  - PDF文档
  - Word文档(.docx)
  - Excel表格(.xlsx)
- 生成缩略图

#### 技术实现
- 使用 Apache PDFBox 处理PDF
- 使用 Apache POI 处理Office文档
- 支持流式传输(大文件)
- 响应式预览界面

#### API接口
```
GET    /api/preview/{id}         # 获取预览链接
GET    /api/preview/thumbnail/{id}  # 获取缩略图
```

---

### 6. AI智能客服

#### 功能特性
- 基于 DeepSeek AI 的智能问答
- SSE 流式响应(实时输出)
- WebSocket 实时聊天
- 多轮对话(上下文保持)
- 会话历史记录
- 会话管理
- Markdown 格式回复

#### 技术实现
- 使用 Spring AI 集成 DeepSeek API
- 支持 SSE (Server-Sent Events) 流式输出
- WebSocket 双向通信
- 会话ID管理上下文
- 异步消息处理
- 前端使用 Marked.js 渲染 Markdown

#### API接口
```
POST   /api/chat/send            # 发送消息(普通)
POST   /api/chat/send/stream     # 发送消息(SSE流式)
POST   /api/chat/send/flux       # 发送消息(Flux流式)
GET    /api/chat/history         # 获取聊天历史
DELETE /api/chat/history         # 清除聊天记录
WS     /api/ws/chat              # WebSocket聊天
```

---

### 7. 消息通知

#### 功能特性
- 系统消息推送
- 未读消息提醒(红点角标)
- 消息类型分类
- 消息标记已读/未读
- 一键全部已读
- 消息删除
- 未读数量统计

#### 技术实现
- 消息持久化存储
- 实时未读数量更新
- 支持消息跳转链接
- 按用户ID查询消息

#### API接口
```
GET    /api/notifications              # 获取通知列表
GET    /api/notifications/unread      # 获取未读通知
GET    /api/notifications/unread-count # 获取未读数量
POST   /api/notifications/read/{id}   # 标记为已读
POST   /api/notifications/read-all    # 全部标记为已读
DELETE /api/notifications/{id}         # 删除通知
```

---

## 数据库设计

### 核心表结构

#### 用户表 (users)
```sql
id BIGINT          -- 用户ID(主键)
username VARCHAR   -- 用户名(唯一)
email VARCHAR      -- 邮箱(唯一)
password VARCHAR   -- 密码(BCrypt加密)
created_at DATETIME -- 创建时间
updated_at DATETIME -- 更新时间
```

#### 文件表 (files)
```sql
id BIGINT              -- 文件ID(主键)
user_id BIGINT          -- 所属用户ID
parent_id BIGINT       -- 父文件夹ID
name VARCHAR           -- 文件/文件夹名称
type VARCHAR           -- 文件类型(file/folder)
size BIGINT            -- 文件大小(字节)
path VARCHAR           -- 文件存储路径
content_type VARCHAR   -- MIME类型
is_deleted BOOLEAN     -- 是否已删除(软删除)
created_at DATETIME    -- 创建时间
updated_at DATETIME    -- 更新时间
```

#### 分享链接表 (share_links)
```sql
id BIGINT              -- 分享ID(主键)
file_id BIGINT         -- 文件ID
user_id BIGINT         -- 分享者用户ID
token VARCHAR          -- 分享Token(唯一)
password VARCHAR       -- 访问密码(BCrypt加密)
is_public BOOLEAN      -- 是否公开分享
expire_at DATETIME     -- 过期时间
access_count INT       -- 访问次数
created_at DATETIME    -- 创建时间
```

#### 备份任务表 (backup_tasks)
```sql
id BIGINT              -- 任务ID(主键)
user_id BIGINT         -- 用户ID
name VARCHAR           -- 备份名称
description TEXT       -- 备份描述
source_path VARCHAR    -- 源路径
target_path VARCHAR    -- 目标路径
status VARCHAR         -- 任务状态(pending/running/completed/failed)
schedule VARCHAR       -- 定时策略
last_run DATETIME      -- 上次执行时间
created_at DATETIME    -- 创建时间
```

#### 聊天消息表 (chat_messages)
```sql
id BIGINT              -- 消息ID(主键)
user_id BIGINT         -- 用户ID
session_id VARCHAR     -- 会话ID
role VARCHAR           -- 角色(user/assistant)
content TEXT           -- 消息内容
timestamp DATETIME     -- 时间戳
```

#### 通知表 (notifications)
```sql
id BIGINT              -- 通知ID(主键)
user_id BIGINT         -- 用户ID
type VARCHAR           -- 通知类型
title VARCHAR          -- 通知标题
content TEXT           -- 通知内容
is_read BOOLEAN       -- 是否已读
link VARCHAR           -- 跳转链接
created_at DATETIME    -- 创建时间
```

---

## 配置说明

### 后端配置 (application.yml)

```yaml
# 应用配置
spring:
  application:
    name: cloud-drive

  # 数据库配置
  datasource:
    url: jdbc:mysql://localhost:3306/cloud_drive
    username: root
    password: 123456
    driver-class-name: com.mysql.cj.jdbc.Driver

  # JPA配置
  jpa:
    hibernate:
      ddl-auto: update              # 自动更新表结构
    show-sql: false
    properties:
      hibernate:
        format_sql: true
        dialect: org.hibernate.dialect.MySQLDialect

  # 文件上传配置
  servlet:
    multipart:
      enabled: true
      max-file-size: 1GB           # 最大文件大小
      max-request-size: 1GB        # 最大请求大小

  # Redis配置
  data:
    redis:
      host: localhost
      port: 6379
      password:                    # Redis密码(可选)

  # AI配置(DeepSeek)
  ai:
    openai:
      api-key: sk-xxx              # DeepSeek API Key
      base-url: https://api.deepseek.com
      chat:
        options:
          model: deepseek-chat
          temperature: 0.7
          max-tokens: 1000

# 服务器配置
server:
  port: 8080
  servlet:
    context-path: /api

# 文件存储配置
file:
  storage:
    path: ./storage/files          # 文件存储路径
  thumbnail:
    path: ./storage/thumbnails     # 缩略图存储路径

# JWT配置
jwt:
  secret: cloud-drive-secret-key   # JWT密钥(至少256位)
  expiration: 86400000            # Token过期时间(毫秒)

# 日志配置
logging:
  level:
    com.clouddrive: debug
    org.springframework.security: info
```

### 前端配置 (vite.config.ts)

```typescript
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,                    // 开发服务器端口
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
```

---

## 快速开始

### 前置条件

- JDK 21+
- Maven 3.9+
- Node.js 18+
- MySQL 8.0+
- Redis
- DeepSeek API Key (可选,AI功能需要)

### 后端启动

1. **配置数据库**

创建数据库:
```sql
CREATE DATABASE cloud_drive CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

2. **修改配置文件**

编辑 `backend/src/main/resources/application.yml`:
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/cloud_drive
    username: root
    password: your_password
```

3. **启动 Redis**
```bash
redis-server
```

4. **编译运行**
```bash
cd backend
mvn clean compile
mvn spring-boot:run
```

后端将启动在 `http://localhost:8080/api`

### 前端启动

1. **安装依赖**
```bash
cd front
npm install
```

2. **启动开发服务器**
```bash
npm run dev
```

前端将启动在 `http://localhost:5173`

---

## 核心特性与亮点

### 1. 完善的文件管理系统
- 支持树形文件夹结构
- 大文件上传支持(1GB)
- 文件去重与自动编号
- 软删除机制

### 2. 灵活的分享机制
- 公开/私密分享双模式
- 密码保护与过期时间
- 访问统计与历史记录

### 3. 强大的备份功能
- 手动备份与自动定时备份
- 备份任务管理
- 文件恢复能力

### 4. 丰富的在线预览
- 多媒体文件预览
- Office文档支持
- PDF文档处理

### 5. 智能AI客服
- 基于 DeepSeek AI
- SSE 流式响应
- 多轮对话支持
- Markdown格式回复

### 6. 实时消息通知
- 系统消息推送
- 未读数量提醒
- 消息分类管理

### 7. 安全可靠
- JWT Token认证
- Spring Security权限控制
- BCrypt密码加密
- 跨域请求支持

---

## 已修复的问题记录

### 1. 文件上传重复处理
**问题**: 重复上传相同文件会失败
**解决**: 
- 移除文件hash校验
- 实现自动编号功能(文件名(1).txt)
- 前端添加重命名提示

### 2. AI聊天换行显示
**问题**: 后端返回的换行符在前端不显示
**解决**:
- 后端使用Markdown格式返回消息
- 前端配置marked.js启用换行渲染(breaks: true, gfm: true)

### 3. SSE流式响应AccessDenied错误
**问题**: /chat/send/stream接口在异步线程中抛出AccessDenied
**解决**:
- SecurityConfig中添加 `/chat/**` 路径到permitAll
- 在Controller层进行JWT token解析验证
- 绕过Spring Security过滤器链避免异步上下文丢失

### 4. 消息通知功能完善
**问题**: 点击消息按钮无响应
**解决**:
- 创建完整的消息通知系统(Notification实体、Service、Controller)
- 前端实现Messages.vue页面
- MainLayout添加未读数量红点角标

---

## 部署指南

### 后端部署

1. **打包应用**
```bash
cd backend
mvn clean package -DskipTests
```

2. **运行JAR包**
```bash
java -jar target/cloud-drive-1.0.0.jar
```

3. **生产环境配置**
- 修改 `application.yml` 中的数据库密码
- 配置生产环境的JWT密钥
- 设置文件存储路径
- 配置Redis连接信息

### 前端部署

1. **构建生产版本**
```bash
cd front
npm run build
```

2. **部署dist目录**
将生成的 `dist/` 目录部署到Nginx或其他Web服务器

3. **Nginx配置示例**
```nginx
server {
    listen 80;
    server_name your-domain.com;

    location / {
        root /path/to/dist;
        try_files $uri $uri/ /index.html;
    }

    location /api {
        proxy_pass http://localhost:8080/api;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

---

## 测试

### 后端测试
```bash
cd backend
mvn test
```

### 前端测试
```bash
cd front
npm run test
```

---

## 故障排除

### 常见问题

#### 1. 数据库连接失败
**原因**: MySQL服务未启动或配置错误
**解决**:
- 检查MySQL服务状态
- 确认数据库已创建
- 验证用户名和密码

#### 2. Redis连接失败
**原因**: Redis服务未启动
**解决**:
```bash
redis-server
```

#### 3. AI功能无法使用
**原因**: 未配置API Key或API Key无效
**解决**:
- 在 `application.yml` 中配置有效的DeepSeek API Key
- 检查API额度是否充足

#### 4. 文件上传失败
**原因**: 文件大小超过限制或磁盘空间不足
**解决**:
- 检查 `max-file-size` 配置
- 查看服务器磁盘空间
- 检查文件存储路径权限

#### 5. 编译失败
**原因**: JDK版本不匹配或依赖冲突
**解决**:
- 确保使用 JDK 21
- 清理Maven缓存: `mvn clean`
- 重新编译: `mvn clean install`

---

## 开发规范

### 后端开发规范
- 遵循 RESTful API 设计规范
- 使用 Lombok 简化代码
- 统一异常处理
- 接口返回统一的响应格式
- 关键业务逻辑添加日志

### 前端开发规范
- 使用 TypeScript 进行类型检查
- 组件化开发
- 使用 Pinia 管理状态
- 统一API请求封装
- 响应式设计适配

---

## 未来规划

### 计划功能
- [ ] 文件版本控制
- [ ] 多用户协作(共享文件夹)
- [ ] 文件加密存储
- [ ] 移动端App
- [ ] 对象存储集成(OSS/S3)
- [ ] 通知消息推送(邮件、短信)
- [ ] 文件搜索增强(全文检索)
- [ ] 批量操作优化
- [ ] 数据统计与报表
- [ ] Docker容器化部署

### 性能优化
- [ ] 文件分片上传
- [ ] CDN加速
- [ ] Redis缓存优化
- [ ] 数据库查询优化
- [ ] 前端懒加载

---

## 许可证

MIT License

---

## 联系方式

如有问题或建议,请提交 Issue。

---

## 项目贡献

欢迎提交 Pull Request 来帮助改进项目!

---

*文档最后更新: 2026-02-22*
