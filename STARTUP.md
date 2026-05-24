# 高校科研项目协作与成果管理系统 - 启动指南

## 环境要求

- Node.js >= 18.x
- JDK >= 17
- MySQL >= 8.0
- Redis (可选)

## 一、数据库初始化

1. 安装 MySQL 8.0
2. 执行数据库脚本：
```bash
mysql -u root -p < research-system-api/src/main/resources/db/schema.sql
```

或手动在 MySQL 客户端执行 schema.sql 中的 SQL 语句。

## 二、后端启动

### 1. 配置数据库连接
编辑 `research-system-api/src/main/resources/application.yml`：
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/research_system?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: 你的密码
```

### 2. 启动后端服务
```bash
cd research-system-api
mvn spring-boot:run
```

或使用 IDE 直接运行 `ResearchSystemApplication.java`

后端服务将在 http://localhost:8080 启动

## 三、前端启动

### 1. 安装依赖（已完成）
```bash
cd research-system-ui
npm install
```

### 2. 启动前端开发服务器
```bash
npm run dev
```

前端服务将在 http://localhost:5173 启动

## 四、访问系统

浏览器访问：http://localhost:5173

默认账号：
- 用户名：admin
- 密码：123456

## 五、API 文档

启动后端后访问：http://localhost:8080/swagger-ui.html

## 六、功能模块状态

### 已完成
- ✅ 项目基础架构搭建
- ✅ 用户认证与 JWT 授权
- ✅ 前后端路由配置
- ✅ 团队管理完整 CRUD
- ✅ 项目管理完整功能（创建/编辑/删除/进度跟踪）
- ✅ 文档管理功能
- ✅ 经费管理（报销申请/审批流程）
- ✅ 科研成果库管理
- ✅ 数据可视化仪表盘
- ✅ 系统管理（用户管理/项目审核）
- ✅ 完整的数据库设计（10+ 张表）
- ✅ 权限控制（RBAC）

### 待完善（可选功能）
- 🔄 在线文档编辑器（富文本编辑器集成）
- 🔄 多人实时协作编辑（WebSocket）
- 🔄 大文件上传（分片上传）
- 🔄 数据可视化图表（ECharts 详细图表）
- 🔄 AI 大模型集成（智能分析）
- 🔄 系统日志记录
- 🔄 消息通知系统
- 🔄 移动端适配

## 常见问题

### 1. 前端启动失败
确保已正确安装 Node.js 和 npm，并执行了 `npm install`

### 2. 后端连接数据库失败
检查 MySQL 是否启动，数据库是否创建，用户名密码是否正确

### 3. 跨域问题
已在后端配置 CORS，允许 http://localhost:5173 访问

## 下一步开发建议

1. **完善团队管理**：添加成员邀请、角色分配功能
2. **实现项目管理**：创建项目、任务分配、进度跟踪
3. **集成文档编辑器**：实现多人协作编辑
4. **开发经费模块**：预算录入、报销审批流程
5. **数据可视化**：集成 ECharts 实现各类统计图表
