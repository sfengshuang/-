# API接口设计

<cite>
**本文引用的文件**
- [Result.java](file://research-system-api/src/main/java/com/research/common/Result.java)
- [AuthController.java](file://research-system-api/src/main/java/com/research/controller/AuthController.java)
- [TeamController.java](file://research-system-api/src/main/java/com/research/controller/TeamController.java)
- [LoginRequest.java](file://research-system-api/src/main/java/com/research/dto/LoginRequest.java)
- [TeamDTO.java](file://research-system-api/src/main/java/com/research/dto/TeamDTO.java)
- [JwtAuthenticationFilter.java](file://research-system-api/src/main/java/com/research/security/JwtAuthenticationFilter.java)
- [JwtUtil.java](file://research-system-api/src/main/java/com/research/security/JwtUtil.java)
- [UserService.java](file://research-system-api/src/main/java/com/research/service/UserService.java)
- [TeamService.java](file://research-system-api/src/main/java/com/research/service/TeamService.java)
- [LoginVO.java](file://research-system-api/src/main/java/com/research/vo/LoginVO.java)
- [TeamVO.java](file://research-system-api/src/main/java/com/research/vo/TeamVO.java)
- [application.yml](file://research-system-api/src/main/resources/application.yml)
- [request.ts](file://research-system-ui/src/utils/request.ts)
- [auth.ts](file://research-system-ui/src/api/auth.ts)
- [team.ts](file://research-system-ui/src/api/team.ts)
</cite>

## 目录
1. [简介](#简介)
2. [项目结构](#项目结构)
3. [核心组件](#核心组件)
4. [架构总览](#架构总览)
5. [详细组件分析](#详细组件分析)
6. [依赖分析](#依赖分析)
7. [性能考虑](#性能考虑)
8. [故障排查指南](#故障排查指南)
9. [结论](#结论)
10. [附录](#附录)

## 简介
本文件系统化梳理研究系统的API接口设计与实现策略，覆盖RESTful设计规范（URL命名、HTTP方法、状态码）、统一请求响应格式、错误处理与数据校验、认证与授权流程、前端Axios封装策略、接口版本管理与兼容性、性能优化建议，并提供可直接对照的接口清单与调用路径，帮助后端开发者与前端开发者协同对接。

## 项目结构
后端采用Spring Boot分层架构：控制器层负责HTTP路由与参数绑定；服务层承载业务逻辑；安全层集成Spring Security与JWT；持久层通过MyBatis-Plus访问数据库；统一返回体封装在公共模块中。前端基于Vite+Vue3+Element Plus，通过Axios封装统一请求与响应处理。

```mermaid
graph TB
subgraph "后端"
C1["AuthController"]
C2["TeamController"]
S1["UserService"]
S2["TeamService"]
F["JwtAuthenticationFilter"]
U["JwtUtil"]
R["Result<T>"]
end
subgraph "前端"
UA["auth.ts"]
UT["team.ts"]
AX["request.ts"]
end
UA --> AX
UT --> AX
AX --> F
F --> U
C1 --> S1
C2 --> S2
C1 --> R
C2 --> R
```

图示来源
- [AuthController.java:1-69](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L1-L69)
- [TeamController.java:1-69](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L1-L69)
- [JwtAuthenticationFilter.java:1-60](file://research-system-api/src/main/java/com/research/security/JwtAuthenticationFilter.java#L1-L60)
- [JwtUtil.java:1-47](file://research-system-api/src/main/java/com/research/security/JwtUtil.java#L1-L47)
- [Result.java:1-38](file://research-system-api/src/main/java/com/research/common/Result.java#L1-L38)
- [auth.ts:1-30](file://research-system-ui/src/api/auth.ts#L1-L30)
- [team.ts:1-29](file://research-system-ui/src/api/team.ts#L1-L29)
- [request.ts:1-73](file://research-system-ui/src/utils/request.ts#L1-L73)

章节来源
- [AuthController.java:1-69](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L1-L69)
- [TeamController.java:1-69](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L1-L69)
- [application.yml:1-50](file://research-system-api/src/main/resources/application.yml#L1-L50)

## 核心组件
- 统一返回体：后端通过通用Result<T>封装响应结构，包含状态码、消息与数据字段，便于前后端一致处理。
- 控制器层：分别提供认证与团队管理的REST接口，使用注解驱动的参数校验与权限控制。
- 安全层：基于Spring Security与JWT实现无状态认证，过滤器从请求头解析令牌并设置认证上下文。
- 前端封装：Axios实例统一配置基础URL、超时与请求头；拦截器自动注入令牌与错误提示；导出具体API模块供页面调用。

章节来源
- [Result.java:1-38](file://research-system-api/src/main/java/com/research/common/Result.java#L1-L38)
- [AuthController.java:1-69](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L1-L69)
- [TeamController.java:1-69](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L1-L69)
- [JwtAuthenticationFilter.java:1-60](file://research-system-api/src/main/java/com/research/security/JwtAuthenticationFilter.java#L1-L60)
- [JwtUtil.java:1-47](file://research-system-api/src/main/java/com/research/security/JwtUtil.java#L1-L47)
- [request.ts:1-73](file://research-system-ui/src/utils/request.ts#L1-L73)

## 架构总览
下图展示从浏览器到后端的典型调用链路：前端通过Axios发送请求，携带Authorization头；后端过滤器解析JWT并设置认证上下文；控制器执行业务逻辑并返回Result封装的数据。

```mermaid
sequenceDiagram
participant FE as "前端应用"
participant AX as "Axios实例(request.ts)"
participant FIL as "JWT过滤器(JwtAuthenticationFilter)"
participant CTL as "控制器(AuthController/TeamController)"
participant SVC as "服务层(UserService/TeamService)"
participant RES as "统一返回体(Result)"
FE->>AX : "发起HTTP请求"
AX->>FIL : "携带Authorization头"
FIL->>FIL : "解析JWT并设置认证上下文"
FIL->>CTL : "放行至控制器"
CTL->>SVC : "调用业务方法"
SVC-->>CTL : "返回业务结果"
CTL->>RES : "封装Result"
RES-->>AX : "返回统一响应结构"
AX-->>FE : "响应数据或错误提示"
```

图示来源
- [request.ts:1-73](file://research-system-ui/src/utils/request.ts#L1-L73)
- [JwtAuthenticationFilter.java:1-60](file://research-system-api/src/main/java/com/research/security/JwtAuthenticationFilter.java#L1-L60)
- [AuthController.java:1-69](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L1-L69)
- [TeamController.java:1-69](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L1-L69)
- [Result.java:1-38](file://research-system-api/src/main/java/com/research/common/Result.java#L1-L38)

## 详细组件分析

### 统一返回体与错误处理
- 返回结构：包含状态码、消息与数据三段式结构，成功默认状态码为0，错误默认500。
- 错误处理：前端拦截器根据状态码与自定义code进行统一提示；后端控制器直接返回Result，避免裸异常暴露细节。

```mermaid
classDiagram
class Result_T_ {
+Integer code
+String message
+T data
+success(data) Result_T_
+success() Result_T_
+error(message) Result_T_
+error(code, message) Result_T_
}
```

图示来源
- [Result.java:1-38](file://research-system-api/src/main/java/com/research/common/Result.java#L1-L38)

章节来源
- [Result.java:1-38](file://research-system-api/src/main/java/com/research/common/Result.java#L1-L38)
- [request.ts:28-70](file://research-system-ui/src/utils/request.ts#L28-L70)

### 认证接口设计
- 登录接口
  - 方法与路径：POST /auth/login
  - 输入：LoginRequest（用户名、密码）
  - 输出：LoginVO（token、userInfo）
  - 校验：@Valid + 字段非空约束
  - 流程：认证管理器验证凭据，生成JWT，查询用户信息，封装返回
- 用户信息接口
  - 方法与路径：GET /auth/info
  - 权限：需已认证
  - 输出：UserVO（用户基本信息）
- 退出接口
  - 方法与路径：POST /auth/logout
  - 行为：清空认证上下文

```mermaid
sequenceDiagram
participant FE as "前端"
participant AX as "Axios(request.ts)"
participant CTL as "AuthController"
participant AM as "AuthenticationManager"
participant JWT as "JwtUtil"
participant US as "UserService"
participant RES as "Result"
FE->>AX : "POST /auth/login"
AX->>CTL : "传递LoginRequest"
CTL->>AM : "authenticate()"
AM-->>CTL : "认证成功"
CTL->>JWT : "generateToken()"
JWT-->>CTL : "返回token"
CTL->>US : "getByUsername()"
US-->>CTL : "返回User"
CTL->>RES : "封装LoginVO"
RES-->>AX : "统一响应"
AX-->>FE : "返回token与用户信息"
```

图示来源
- [AuthController.java:32-52](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L32-L52)
- [LoginRequest.java:1-15](file://research-system-api/src/main/java/com/research/dto/LoginRequest.java#L1-L15)
- [JwtUtil.java:21-30](file://research-system-api/src/main/java/com/research/security/JwtUtil.java#L21-L30)
- [UserService.java:1-10](file://research-system-api/src/main/java/com/research/service/UserService.java#L1-L10)
- [LoginVO.java:1-11](file://research-system-api/src/main/java/com/research/vo/LoginVO.java#L1-L11)
- [Result.java:12-29](file://research-system-api/src/main/java/com/research/common/Result.java#L12-L29)

章节来源
- [AuthController.java:32-67](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L32-L67)
- [LoginRequest.java:1-15](file://research-system-api/src/main/java/com/research/dto/LoginRequest.java#L1-L15)
- [LoginVO.java:1-11](file://research-system-api/src/main/java/com/research/vo/LoginVO.java#L1-L11)
- [auth.ts:19-29](file://research-system-ui/src/api/auth.ts#L19-L29)

### 团队管理接口设计
- 获取团队列表
  - 方法与路径：GET /team/list
  - 过滤：仅返回启用状态的团队
  - 输出：TeamVO列表
- 新增团队
  - 方法与路径：POST /team
  - 权限：admin或leader
  - 输入：TeamDTO（名称、研究方向、描述等）
  - 行为：设置默认状态与成员数，保存团队
- 更新团队
  - 方法与路径：PUT /team
  - 权限：admin或leader
  - 输入：TeamDTO
- 删除团队
  - 方法与路径：DELETE /team/{id}
  - 权限：admin
  - 参数：团队ID

```mermaid
flowchart TD
Start(["开始"]) --> GetList["GET /team/list"]
GetList --> BuildVO["映射为TeamVO列表"]
BuildVO --> ReturnList["返回统一响应"]
Start --> Create["POST /team"]
Create --> CheckRole1{"是否admin/leader?"}
CheckRole1 --> |否| Deny1["返回403"]
CheckRole1 --> |是| Save["保存团队(默认状态与成员数)"]
Save --> ReturnOk1["返回统一响应"]
Start --> Update["PUT /team"]
Update --> CheckRole2{"是否admin/leader?"}
CheckRole2 --> |否| Deny2["返回403"]
CheckRole2 --> |是| Modify["更新团队"]
Modify --> ReturnOk2["返回统一响应"]
Start --> Delete["DELETE /team/{id}"]
Delete --> CheckRole3{"是否admin?"}
CheckRole3 --> |否| Deny3["返回403"]
CheckRole3 --> |是| Remove["删除团队"]
Remove --> ReturnOk3["返回统一响应"]
```

图示来源
- [TeamController.java:26-67](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L26-L67)
- [TeamDTO.java:1-18](file://research-system-api/src/main/java/com/research/dto/TeamDTO.java#L1-L18)
- [TeamVO.java:1-19](file://research-system-api/src/main/java/com/research/vo/TeamVO.java#L1-L19)

章节来源
- [TeamController.java:26-67](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L26-L67)
- [TeamDTO.java:1-18](file://research-system-api/src/main/java/com/research/dto/TeamDTO.java#L1-L18)
- [team.ts:14-28](file://research-system-ui/src/api/team.ts#L14-L28)

### 数据模型与校验
- 登录请求模型：用户名与密码必填，用于登录接口。
- 团队数据模型：包含名称、研究方向、描述等字段，用于新增/更新团队。
- VO模型：面向前端的序列化对象，如登录返回的LoginVO与团队列表的TeamVO。

章节来源
- [LoginRequest.java:1-15](file://research-system-api/src/main/java/com/research/dto/LoginRequest.java#L1-L15)
- [TeamDTO.java:1-18](file://research-system-api/src/main/java/com/research/dto/TeamDTO.java#L1-L18)
- [LoginVO.java:1-11](file://research-system-api/src/main/java/com/research/vo/LoginVO.java#L1-L11)
- [TeamVO.java:1-19](file://research-system-api/src/main/java/com/research/vo/TeamVO.java#L1-L19)

### 前端API封装策略
- Axios实例：基础URL指向“/api”，统一JSON内容类型与超时时间。
- 请求拦截器：从用户状态中读取token，自动注入Authorization头。
- 响应拦截器：解析后端统一返回体，当code不为0且非200时统一提示错误；针对401、403、404、500等状态做专项处理。
- 接口模块：auth.ts与team.ts分别导出认证与团队管理的函数，供页面按需调用。

```mermaid
sequenceDiagram
participant Page as "页面组件"
participant API as "auth.ts/team.ts"
participant AX as "request.ts(Axios)"
participant BE as "后端接口"
Page->>API : "调用登录/团队接口"
API->>AX : "封装请求参数"
AX->>AX : "请求拦截器注入Authorization"
AX->>BE : "发送HTTP请求"
BE-->>AX : "返回统一响应体"
AX->>AX : "响应拦截器解析code并提示"
AX-->>Page : "返回data或抛出错误"
```

图示来源
- [request.ts:5-73](file://research-system-ui/src/utils/request.ts#L5-L73)
- [auth.ts:1-30](file://research-system-ui/src/api/auth.ts#L1-L30)
- [team.ts:1-29](file://research-system-ui/src/api/team.ts#L1-L29)

章节来源
- [request.ts:1-73](file://research-system-ui/src/utils/request.ts#L1-L73)
- [auth.ts:1-30](file://research-system-ui/src/api/auth.ts#L1-L30)
- [team.ts:1-29](file://research-system-ui/src/api/team.ts#L1-L29)

## 依赖分析
- 控制器依赖服务层与统一返回体；服务层依赖MyBatis-Plus的通用接口能力。
- 安全过滤器依赖JWT工具与用户详情服务；控制器依赖认证管理器与服务层。
- 前端Axios实例被各API模块复用，拦截器集中处理认证与错误。

```mermaid
graph LR
AC["AuthController"] --> USvc["UserService"]
TC["TeamController"] --> TSvc["TeamService"]
AC --> Res["Result"]
TC --> Res
AC --> Sec["JwtAuthenticationFilter"]
TC --> Sec
Sec --> JU["JwtUtil"]
API_A["auth.ts"] --> AX["request.ts"]
API_T["team.ts"] --> AX
```

图示来源
- [AuthController.java:1-69](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L1-L69)
- [TeamController.java:1-69](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L1-L69)
- [UserService.java:1-10](file://research-system-api/src/main/java/com/research/service/UserService.java#L1-L10)
- [TeamService.java:1-8](file://research-system-api/src/main/java/com/research/service/TeamService.java#L1-L8)
- [JwtAuthenticationFilter.java:1-60](file://research-system-api/src/main/java/com/research/security/JwtAuthenticationFilter.java#L1-L60)
- [JwtUtil.java:1-47](file://research-system-api/src/main/java/com/research/security/JwtUtil.java#L1-L47)
- [auth.ts:1-30](file://research-system-ui/src/api/auth.ts#L1-L30)
- [team.ts:1-29](file://research-system-ui/src/api/team.ts#L1-L29)
- [request.ts:1-73](file://research-system-ui/src/utils/request.ts#L1-L73)

章节来源
- [UserService.java:1-10](file://research-system-api/src/main/java/com/research/service/UserService.java#L1-L10)
- [TeamService.java:1-8](file://research-system-api/src/main/java/com/research/service/TeamService.java#L1-L8)

## 性能考虑
- 超时与并发：前端Axios设置合理超时；后端Redis连接池参数可按QPS调整。
- 序列化与分页：后端使用VO映射减少冗余字段；团队列表接口可结合分页插件进一步优化大数据量场景。
- 缓存策略：可对只读列表（如团队列表）增加缓存，降低数据库压力。
- 日志与监控：开启调试日志定位问题，生产环境建议收敛日志级别。

## 故障排查指南
- 401未认证
  - 现象：前端弹出“登录已过期，请重新登录”并跳转登录页。
  - 处理：检查Authorization头是否正确携带；确认JWT未过期；核对后端密钥与过期时间配置。
- 403禁止访问
  - 现象：提示“没有权限访问”。
  - 处理：确认用户角色满足接口权限要求（admin/leader）。
- 404资源不存在
  - 现象：提示“请求的资源不存在”。
  - 处理：检查URL路径与参数是否正确。
- 500服务器内部错误
  - 现象：提示“服务器内部错误”。
  - 处理：查看后端日志定位异常；确认服务层与数据库连接正常。
- 参数校验失败
  - 现象：返回体包含错误消息。
  - 处理：检查请求体字段是否符合DTO约束（如用户名、密码、团队名称必填）。

章节来源
- [request.ts:44-69](file://research-system-ui/src/utils/request.ts#L44-L69)
- [TeamController.java:42-63](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L42-L63)
- [application.yml:43-45](file://research-system-api/src/main/resources/application.yml#L43-L45)

## 结论
本项目遵循RESTful设计原则，采用统一返回体与拦截器策略，实现了清晰的认证与授权流程、简洁的团队管理接口以及可扩展的前端封装。通过参数校验、权限注解与错误拦截，提升了接口的健壮性与易用性。后续可在分页、缓存与版本管理方面进一步增强。

## 附录

### 接口清单与调用路径
- 认证
  - POST /auth/login → [AuthController.login:32-52](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L32-L52)；前端调用：[auth.ts:login:19-21](file://research-system-ui/src/api/auth.ts#L19-L21)
  - GET /auth/info → [AuthController.getUserInfo:54-61](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L54-L61)；前端调用：[auth.ts:getUserInfo:23-25](file://research-system-ui/src/api/auth.ts#L23-L25)
  - POST /auth/logout → [AuthController.logout:63-67](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L63-L67)；前端调用：[auth.ts:logout:27-29](file://research-system-ui/src/api/auth.ts#L27-L29)
- 团队管理
  - GET /team/list → [TeamController.list:26-39](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L26-L39)；前端调用：[team.ts:getTeamList:14-16](file://research-system-ui/src/api/team.ts#L14-L16)
  - POST /team → [TeamController.create:41-51](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L41-L51)；前端调用：[team.ts:createTeam:18-20](file://research-system-ui/src/api/team.ts#L18-L20)
  - PUT /team → [TeamController.update:53-60](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L53-L60)；前端调用：[team.ts:updateTeam:22-24](file://research-system-ui/src/api/team.ts#L22-L24)
  - DELETE /team/{id} → [TeamController.delete:62-67](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L62-L67)；前端调用：[team.ts:deleteTeam:26-28](file://research-system-ui/src/api/team.ts#L26-L28)

### 配置参考
- JWT配置项：密钥与过期时间
  - 参考：[application.yml:43-45](file://research-system-api/src/main/resources/application.yml#L43-L45)
- 基础URL与超时
  - 参考：[request.ts:6-12](file://research-system-ui/src/utils/request.ts#L6-L12)