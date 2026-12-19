# LabFlow · 实验设备借用管理系统

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.15-6DB33F?logo=springboot&logoColor=white)
![Vue](https://img.shields.io/badge/Vue-3.5-42B883?logo=vuedotjs&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-7.3-646CFF?logo=vite&logoColor=white)
![Database](https://img.shields.io/badge/Database-H2%20%7C%20MySQL-4479A1?logo=mysql&logoColor=white)
![License](https://img.shields.io/badge/License-Not%20Specified-lightgrey)

一个面向高校实验室的设备借用管理系统，实现设备查询、借用申请、审批、领取、归还和逾期统计的完整闭环。

后端基于 Spring Boot，前端基于 Vue 3 + Element Plus。系统按照《实验设备借用管理系统 · 接口文档》v1.0 实现，默认使用 H2 文件数据库，可切换至 MySQL。

> 详细架构、核心实现、实体定义与调试说明见 [技术文档](./技术文档.md)。

## 目录

- [功能特性](#功能特性)
- [技术栈](#技术栈)
- [系统架构](#系统架构)
- [核心实现方式](#核心实现方式)
- [接口一览](#接口一览)
- [项目结构](#项目结构)
- [快速开始](#快速开始)
- [配置项](#配置项)
- [测试与验证](#测试与验证)
- [未实现的功能](#未实现的功能)
- [已知限制](#已知限制)
- [许可证](#许可证)

## 功能特性

### 已实现功能

| 模块 | 功能 |
|---|---|
| 登录认证 | 用户名密码登录、BCrypt 密码校验、JWT 签发与校验、过期控制 |
| 权限控制 | `STUDENT`、`EQUIPMENT_ADMIN`、`ADMIN` 三种角色；`ADMIN` 拥有设备管理员权限 |
| 设备查询 | 按名称/型号关键字、状态、分类筛选；分页与排序 |
| 可用数量 | 未传时间时按当前时刻计算；传时间窗时按 `[startTime, endTime)` 内的占用计算 |
| 设备管理 | 新增设备、局部修改设备、调整总数、切换可借/维护/报废状态 |
| 设备规则 | 同名称+型号唯一；有有效申请时禁止减少总数或转报废；报废后不可恢复 |
| 借用申请 | 提交申请、我的申请列表、申请详情、管理员全部申请列表 |
| 借用审批 | 审批通过/驳回；驳回必须填写理由；审批人不能审批自己的申请 |
| 领用归还 | 管理员登记领取和归还，归还后立即释放对应时段名额 |
| 取消申请 | `PENDING`、`APPROVED` 状态可由本人或管理员取消 |
| 时间冲突 | 区间左闭右开；只统计 `PENDING`、`APPROVED`、`BORROWED` 占用名额 |
| 逾期计算 | 借用中超过结束时间、已归但晚于结束时间均标记逾期，并按天向上取整 |
| 幂等创建 | 新增设备、提交申请支持 `Idempotency-Key`，24 小时内同请求重放返回首次结果 |
| 参数校验 | 字段长度、范围、枚举、分页、时间格式、时间顺序和最大借用跨度校验 |
| 统一响应 | 所有接口返回 `code`、`message`、`data`、`traceId`；错误不暴露堆栈 |
| 前端页面 | 登录、工作台、设备查询/管理、我的借用、管理员审批 |
| 交互体验 | 加载状态、表单校验、操作确认、详情抽屉、错误提示、响应式布局 |
| 数据初始化 | 首次启动自动创建种子账号和设备数据 |
| 自动化测试 | 4 个契约集成测试 + 1 个应用上下文测试 |

### 页面与权限

| 页面 | 路径 | 可访问角色 |
|---|---|---|
| 登录 | `/login` | 所有人 |
| 工作台 | `/dashboard` | 已登录用户 |
| 设备管理 / 设备查询 | `/equipment` | 已登录用户；新增/编辑仅管理员 |
| 我的借用 | `/my-requests` | 已登录用户 |
| 借用审批 | `/requests` | `EQUIPMENT_ADMIN`、`ADMIN` |

## 技术栈

| 层次 | 技术 |
|---|---|
| 后端语言 | Java 21 |
| 后端框架 | Spring Boot 3.5.15、Spring Web、Spring Security、Spring Data JPA |
| 参数校验 | Jakarta Bean Validation |
| 认证 | Auth0 `java-jwt` 4.4.0 |
| 数据库 | H2 2.3（默认，文件模式）、MySQL Connector/J（可选） |
| 构建工具 | Maven 3.9+ |
| 前端框架 | Vue 3.5、Vue Router 4、Pinia 3 |
| UI 组件 | Element Plus 2、Element Plus Icons |
| HTTP 客户端 | Axios |
| 前端构建 | Vite 7 |
| 测试 | JUnit 5、Spring Boot Test、MockMvc |

## 系统架构

```mermaid
flowchart LR
    U[浏览器] --> V["Vue 3 + Element Plus"]
    V -->|"Axios /api"| P["Vite 开发代理 :5173"]
    P --> F["Spring Security + JWT Filter"]
    F --> C[Controller]
    C --> S[Service]
    S --> R["Spring Data JPA Repository"]
    R --> DB[(H2 / MySQL)]
```

- **前端**：页面只负责展示与交互；登录状态由 Pinia 维护，所有 HTTP 请求集中在 `frontend/src/api/index.js`。
- **开发代理**：浏览器访问 Vite 的 `/api`，Vite 转发到后端 `http://127.0.0.1:8080`。
- **后端**：Controller 处理 HTTP 边界；Service 承担业务规则与事务；Repository 负责数据访问；Entity 映射数据库表。
- **错误边界**：Service 抛出带错误码的 `BusinessException`，由全局异常处理器转换为统一响应。

## 核心实现方式

### 1. 认证与权限

- 登录由 `AuthController` 接收，`AuthService` 使用 BCrypt 校验密码。
- 用户名不存在与密码错误统一返回 `401 UNAUTHORIZED`，避免枚举账号。
- `JwtService` 使用 HMAC-SHA256 签发 Token，载荷包含 `userId`、`username`、`role`。
- `JwtAuthenticationFilter` 校验 `Authorization: Bearer <token>`，并写入 Spring Security 上下文。
- 接口权限由两层控制：
  - Controller 上的 `@PreAuthorize` 控制角色。
  - Service 内检查数据归属，区分 `FORBIDDEN`、`NOT_OWNER`、`SELF_APPROVAL_FORBIDDEN`。
- 密码哈希后再落库，不在任何响应中返回密码字段。

### 2. 设备与库存

- 设备状态：`AVAILABLE`（可借）、`MAINTENANCE`（维修中）、`RETIRED`（已报废）。
- `AVAILABLE` 与 `MAINTENANCE` 可互转；`RETIRED` 是终态。
- 某时间窗已被占用数量：

```text
occupied = SUM(quantity)
WHERE equipmentId = 目标设备
  AND state IN (PENDING, APPROVED, BORROWED)
  AND startTime < 目标 endTime
  AND endTime > 目标 startTime
```

- 可用数量 = `totalQuantity - occupied`。设备处于 `MAINTENANCE` 或 `RETIRED` 时可用数量返回 `0`。
- 未传时间窗查询设备列表时，按当前时刻计算。
- 归还和取消后状态不再属于有效申请，名额立即释放。
- 存在有效申请时：
  - 不允许减少 `totalQuantity`。
  - 不允许将设备转为 `RETIRED`。
- 设备表和借用申请表都使用 `@Version` 乐观锁字段；库存变更与借还操作额外使用悲观写锁。
- 借用申请通过 `EquipmentRepository.findByIdForUpdate` 锁定设备行，再统计并创建申请，避免同一设备并发超借。

### 3. 借用状态机

```mermaid
stateDiagram-v2
    [*] --> PENDING: 提交申请
    PENDING --> APPROVED: 审批通过
    PENDING --> REJECTED: 审批驳回
    PENDING --> CANCELLED: 取消
    APPROVED --> BORROWED: 领取
    APPROVED --> CANCELLED: 取消
    BORROWED --> RETURNED: 归还
    REJECTED --> [*]
    CANCELLED --> [*]
    RETURNED --> [*]
```

- 只有 `PENDING` 可以审批。
- 驳回理由必填，长度 1～200；审批通过时忽略理由。
- 只有 `APPROVED` 可以领取，只有 `BORROWED` 可以归还。
- 状态流转在事务内完成，并对申请记录加悲观写锁；重复执行动作返回 `409 INVALID_STATE_TRANSITION`。

### 4. 幂等创建

`POST /api/equipments` 和 `POST /api/borrow-requests` 必须携带 `Idempotency-Key`。

- `IdempotencyService` 使用「操作路径 + 请求体 JSON」计算 SHA-256 请求指纹。
- 幂等记录包含用户 ID、幂等键、请求指纹、首次响应 JSON、创建时间。
- 同用户、同键、同请求体且未超过 24 小时：不重复执行业务，直接返回首次响应，HTTP 状态为 `200`。
- 同键但请求体不同：返回 `409 IDEMPOTENCY_KEY_CONFLICT`。
- 首次请求失败会回滚，不写入幂等记录，允许使用相同键重试。
- 首次成功创建返回 `201`；业务数据与幂等记录在同一事务中提交。

### 5. 时间处理

- 请求时间使用带偏移的 ISO-8601，例如 `2026-03-02T14:00:00+08:00`。
- 实体统一使用 `Instant` 落库为 UTC；Hibernate 时区配置为 UTC。
- 响应统一由 `TimeUtils` 格式化为 `+08:00` 偏移。
- 不带偏移、纯日期、空格分隔时间均返回 `400 VALIDATION_FAILED`。
- 提交申请的时间规则：
  - `endTime` 必须晚于 `startTime`。
  - `startTime` 不得早于当前时间 5 分钟以上。
  - 单次借用不得超过 7 天。
- 逾期不单独落库为状态，查询时实时计算：
  - `BORROWED`：与当前时间比较。
  - `RETURNED`：与归还时间比较，逾期标记保留。
  - 天数按毫秒差除以 1 天向上取整，未逾期为 `0`。

### 6. 统一响应与错误处理

所有接口统一返回：

```json
{
  "code": "OK",
  "message": "success",
  "data": {},
  "traceId": "7f3c1a9e2b6d4f80"
}
```

- `TraceIdFilter` 为每个请求生成 16 位 `traceId`，写入响应头 `X-Trace-Id` 和日志 MDC。
- `GlobalExceptionHandler` 统一处理参数校验、业务异常、无权限、资源不存在和未预期异常。
- 未预期异常记录日志并返回 `500 INTERNAL_ERROR`，响应中不包含 Java 堆栈。
- 主要错误码：`VALIDATION_FAILED`、`INVALID_TIME_RANGE`、`IDEMPOTENCY_KEY_REQUIRED`、`UNAUTHORIZED`、`FORBIDDEN`、`NOT_OWNER`、`SELF_APPROVAL_FORBIDDEN`、`RESOURCE_NOT_FOUND`、`INSUFFICIENT_AVAILABILITY`、`EQUIPMENT_UNAVAILABLE`、`INVALID_STATE_TRANSITION`、`DUPLICATE_EQUIPMENT`、`IDEMPOTENCY_KEY_CONFLICT` 等。

### 7. 前端实现

- `views/LoginView.vue`：登录表单、校验、演示账号快速填充。
- `views/DashboardView.vue`：设备概况、待审批、借用中、逾期、可用数量、最近申请。
- `views/EquipmentView.vue`：设备筛选、时段筛选、新增/编辑设备、提交借用申请。
- `views/MyRequestsView.vue`：我的申请列表、状态筛选、详情、取消申请。
- `views/AdminRequestsView.vue`：全部申请、按状态/设备/申请人筛选、审批、领取、归还。
- `components/MainLayout.vue`：根据角色生成菜单和顶部用户信息。
- `components/RequestDetailDrawer.vue`：复用申请详情展示。
- `api/index.js`：自动附加 Bearer Token、统一解包响应、处理 401 跳转登录。
- `router/index.js`：登录守卫、管理员路由守卫、页面标题。
- `vite.config.js`：`/api` 代理到后端；代理转发前移除浏览器开发 Origin，避免代理请求被后端 CORS 误拦截。

### 8. 数据模型

JPA 自动生成以下表（`ddl-auto=update`）：

| 表 | 实体 | 说明 |
|---|---|---|
| `app_users` | `UserEntity` | 用户、BCrypt 密码、角色；用户名唯一 |
| `equipments` | `EquipmentEntity` | 设备、状态、总数、备注；名称+型号唯一 |
| `borrow_requests` | `BorrowRequestEntity` | 借用申请、时间窗、状态、审批与借还时间 |
| `idempotency_records` | `IdempotencyRecordEntity` | 用户幂等键、请求指纹、首次响应 JSON |

种子数据由 `DataInitializer` 在空库时写入：

| 用户名 | 密码 | 角色 |
|---|---|---|
| `stu_a` | `StuA@12345` | `STUDENT` |
| `stu_b` | `StuB@12345` | `STUDENT` |
| `admin` | `Admin@12345` | `ADMIN` |

| 设备 ID | 名称 | 型号 | 总数 | 初始状态 |
|---|---|---|---|---|
| 1 | 示波器 | DS1102Z-E | 1 | `AVAILABLE` |
| 2 | 万用表 | UT61E | 3 | `AVAILABLE` |
| 3 | 3D 打印机 | Ender-3 | 1 | `MAINTENANCE` |

## 接口一览

所有业务接口以 `/api` 开头。除登录外均需 `Authorization: Bearer <accessToken>`。

| 方法 | 路径 | 权限 | 幂等键 |
|---|---|---|---|
| `POST` | `/api/auth/login` | 公开 | 不需要 |
| `GET` | `/api/equipments` | 已登录 | 不需要 |
| `POST` | `/api/equipments` | 设备管理员 / 管理员 | 必须 |
| `PATCH` | `/api/equipments/{id}` | 设备管理员 / 管理员 | 不需要 |
| `POST` | `/api/borrow-requests` | 已登录 | 必须 |
| `GET` | `/api/borrow-requests/me` | 已登录 | 不需要 |
| `GET` | `/api/borrow-requests/{id}` | 本人或管理员 | 不需要 |
| `GET` | `/api/borrow-requests` | 设备管理员 / 管理员 | 不需要 |
| `POST` | `/api/borrow-requests/{id}/cancel` | 本人或管理员 | 不需要 |
| `POST` | `/api/borrow-requests/{id}/review` | 设备管理员 / 管理员，且非申请人 | 不需要 |
| `POST` | `/api/borrow-requests/{id}/pickup` | 设备管理员 / 管理员 | 不需要 |
| `POST` | `/api/borrow-requests/{id}/return` | 设备管理员 / 管理员 | 不需要 |

分页参数：`page` 默认 1，小于 1 按 1 处理；`size` 默认 10，大于 50 按 50 处理；非数字返回 `400 VALIDATION_FAILED`。

排序规则：设备列表按 `id` 升序；我的申请和管理员申请列表按 `createdAt` 降序、`id` 降序。

## 项目结构

```text
quanta_donglinyin/
├─ pom.xml                         后端 Maven 配置
├─ src/
│  ├─ main/
│  │  ├─ java/com/quanta/donglinyin/
│  │  │  ├─ DonglinyinApplication.java
│  │  │  ├─ auth/                  登录、JWT、用户、角色
│  │  │  ├─ equipment/             设备实体、库存、设备服务
│  │  │  ├─ borrow/                借用申请、状态机、审批借还
│  │  │  ├─ idempotency/           幂等记录与幂等执行
│  │  │  ├─ common/                统一响应、异常、时间、分页
│  │  │  ├─ config/                安全配置、种子数据
│  │  │  └─ controller/            EquipmentController 入口
│  │  └─ resources/
│  │     └─ application.properties 数据库、JWT、端口、CORS 配置
│  └─ test/java/com/quanta/donglinyin/
│     ├─ ContractIntegrationTest.java
│     └─ DonglinyinApplicationTests.java
├─ frontend/
│  ├─ package.json
│  ├─ vite.config.js
│  └─ src/
│     ├─ api/index.js
│     ├─ components/MainLayout.vue
│     ├─ components/RequestDetailDrawer.vue
│     ├─ router/index.js
│     ├─ stores/auth.js
│     ├─ utils/format.js
│     ├─ views/
│     └─ style.css
└─ data/                           默认 H2 数据文件，不提交 Git
```

不应提交到 Git 的内容：`target/`、`frontend/node_modules/`、`frontend/dist/`、`data/`、IDE 配置文件和压缩包。

## 快速开始

### 环境要求

- JDK 21
- Maven 3.9+
- Node.js 20.19+ 或 22+（推荐 Node 22）
- npm 10+
- MySQL 8.0+（可选，默认不需要）

### 1. 启动后端（H2）

在项目根目录执行：

```bash
mvn spring-boot:run
```

后端启动在 `http://localhost:8080`，首次启动会：

1. 在 `./data/` 创建 H2 数据库文件。
2. 自动建表。
3. 写入种子账号和设备数据。

### 2. 启动前端

另开一个终端：

```bash
cd frontend
npm install
npm run dev
```

浏览器访问终端显示的本地地址，默认 `http://127.0.0.1:5173`。若 5173 被占用，Vite 会自动使用下一个端口，API 代理仍然有效。

### 3. 登录

| 用户名 | 密码 | 角色 |
|---|---|---|
| `stu_a` | `StuA@12345` | 学生 |
| `stu_b` | `StuB@12345` | 学生 |
| `admin` | `Admin@12345` | 系统管理员 |

学生可以查询设备、提交/取消/查看自己的申请；`admin` 可以维护设备、查看全部申请、审批、登记领取和归还。

### 4. 可选：切换 MySQL

创建数据库和专用账号：

```sql
CREATE DATABASE lab_equipment
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

CREATE USER 'labflow'@'localhost' IDENTIFIED BY 'replace_with_strong_password';
GRANT ALL PRIVILEGES ON lab_equipment.* TO 'labflow'@'localhost';
FLUSH PRIVILEGES;
```

PowerShell 示例：

```powershell
$env:DB_URL="jdbc:mysql://127.0.0.1:3306/lab_equipment?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true"
$env:DB_USERNAME="labflow"
$env:DB_PASSWORD="replace_with_strong_password"
$env:DB_DRIVER="com.mysql.cj.jdbc.Driver"
mvn spring-boot:run
```

Bash 示例：

```bash
export DB_URL='jdbc:mysql://127.0.0.1:3306/lab_equipment?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true'
export DB_USERNAME='labflow'
export DB_PASSWORD='replace_with_strong_password'
export DB_DRIVER='com.mysql.cj.jdbc.Driver'
mvn spring-boot:run
```

首次连接空库时 Hibernate 会创建表，`DataInitializer` 会写入种子数据。不要提交真实数据库密码。

## 配置项

| 环境变量 | 默认值 | 说明 |
|---|---|---|
| `SERVER_PORT` | `8080` | 后端端口 |
| `DB_URL` | H2 文件数据库 `./data/equipment` | JDBC URL |
| `DB_USERNAME` | `sa` | 数据库用户名 |
| `DB_PASSWORD` | 空 | 数据库密码 |
| `DB_DRIVER` | `org.h2.Driver` | JDBC 驱动类 |
| `JPA_DDL_AUTO` | `update` | Hibernate 建表策略 |
| `JWT_SECRET` | 本地开发默认值 | HMAC 密钥，至少 32 字符；生产必须覆盖 |
| `JWT_EXPIRES_IN` | `7200` | Token 有效期（秒），不得小于 7200 |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | 允许的跨域来源，多个用逗号分隔 |
| `VITE_API_TARGET` | `http://127.0.0.1:8080` | Vite 开发代理目标 |

默认提供本地开发用 JWT 密钥仅用于方便启动，部署到公网前必须通过 `JWT_SECRET` 设置独立强随机密钥。

## 测试与验证

### 后端测试

```bash
mvn test
```

当前测试结果：**5 个测试，0 失败，0 错误**。

- `ContractIntegrationTest`（4 个场景）
  - 未登录 401、学生越权新增设备 403、分页上限和设备列表
  - 管理员新增设备幂等重放、设备局部更新
  - 完整借用链路：提交、幂等、请求体冲突、名额不足、越权取消、详情、审批、领取、归还、重复归还
  - 取消释放名额、重复取消、维修设备拦截
- `DonglinyinApplicationTests`
  - Spring 应用上下文加载

测试覆盖全部 12 个接口的正常路径与关键异常路径，数据库使用内存 H2。

### 前端构建

```bash
cd frontend
npm run build
```

生产构建输出到 `frontend/dist/`。当前仓库未包含前端单元测试或浏览器端 E2E 自动化测试。

## 未实现的功能

以下内容不在当前 v1.0 实现范围内。

### 业务功能

- [ ] 候补队列、逾期后拦截新申请（接口文档中标注为 v2 规划）
- [ ] 用户注册、修改密码、重置密码、用户管理后台
- [ ] 设备管理员初始账号（系统支持 `EQUIPMENT_ADMIN` 角色，但种子数据只提供学生与系统管理员账号）
- [ ] 设备删除、设备图片/附件上传、二维码或条码
- [ ] 设备批量导入、批量导出、Excel/PDF 报表
- [ ] 消息通知、邮件/短信提醒、逾期自动催还
- [ ] 借用到期自动取消或自动释放未领取申请
- [ ] 操作审计日志、审批历史流水、登录日志
- [ ] 后台首页专用统计接口（当前由前端基于列表接口汇总）
- [ ] 设备类别管理、独立库房/实验室管理、多租户

### 安全与运维

- [ ] Refresh Token、服务端主动注销、Token 黑名单
- [ ] 接口限流（接口文档中为可选项，错误码 `RATE_LIMITED` 未启用）
- [ ] 登录失败次数限制、验证码、多因素认证
- [ ] `/actuator/health` 等健康检查端点
- [ ] 结构化 JSON 日志、指标监控、链路追踪平台接入
- [ ] 数据库版本迁移工具（Flyway / Liquibase）、备份与恢复脚本
- [ ] Docker、Nginx、HTTPS、CI/CD 和生产部署配置
- [ ] 前端组件测试、前端 E2E 测试、性能与压力测试

## 已知限制

- **默认数据库为 H2**：自动化测试和默认启动使用 H2。MySQL 驱动与配置入口已预留，但 MySQL 环境未纳入自动化测试，切换后需要自行验证。
- **MySQL 与 H2 的差异**：MySQL 下需确保数据库已创建，且账号有建表权限；生产环境建议将 `JPA_DDL_AUTO` 改为 `validate` 并引入迁移脚本。
- **首页统计范围有限**：工作台从设备列表和申请列表接口取前 50 条汇总。数据量超过 50 条时，工作台统计不再代表全量数据。
- **幂等记录清理**：过期记录只在同一用户再次使用相同幂等键时才被替换，没有定时清理任务。
- **幂等并发边界**：同一用户使用相同幂等键的两个首次请求极端并发时，可能由数据库唯一约束拦截；当前未将唯一键冲突转换为幂等重放响应。
- **Token 存储**：前端将 Token 保存在 `localStorage`，存在 XSS 场景下的令牌泄露风险；生产环境建议结合 CSP 或改用 `HttpOnly` Cookie 方案。
- **无服务端会话**：JWT 签发后在有效期内持续有效，退出登录只清理浏览器本地状态，不会使 Token 在服务端立即失效。
- **逾期实时计算**：逾期不是独立持久化状态，由读取时的当前时间或归还时间计算。
- **查询索引**：当前以 JPA 映射和唯一约束为主，未针对大数据量补充借用时间窗复合索引。
- **前端包体积**：当前全量引入 Element Plus，主构建产物约 1.26 MB（gzip 约 409 KB），构建时存在大 chunk 警告，尚未做按需引入和进一步拆包。
- **历史遗留文件**：`controller/EquipmentController.java` 位于旧的 `controller` 包中，但实际在用；`model/Equipment.java` 是初始骨架遗留的未使用模型。

## 许可证

当前仓库未包含 `LICENSE` 文件，默认不构成开源授权。如需发布到 GitHub，请先补充许可证。
