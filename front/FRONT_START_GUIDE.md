# Cloud Drive 前端启动指南

## ✅ 环境检查

- **Node.js**: v18.20.8 ✅
- **npm**: 10.8.2 ✅
- **项目文件**: 已创建 ✅
- **package.json**: 已修复 ✅

## 🔧 已修复的问题

1. ✅ **package.json格式错误** - 移除了第一行多余的大括号 `{`
2. ✅ **创建启动脚本** - `start.bat` 用于一键启动

## 📦 安装依赖

### 方式1: 使用PowerShell

```powershell
cd C:\hlt\java_project\codebuddy-test\front
npm install
```

### 方式2: 使用CMD

```cmd
cd C:\hlt\java_project\codebuddy-test\front
npm install
```

### 方式3: 双击启动脚本

双击 `start.bat` 文件

**说明**:
- 首次运行需要下载所有依赖包
- 可能需要3-5分钟（取决于网络速度）
- 依赖会安装到 `node_modules` 目录

## 🚀 启动开发服务器

依赖安装完成后，运行：

### 方式1: npm命令

```powershell
cd C:\hlt\java_project\codebuddy-test\front
npm run dev
```

### 方式2: 使用启动脚本

```powershell
cd C:\hlt\java_project\codebuddy-test\front
start.bat
```

### 方式3: 双击运行

双击 `start.bat` 文件

## 📊 启动信息

启动成功后，您会看到：

```
  VITE v5.0.11  ready in XXX ms

  ➜  Local:   http://localhost:5173/
  ➜  Network: use --host to expose
  ➜  press h + enter to show help
```

### 访问地址

- **前端应用**: http://localhost:5173
- **API地址**: http://localhost:8080/api (需要后端运行)

## 📁 项目结构

```
front/
├── src/
│   ├── main.ts                  # 入口文件
│   ├── App.vue                  # 根组件
│   ├── api/
│   │   └── index.ts            # API接口封装
│   ├── router/
│   │   └── index.ts            # 路由配置
│   ├── store/
│   │   └── auth.ts             # 认证状态管理
│   └── views/
│       ├── Login.vue            # 登录页面
│       ├── Register.vue         # 注册页面
│       ├── MainLayout.vue       # 主布局
│       ├── Files.vue           # 文件管理
│       ├── Share.vue           # 文件分享
│       ├── Backup.vue          # 文件备份
│       ├── Chat.vue            # AI客服
│       └── SharedFile.vue      # 分享访问
├── index.html
├── package.json               ✅ 已修复
├── vite.config.ts             # Vite配置
├── tsconfig.json              # TypeScript配置
├── tailwind.config.js         # TailwindCSS配置
└── start.bat                  ✅ 启动脚本
```

## 🎨 技术栈

- **Vue 3.4.15** - 渐进式JavaScript框架
- **TypeScript 5.3.3** - 类型安全
- **Vite 5.0.11** - 快速构建工具
- **Vue Router 4.2.5** - 路由管理
- **Pinia 2.1.7** - 状态管理
- **Element Plus 2.5.3** - UI组件库
- **TailwindCSS 3.4.1** - 实用优先的CSS框架
- **Axios 1.6.5** - HTTP客户端

## ⚙️ 配置说明

### API配置

编辑 `src/api/index.ts`，修改后端API地址：

```typescript
const api = axios.create({
  baseURL: 'http://localhost:8080/api',  // 修改为实际后端地址
  timeout: 10000,
});
```

### 开发端口

编辑 `vite.config.ts`，修改前端端口：

```typescript
export default defineConfig({
  server: {
    port: 5173,  // 修改为其他端口
  }
})
```

## 🧪 开发功能

### 热更新 (HMR)

代码修改后会自动刷新页面，无需手动重启。

### 类型检查

```powershell
npm run build
```

### 预览生产构建

```powershell
npm run build
npm run preview
```

## ⚠️ 常见问题

### 问题1: npm install 失败

**错误**: `npm ERR!` 或 `ENOSPC`

**解决方案**:
```powershell
# 清理npm缓存
npm cache clean --force

# 重新安装
npm install

# 或使用yarn
npm install -g yarn
yarn install
```

### 问题2: 端口5173被占用

**错误**: `Port 5173 is already in use`

**解决方案**:
```powershell
# 方式A: 使用其他端口
npm run dev -- --port 5174

# 方式B: 终止占用进程
netstat -ano | findstr :5173
taskkill /PID <PID> /F
```

### 问题3: 后端连接失败

**错误**: API请求返回404或500错误

**解决方案**:
- 确保后端正在运行: `http://localhost:8080/api`
- 检查`src/api/index.ts`中的baseURL配置
- 检查浏览器控制台的网络请求

### 问题4: TypeScript类型错误

**错误**: 类型定义不匹配

**解决方案**:
```powershell
# 检查类型
npx tsc --noEmit

# 修复类型错误后
npm run dev
```

## 📦 构建生产版本

```powershell
# 构建
npm run build

# 构建产物在 dist/ 目录
# 部署 dist/ 目录到Web服务器
```

## 🔗 与后端集成

### 后端运行

确保后端正在运行：

```powershell
cd C:\hlt\java_project\codebuddy-test\backend
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

### 前端配置

前端会自动连接到 `http://localhost:8080/api`

### 完整启动流程

1. **启动后端**:
   ```powershell
   cd C:\hlt\java_project\codebuddy-test\backend
   mvn spring-boot:run -Dspring-boot.run.profiles=h2
   ```

2. **启动前端**（新终端）:
   ```powershell
   cd C:\hlt\java_project\codebuddy-test\front
   npm install  # 首次运行
   npm run dev
   ```

3. **访问应用**:
   - 前端: http://localhost:5173
   - 后端: http://localhost:8080/api

## 🎯 快速启动命令

```powershell
# 一键启动前端（首次）
cd C:\hlt\java_project\codebuddy-test\front; npm install; npm run dev

# 后续启动
cd C:\hlt\java_project\codebuddy-test\front; npm run dev
```

## 📝 开发建议

1. **使用浏览器开发者工具** - 查看控制台和网络请求
2. **启用Vue DevTools** - 更好地调试Vue应用
3. **使用TypeScript** - 获得类型安全
4. **遵循Vue 3 Composition API** - 更好的代码组织
5. **使用Element Plus组件** - 快速构建UI

## 📞 支持

如有问题，请检查：
1. npm日志: `npm ERR!` 信息
2. 浏览器控制台: F12
3. Vite日志: 终端输出
4. 网络请求: Network标签页

---

**就绪状态**: ✅ 可以启动
**推荐启动方式**: 双击 `start.bat` 或 `npm run dev`
**预期启动时间**: 1-2秒（已安装依赖）/ 3-5分钟（首次安装）
