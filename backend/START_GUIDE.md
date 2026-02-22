# Cloud Drive 后端启动指南

## 前置条件

1. **JDK 17 或更高版本**
   ```bash
   java -version
   ```

2. **Maven 3.9+**
   ```bash
   mvn -version
   ```

3. **MySQL 8.0+**
   - 确保MySQL服务正在运行
   - 创建数据库: `cloud_drive`
   ```sql
   CREATE DATABASE cloud_drive CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

4. **Redis**
   - 确保Redis服务正在运行
   ```bash
   redis-server
   ```

## 配置文件

编辑 `src/main/resources/application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/cloud_drive?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
    username: root
    password: your_password  # 修改为你的MySQL密码

  data:
    redis:
      host: localhost
      port: 6379
      password: your_redis_password  # 如果Redis有密码
```

## 可选：OpenAI API配置

如果要使用AI客服功能，设置环境变量：

```bash
# Windows PowerShell
$env:OPENAI_API_KEY="your-openai-api-key"

# Windows CMD
set OPENAI_API_KEY=your-openai-api-key

# Linux/Mac
export OPENAI_API_KEY=your-openai-api-key
```

## 编译项目

```bash
cd c:/hlt/java_project/codebuddy-test/backend
mvn clean compile
```

## 运行项目

### 方式1: 使用Maven运行

```bash
mvn spring-boot:run
```

### 方式2: 使用java命令

```bash
mvn clean package -DskipTests
java -jar target/cloud-drive-1.0.0.jar
```

## 访问地址

- API Base URL: `http://localhost:8080/api`
- API文档（如果集成Swagger）: `http://localhost:8080/api/swagger-ui.html`

## 主要API端点

### 认证
- `POST /api/auth/register` - 用户注册
- `POST /api/auth/login` - 用户登录

### 文件管理
- `GET /api/files` - 获取文件列表
- `POST /api/files/upload` - 上传文件
- `DELETE /api/files/{id}` - 删除文件
- `PUT /api/files/{id}` - 更新文件

### 文件分享
- `POST /api/share` - 创建分享链接
- `GET /api/share/{token}` - 访问分享文件

### 备份
- `POST /api/backup` - 创建备份任务
- `GET /api/backup` - 获取备份任务列表

### 在线预览
- `GET /api/preview/{id}` - 预览文件

### AI客服
- `WebSocket: ws://localhost:8080/api/ws/chat` - 实时聊天

## 常见问题

### 1. 数据库连接失败

检查MySQL服务是否运行:
```bash
# Windows
net start mysql80

# Linux/Mac
sudo systemctl start mysql
```

### 2. Redis连接失败

检查Redis服务是否运行:
```bash
# Windows
redis-server

# Linux/Mac
sudo systemctl start redis
```

### 3. 端口被占用

修改 `application.yml` 中的端口号:
```yaml
server:
  port: 8081  # 修改为其他端口
```

### 4. 编译错误

确保JDK版本正确:
```bash
java -version  # 应该是 17 或更高版本
```

## 开发模式

启用SQL日志查看数据库操作:
```yaml
spring:
  jpa:
    show-sql: true
```

## 生产部署

1. 修改JWT secret为强密码
2. 修改数据库连接配置
3. 配置文件存储路径
4. 设置合适的日志级别
5. 配置HTTPS
