# 后端API规范

<cite>
**本文引用的文件**
- [Result.java](file://research-system-api/src/main/java/com/research/common/Result.java)
- [AuthController.java](file://research-system-api/src/main/java/com/research/controller/AuthController.java)
- [TeamController.java](file://research-system-api/src/main/java/com/research/controller/TeamController.java)
- [LoginRequest.java](file://research-system-api/src/main/java/com/research/dto/LoginRequest.java)
- [TeamDTO.java](file://research-system-api/src/main/java/com/research/dto/TeamDTO.java)
- [User.java](file://research-system-api/src/main/java/com/research/entity/User.java)
- [Team.java](file://research-system-api/src/main/java/com/research/entity/Team.java)
- [JwtUtil.java](file://research-system-api/src/main/java/com/research/security/JwtUtil.java)
- [SecurityConfig.java](file://research-system-api/src/main/java/com/research/config/SecurityConfig.java)
- [UserService.java](file://research-system-api/src/main/java/com/research/service/UserService.java)
- [TeamService.java](file://research-system-api/src/main/java/com/research/service/TeamService.java)
- [LoginVO.java](file://research-system-api/src/main/java/com/research/vo/LoginVO.java)
- [UserVO.java](file://research-system-api/src/main/java/com/research/vo/UserVO.java)
- [TeamVO.java](file://research-system-api/src/main/java/com/research/vo/TeamVO.java)
- [application.yml](file://research-system-api/src/main/resources/application.yml)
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
本文件系统化梳理后端API的设计原则与实现标准，覆盖控制器层组织、HTTP方法与URL路径设计、统一响应格式、认证与授权流程、团队管理接口的CRUD规范、参数校验、异常处理与状态码使用等。目标是帮助前后端协作时保持一致的契约与行为预期。

## 项目结构
后端采用Spring Boot标准分层：controller（控制器）、service（服务）、mapper（持久层）、entity（实体）、dto（请求/响应数据传输对象）、vo（视图对象）、security（安全）、config（配置）、common（通用工具）。

```mermaid
graph TB
subgraph "控制层"
AC["AuthController"]
TC["TeamController"]
end
subgraph "服务层"
US["UserService"]
TS["TeamService"]
end
subgraph "实体与数据模型"
UE["User"]
TE["Team"]
end
subgraph "数据传输与视图"
LR["LoginRequest"]
TD["TeamDTO"]
LV["LoginVO"]
UV["UserVO"]
TV["TeamVO"]
end
subgraph "安全与配置"
SEC["SecurityConfig"]
JWT["JwtUtil"]
end
subgraph "通用"
RES["Result"]
end
AC --> US
TC --> TS
AC --> JWT
AC --> RES
TC --> RES
AC --> LR
AC --> LV
AC --> UV
TC --> TD
TC --> TV
US --> UE
TS --> TE
SEC --> JWT
```

图表来源
- [AuthController.java:1-69](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L1-L69)
- [TeamController.java:1-69](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L1-L69)
- [UserService.java:1-10](file://research-system-api/src/main/java/com/research/service/UserService.java#L1-L10)
- [TeamService.java:1-8](file://research-system-api/src/main/java/com/research/service/TeamService.java#L1-L8)
- [User.java:1-45](file://research-system-api/src/main/java/com/research/entity/User.java#L1-L45)
- [Team.java:1-37](file://research-system-api/src/main/java/com/research/entity/Team.java#L1-L37)
- [LoginRequest.java:1-15](file://research-system-api/src/main/java/com/research/dto/LoginRequest.java#L1-L15)
- [TeamDTO.java:1-18](file://research-system-api/src/main/java/com/research/dto/TeamDTO.java#L1-L18)
- [LoginVO.java:1-11](file://research-system-api/src/main/java/com/research/vo/LoginVO.java#L1-L11)
- [UserVO.java:1-18](file://research-system-api/src/main/java/com/research/vo/UserVO.java#L1-L18)
- [TeamVO.java:1-19](file://research-system-api/src/main/java/com/research/vo/TeamVO.java#L1-L19)
- [SecurityConfig.java:1-76](file://research-system-api/src/main/java/com/research/config/SecurityConfig.java#L1-L76)
- [JwtUtil.java:1-47](file://research-system-api/src/main/java/com/research/security/JwtUtil.java#L1-L47)
- [Result.java:1-38](file://research-system-api/src/main/java/com/research/common/Result.java#L1-L38)

章节来源
- [AuthController.java:1-69](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L1-L69)
- [TeamController.java:1-69](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L1-L69)
- [SecurityConfig.java:1-76](file://research-system-api/src/main/java/com/research/config/SecurityConfig.java#L1-L76)

## 核心组件
- 统一响应封装：Result<T> 提供成功与失败的统一封装，便于前端统一处理。
- 控制器层：AuthController 负责认证相关接口；TeamController 负责团队资源的CRUD。
- 安全配置：基于Spring Security与JWT，支持跨域、无状态会话、角色授权。
- 数据模型：User/Team 实体定义字段与逻辑删除；DTO/VO 分离请求/响应与展示数据。
- 参数校验：通过Jakarta Validation注解在DTO/请求对象上声明约束。
- 授权注解：@PreAuthorize 基于角色控制访问。

章节来源
- [Result.java:1-38](file://research-system-api/src/main/java/com/research/common/Result.java#L1-L38)
- [AuthController.java:1-69](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L1-L69)
- [TeamController.java:1-69](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L1-L69)
- [SecurityConfig.java:1-76](file://research-system-api/src/main/java/com/research/config/SecurityConfig.java#L1-L76)

## 架构总览
下图展示从客户端到后端的关键交互链路，包括认证、授权与业务处理。

```mermaid
sequenceDiagram
participant C as "客户端"
participant F as "Jwt过滤器"
participant S as "Spring Security"
participant A as "AuthController"
participant U as "UserService"
participant J as "JwtUtil"
participant R as "Result"
C->>A : "POST /auth/login"
A->>S : "提交用户名/密码进行认证"
S-->>A : "认证成功"
A->>J : "生成JWT"
J-->>A : "返回token"
A->>U : "按用户名查询用户"
U-->>A : "返回用户信息"
A->>R : "封装成功响应"
R-->>C : "{code,message,data}"
C->>F : "携带Authorization访问受保护接口"
F->>J : "解析并校验token"
J-->>F : "校验通过"
F->>S : "设置认证上下文"
S-->>C : "放行到控制器"
```

图表来源
- [AuthController.java:32-52](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L32-L52)
- [JwtUtil.java:21-45](file://research-system-api/src/main/java/com/research/security/JwtUtil.java#L21-L45)
- [SecurityConfig.java:35-48](file://research-system-api/src/main/java/com/research/config/SecurityConfig.java#L35-L48)
- [Result.java:12-29](file://research-system-api/src/main/java/com/research/common/Result.java#L12-L29)

## 详细组件分析

### 统一响应格式（Result）
- 设计理念
  - 成功响应：默认code=0，message="success"，data可选。
  - 失败响应：默认code=500，message可自定义，或指定自定义code。
  - 泛型支持：任意类型的数据包装，便于前后端契约稳定。
- 使用建议
  - 成功场景优先使用Result.success(data)或Result.success()。
  - 异常场景使用Result.error(message)或Result.error(code,message)。
  - 避免直接抛出异常给前端，应在服务层捕获并转换为Result。

```mermaid
classDiagram
class Result~T~ {
+Integer code
+String message
+T data
+success(data) Result~T~
+success() Result~T~
+error(message) Result~T~
+error(code,message) Result~T~
}
```

图表来源
- [Result.java:6-37](file://research-system-api/src/main/java/com/research/common/Result.java#L6-L37)

章节来源
- [Result.java:1-38](file://research-system-api/src/main/java/com/research/common/Result.java#L1-L38)

### 认证接口（AuthController）
- 接口清单
  - POST /auth/login 登录
  - GET /auth/info 获取当前用户信息
  - POST /auth/logout 退出登录
- 设计要点
  - 登录：使用AuthenticationManager进行用户名/密码认证，成功后生成JWT并返回token与用户信息。
  - 用户信息：从Security上下文提取当前用户名，查询用户并返回UserVO。
  - 退出：清空Security上下文，返回成功。
- 参数与返回
  - 登录请求：LoginRequest（用户名、密码非空校验）。
  - 登录返回：LoginVO（token、userInfo）。
  - 用户信息返回：UserVO。
- 安全与权限
  - 登录与Swagger接口开放；其余接口需认证。
  - 无状态会话，基于JWT鉴权。

```mermaid
sequenceDiagram
participant C as "客户端"
participant AC as "AuthController"
participant AM as "AuthenticationManager"
participant US as "UserService"
participant JWT as "JwtUtil"
participant RES as "Result"
C->>AC : "POST /auth/login {username,password}"
AC->>AM : "authenticate()"
AM-->>AC : "认证成功"
AC->>JWT : "generateToken(username)"
JWT-->>AC : "token"
AC->>US : "getByUsername(username)"
US-->>AC : "User"
AC->>RES : "Result.success(LoginVO)"
RES-->>C : "{code,message,data}"
```

图表来源
- [AuthController.java:32-52](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L32-L52)
- [LoginRequest.java:9-13](file://research-system-api/src/main/java/com/research/dto/LoginRequest.java#L9-L13)
- [LoginVO.java:8-9](file://research-system-api/src/main/java/com/research/vo/LoginVO.java#L8-L9)
- [UserVO.java:8-17](file://research-system-api/src/main/java/com/research/vo/UserVO.java#L8-L17)

章节来源
- [AuthController.java:1-69](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L1-L69)
- [LoginRequest.java:1-15](file://research-system-api/src/main/java/com/research/dto/LoginRequest.java#L1-L15)
- [LoginVO.java:1-11](file://research-system-api/src/main/java/com/research/vo/LoginVO.java#L1-L11)
- [UserVO.java:1-18](file://research-system-api/src/main/java/com/research/vo/UserVO.java#L1-L18)
- [SecurityConfig.java:35-48](file://research-system-api/src/main/java/com/research/config/SecurityConfig.java#L35-L48)

### 团队管理接口（TeamController）
- 接口清单
  - GET /team/list 列表（仅显示status=1）
  - POST /team 创建（需要admin或leader）
  - PUT /team 更新（需要admin或leader）
  - DELETE /team/{id} 删除（仅admin）
- 设计要点
  - 列表：查询status=1的团队，映射为TeamVO列表。
  - 创建：接收TeamDTO，设置默认status=1、memberCount=1，保存后返回成功。
  - 更新：接收TeamDTO，更新记录。
  - 删除：根据id删除。
- 参数与返回
  - 请求体：TeamDTO（name非空校验）。
  - 返回：Result<Void>。
- 授权策略
  - 创建/更新：admin或leader。
  - 删除：admin。

```mermaid
flowchart TD
Start(["请求进入"]) --> Method{"HTTP方法"}
Method --> |GET /team/list| List["查询status=1的团队<br/>映射为TeamVO列表"]
Method --> |POST /team| Create["校验TeamDTO<br/>设置默认值<br/>保存记录"]
Method --> |PUT /team| Update["校验TeamDTO<br/>更新记录"]
Method --> |DELETE /team/{id}| Delete["根据id删除"]
List --> Wrap["Result.success(list)"]
Create --> Wrap
Update --> Wrap
Delete --> Wrap
Wrap --> End(["返回统一响应"])
```

图表来源
- [TeamController.java:26-67](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L26-L67)
- [TeamDTO.java:11](file://research-system-api/src/main/java/com/research/dto/TeamDTO.java#L11)
- [TeamVO.java:10-18](file://research-system-api/src/main/java/com/research/vo/TeamVO.java#L10-L18)

章节来源
- [TeamController.java:1-69](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L1-L69)
- [TeamDTO.java:1-18](file://research-system-api/src/main/java/com/research/dto/TeamDTO.java#L1-L18)
- [TeamVO.java:1-19](file://research-system-api/src/main/java/com/research/vo/TeamVO.java#L1-L19)

### 数据模型与映射
- 实体模型
  - User：包含基础字段与逻辑删除、自动填充时间戳。
  - Team：包含团队基本信息、负责人、成员数、状态与时间戳。
- 视图模型
  - UserVO：用于对外展示的用户信息。
  - TeamVO：用于对外展示的团队信息（含负责人名等）。
- 映射策略
  - 控制器层使用BeanUtils复制实体与VO之间的字段，确保接口稳定。

```mermaid
erDiagram
USER {
bigint id PK
string username
string password
string realName
string avatar
string email
string phone
string studentId
string department
string role
int status
datetime create_time
datetime update_time
int deleted
}
TEAM {
bigint id PK
string name
string research_direction
string description
bigint leader_id
int member_count
int status
datetime create_time
datetime update_time
int deleted
}
USER ||--o{ TEAM : "负责"
```

图表来源
- [User.java:12-43](file://research-system-api/src/main/java/com/research/entity/User.java#L12-L43)
- [Team.java:12-35](file://research-system-api/src/main/java/com/research/entity/Team.java#L12-L35)

章节来源
- [User.java:1-45](file://research-system-api/src/main/java/com/research/entity/User.java#L1-L45)
- [Team.java:1-37](file://research-system-api/src/main/java/com/research/entity/Team.java#L1-L37)
- [UserVO.java:1-18](file://research-system-api/src/main/java/com/research/vo/UserVO.java#L1-L18)
- [TeamVO.java:1-19](file://research-system-api/src/main/java/com/research/vo/TeamVO.java#L1-L19)

### 安全与配置
- 安全策略
  - 无状态会话：STATELESS。
  - 允许的公开路径：/auth/**、/swagger-ui/**、/v3/api-docs/**。
  - 管理路径：/admin/** 需要admin角色。
  - 其他请求均需认证。
- 密码编码：BCryptPasswordEncoder。
- CORS：允许本地开发源，支持常用方法与凭据。
- JWT配置：密钥与过期时间来自application.yml。

```mermaid
flowchart TD
Req["HTTP请求"] --> Path{"匹配规则"}
Path --> |/auth/** 或文档| Allow["放行"]
Path --> |/admin/**| Role{"是否admin?"}
Role --> |否| Deny["403"]
Role --> |是| Allow
Path --> |其他| Auth{"是否已认证?"}
Auth --> |否| Unauth["401"]
Auth --> |是| Allow
```

图表来源
- [SecurityConfig.java:36-48](file://research-system-api/src/main/java/com/research/config/SecurityConfig.java#L36-L48)
- [application.yml:43-45](file://research-system-api/src/main/resources/application.yml#L43-L45)

章节来源
- [SecurityConfig.java:1-76](file://research-system-api/src/main/java/com/research/config/SecurityConfig.java#L1-L76)
- [application.yml:1-50](file://research-system-api/src/main/resources/application.yml#L1-L50)

## 依赖分析
- 控制器依赖服务层，服务层依赖MyBatis-Plus的IService接口与实体。
- 控制器依赖Result进行统一响应封装。
- 安全配置依赖JwtAuthenticationFilter与JwtUtil。
- DTO/VO作为数据契约，避免直接暴露实体。

```mermaid
graph LR
AC["AuthController"] --> US["UserService"]
TC["TeamController"] --> TS["TeamService"]
AC --> RES["Result"]
TC --> RES
AC --> JWT["JwtUtil"]
AC --> LR["LoginRequest"]
AC --> LV["LoginVO"]
AC --> UV["UserVO"]
TC --> TD["TeamDTO"]
TC --> TV["TeamVO"]
SEC["SecurityConfig"] --> JWT
US --> UE["User"]
TS --> TE["Team"]
```

图表来源
- [AuthController.java:23-30](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L23-L30)
- [TeamController.java:23-24](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L23-L24)
- [UserService.java:6](file://research-system-api/src/main/java/com/research/service/UserService.java#L6)
- [TeamService.java:6](file://research-system-api/src/main/java/com/research/service/TeamService.java#L6)
- [Result.java:12-37](file://research-system-api/src/main/java/com/research/common/Result.java#L12-L37)
- [JwtUtil.java:21-45](file://research-system-api/src/main/java/com/research/security/JwtUtil.java#L21-L45)
- [LoginRequest.java:9-13](file://research-system-api/src/main/java/com/research/dto/LoginRequest.java#L9-L13)
- [TeamDTO.java:11](file://research-system-api/src/main/java/com/research/dto/TeamDTO.java#L11)
- [LoginVO.java:8-9](file://research-system-api/src/main/java/com/research/vo/LoginVO.java#L8-L9)
- [UserVO.java:8-17](file://research-system-api/src/main/java/com/research/vo/UserVO.java#L8-L17)
- [TeamVO.java:10-18](file://research-system-api/src/main/java/com/research/vo/TeamVO.java#L10-L18)
- [User.java:12-43](file://research-system-api/src/main/java/com/research/entity/User.java#L12-L43)
- [Team.java:12-35](file://research-system-api/src/main/java/com/research/entity/Team.java#L12-L35)

章节来源
- [AuthController.java:1-69](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L1-L69)
- [TeamController.java:1-69](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L1-L69)
- [UserService.java:1-10](file://research-system-api/src/main/java/com/research/service/UserService.java#L1-L10)
- [TeamService.java:1-8](file://research-system-api/src/main/java/com/research/service/TeamService.java#L1-L8)
- [Result.java:1-38](file://research-system-api/src/main/java/com/research/common/Result.java#L1-L38)
- [JwtUtil.java:1-47](file://research-system-api/src/main/java/com/research/security/JwtUtil.java#L1-L47)
- [LoginRequest.java:1-15](file://research-system-api/src/main/java/com/research/dto/LoginRequest.java#L1-L15)
- [TeamDTO.java:1-18](file://research-system-api/src/main/java/com/research/dto/TeamDTO.java#L1-L18)
- [LoginVO.java:1-11](file://research-system-api/src/main/java/com/research/vo/LoginVO.java#L1-L11)
- [UserVO.java:1-18](file://research-system-api/src/main/java/com/research/vo/UserVO.java#L1-L18)
- [TeamVO.java:1-19](file://research-system-api/src/main/java/com/research/vo/TeamVO.java#L1-L19)
- [User.java:1-45](file://research-system-api/src/main/java/com/research/entity/User.java#L1-L45)
- [Team.java:1-37](file://research-system-api/src/main/java/com/research/entity/Team.java#L1-L37)

## 性能考虑
- 无状态设计：JWT避免服务器端会话存储，降低扩展成本。
- 批量查询：列表接口可结合分页插件优化大数据集加载。
- 字段映射：使用BeanUtils进行轻量映射，注意避免大对象深度拷贝。
- 缓存策略：可结合Redis缓存热点用户信息与令牌校验结果（需在服务层实现）。
- 日志与监控：开启调试日志以便定位问题，生产环境建议调整级别。

## 故障排查指南
- 认证失败
  - 检查用户名/密码是否正确，确认UserDetailsService加载用户成功。
  - 校验密码编码器与数据库存储一致性。
- 令牌无效
  - 核对JWT密钥与过期时间配置，确认客户端携带正确的Authorization头。
- 权限不足
  - 确认用户角色与所需角色匹配（admin/leader），检查@PreAuthorize注解。
- 参数校验失败
  - 检查DTO上的校验注解与消息提示，确保前端传参符合约束。
- 统一响应未生效
  - 确保控制器返回Result封装，避免直接抛出异常导致状态码不一致。

章节来源
- [SecurityConfig.java:35-48](file://research-system-api/src/main/java/com/research/config/SecurityConfig.java#L35-L48)
- [JwtUtil.java:37-45](file://research-system-api/src/main/java/com/research/security/JwtUtil.java#L37-L45)
- [application.yml:43-45](file://research-system-api/src/main/resources/application.yml#L43-L45)

## 结论
本API规范以统一响应、清晰的控制器职责、严格的参数校验与安全配置为核心，实现了认证、授权与团队资源管理的完整闭环。遵循本文档可确保前后端协作的一致性与可维护性。

## 附录

### 接口调用示例（路径与说明）
- 登录
  - 方法：POST
  - 路径：/auth/login
  - 请求体：包含用户名与密码
  - 返回：包含token与用户信息的统一响应
  - 参考路径：[AuthController.java:32-52](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L32-L52)，[LoginRequest.java:9-13](file://research-system-api/src/main/java/com/research/dto/LoginRequest.java#L9-L13)，[LoginVO.java:8-9](file://research-system-api/src/main/java/com/research/vo/LoginVO.java#L8-L9)
- 获取用户信息
  - 方法：GET
  - 路径：/auth/info
  - 返回：当前用户信息
  - 参考路径：[AuthController.java:54-61](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L54-L61)，[UserVO.java:8-17](file://research-system-api/src/main/java/com/research/vo/UserVO.java#L8-L17)
- 退出登录
  - 方法：POST
  - 路径：/auth/logout
  - 返回：成功响应
  - 参考路径：[AuthController.java:63-67](file://research-system-api/src/main/java/com/research/controller/AuthController.java#L63-L67)
- 获取团队列表
  - 方法：GET
  - 路径：/team/list
  - 返回：团队列表（仅status=1）
  - 参考路径：[TeamController.java:26-39](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L26-L39)，[TeamVO.java:10-18](file://research-system-api/src/main/java/com/research/vo/TeamVO.java#L10-L18)
- 创建团队
  - 方法：POST
  - 路径：/team
  - 权限：admin或leader
  - 请求体：TeamDTO（name非空）
  - 返回：成功响应
  - 参考路径：[TeamController.java:41-51](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L41-L51)，[TeamDTO.java:11](file://research-system-api/src/main/java/com/research/dto/TeamDTO.java#L11)
- 更新团队
  - 方法：PUT
  - 路径：/team
  - 权限：admin或leader
  - 请求体：TeamDTO
  - 返回：成功响应
  - 参考路径：[TeamController.java:53-60](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L53-L60)
- 删除团队
  - 方法：DELETE
  - 路径：/team/{id}
  - 权限：admin
  - 返回：成功响应
  - 参考路径：[TeamController.java:62-67](file://research-system-api/src/main/java/com/research/controller/TeamController.java#L62-L67)

### 统一响应字段说明
- code：整数，0表示成功，其他为错误码
- message：字符串，描述信息
- data：泛型数据体，成功时返回具体数据，可为空

章节来源
- [Result.java:8-10](file://research-system-api/src/main/java/com/research/common/Result.java#L8-L10)