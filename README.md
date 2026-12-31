# 设备位置上报与实时监控平台

> 文档版本：**v1.0（稳定版）**　｜　更新日期：2026-12-17
> 实现状态：一期基础框架已落地（基础设施编排 + 后端认证 + 前端页面骨架），其余模块按《设备位置监控平台-项目规划方案.md》迭代。

## 项目结构

```
position-project/
├── 设备位置监控平台-项目规划方案.md   # 规划方案（v0.2 决策版）
├── sql/                              # 建库建表脚本
│   ├── 01_mysql_business.sql         # MySQL 业务库
│   ├── 02_tdengine_track.sql         # TDengine 时序库
│   ├── 03_mysql_logical_delete.sql   # 旧库逻辑删除补列迁移脚本
│   ├── 04_mysql_sys_config.sql       # 旧库系统参数配置表补齐脚本（sys_config + 内置配置）
│   ├── 05_mysql_rbac_perm.sql        # 旧库 RBAC 权限标识与角色授权迁移脚本（permCode）
│   └── 06_mysql_track_simplify_config.sql # 旧库轨迹抽稀/去噪参数配置补齐脚本（track.simplify.*）
├── deploy/                           # 部署与接入配置
│   ├── docker-compose.yml            # 基础设施一键部署
│   └── application.yml               # Spring Boot 配置样例
├── position-web/                     # 前端（Vue3 + Vite + Leaflet + 天地图）
├── position-server/                  # 后端（Spring Boot 3.x + Java 21）
└── position-simulator/               # 独立 MQTT 模拟器（Python + paho-mqtt）
```

## 已定技术方案

| 项 | 选型 |
| --- | --- |
| 首期 | PC 端 |
| 前端 | Vue3 + Vite + Element Plus + Leaflet + 天地图（WGS84 不转换） |
| 后端 | Spring Boot 3.3 + Java 21 + MyBatis-Plus |
| 上报 | MQTT（模拟器推流）→ EMQX → Kafka → 消费入库 |
| 存储 | MySQL（业务）+ Redis（最新位置）+ TDengine（轨迹）+ SILO（兼容 MinIO 的对象存储） |
| 实时推送 | SSE（预留可切 WebSocket） |
| 单点登录 | Redis sessionVersion + SSE kickout |
| 通用 | 数据字典、全系统操作日志 |

## 当前实现进度

以下是当前代码已落地的部分，便于快速了解项目处于哪一阶段。

**后端（`position-server`）**

- 认证：`GET /api/auth/captcha`（登录图形验证码：4 位字母数字图片，答案存 Redis 5 分钟、一次性校验、同 IP 获取限流，`captcha.enabled` 可关闭）、`POST /api/auth/login`（账号密码 + 图形验证码登录、JWT 签发、登录日志记录、客户端 IP 解析；返回 `admin` 与 `permCodes`）、`POST /api/auth/register`（自助注册，无需验证码）、`POST /api/auth/logout`（递增会话版本使令牌立即失效并记录登出日志）、`GET /api/auth/session-check`（会话校验：校验令牌签名/过期/账号状态/会话版本，返回实时用户信息、管理员标识与最新权限标识 `permCodes`；不写操作/登录日志、不改会话版本）
- 接口级鉴权（RBAC / permCode）：`@RequirePerm` 注解标注 79 个接口所需权限标识，全局拦截器 `PermInterceptor`（`WebMvcConfig` 注册 `/**`）统一校验——白名单（`/auth/**`、`/health`、接口文档、GET 文件读取）放行，其余接口默认必须登录，标注 `@RequirePerm` 的接口校验用户通过启用角色获得的启用权限标识（任一匹配即通过），超级管理员自动放行，缺少权限返回 403；角色/权限变更实时生效（权限不放进 JWT，请求内缓存）；已移除 Controller 手工 `requireAdmin` 判断。权限种子含 55 条目录/菜单/按钮（51 个 permCode），`SUPER_ADMIN` 拥有全部权限，`USER` 默认拥有 27 个业务权限；旧库执行 `sql/05_mysql_rbac_perm.sql` 补齐
- 健康检查：`GET /api/health`
- 首页统计：`GET /api/home/stats`（设备总数、在线设备、今日上报、待处理告警；管理员统计全量，普通用户仅统计本人绑定设备与本人告警）
- 基础设施：统一返回 `Result`、业务异常 `BusinessException`、全局异常处理 `GlobalExceptionHandler`
- 操作日志：`@OperLog` 注解 + `OperLogAspect` AOP 切面，43 处 Controller 写操作自动记录到 `sys_oper_log`（敏感参数脱敏、记录耗时与成功/失败异常信息）
- 系统参数配置：`sys_config` 表（配置键/配置值/值类型/分组/内置标识/状态）支持动态调整刷新间隔、登录失败锁定次数等内部参数；`GET/POST/PUT/DELETE /api/config` 管理端增删改查（仅超管，写操作记录操作日志），`GET /api/config/value/{configKey}` 登录用户按配置键读取启用值；内置配置键不可改、不可删，用户新增配置删除为逻辑删除；`ConfigService.getString/getInt/getDouble/getBoolean` 供业务代码按配置键读取（本地缓存，写入即失效）；前端「系统管理 → 配置管理」页面
- 数据层：全库 18 张 MySQL 业务表统一使用 `deleted` 字段（0 正常 / 1 已删除）做逻辑删除，实体均标注 `@TableLogic`；关联表（`user_device`、`sys_user_role`、`sys_role_permission`）解绑为逻辑删除、重新绑定通过 `ON DUPLICATE KEY` 复用原记录；唯一索引字段（账号、手机号、设备编号、角色标识、字典类型/值、配置键）查重包含已删除记录；原生子查询统一补充 `deleted = 0`；旧库可执行 `sql/03_mysql_logical_delete.sql` 补列、`sql/04_mysql_sys_config.sql` 补配置表
- 位置接入（M2）：由于当前部署的 **EMQX 5.5.1 开源版不含 Kafka 数据集成**（Kafka 桥接为企业版能力），由后端内置 Paho 客户端（`MqttIngestBridge`，订阅配置 `mqtt.*` 的 `device/+/location`，QoS 1，断线 5 秒重试）把报文按 `deviceNo` 作为 Key 转发到 Kafka 主题 `device-location`；`DeviceLocationListener`（批量监听、手动立即提交）调用 `DeviceLocationService` 完成 JSON 解析与校验（设备存在且未删除、未停用、`token` 与 `device.mqtt_token` 一致、仅 WGS84、经纬度/速度/方向/电量范围、上报时间超前 5 分钟/滞后 24 小时拦截），校验通过后批量写 TDengine 轨迹（`t_device_{id}`）、`device:latest:{deviceNo}` Hash 与 `device:online:{deviceNo}`（TTL 读取 `sys_config.device.offline-timeout-seconds`）、条件更新 MySQL 设备快照（乱序旧点只写轨迹不覆盖最新位置）；高频位置不写 `device_report`。Kafka 主题 `device-location`（3 分区）由 `deploy/docker-compose.yml` 的 `kafka-init` 自动创建

**前端（`position-web`）**

- 路由与页面骨架：登录、首页、实时监控、轨迹回放、设备管理、数据大屏
- 基础设施：路由守卫（未登录跳转、会话校验）、Axios 请求封装（401 统一清理登录态）、Pinia 用户状态（保存 `admin` 与 `permCodes`，提供 `hasPerm`/`hasAnyPerm` 供按钮级控制）
- 静态资源：`SvgIcon` 图标组件（SVG 按需加载）
- 说明：页面多为骨架/占位实现，数据交互与安全拦截将随后端模块推进逐步接入。

**独立 MQTT 模拟器（`position-simulator`）与 M2 消费链路**

- Python + paho-mqtt 独立进程，按 JSON 配置为每台模拟设备建立独立 MQTT 客户端，向 `device/{deviceNo}/location` 发布 WGS84 定位报文（`deviceNo/token/lng/lat/coordType/altitude/speed/direction/accuracy/battery/timestamp(ms)`）
- 支持 `route`（沿预设折线巡航）/ `random`（随机游走）运动模式与 `constant / variable / stop` 速度模式；多设备独立线程与相位、断线自动重连、周期统计日志、`Ctrl+C` / `--duration` 优雅退出；`tools/subscribe.py` 可用于订阅验证
- **M2 平台消费链路已接通**：模拟器 → EMQX → 后端 `MqttIngestBridge` → Kafka `device-location`（Key=deviceNo，3 分区）→ `DeviceLocationListener` 批量消费 → Token/设备/坐标/时间校验 → TDengine 轨迹 + Redis `device:latest`/`device:online` + MySQL 设备快照；配置中的 `token` 必须与设备管理里的 `mqtt_token` 一致，否则报文被丢弃

> 尚未落地的模块（SSE 实时推送、告警检测引擎、数据大屏真实数据、统计报表等）以规划方案为准，一期按链路顺序逐步补齐；设备位置上报链路（模拟器 → EMQX → Kafka → 消费入库）已打通。

## 启动方式

### 1. 启动基础设施

```bash
cd deploy
docker compose up -d
```

首次启动会自动建库建表、创建对象存储桶。端口清单：

| 服务 | 宿主机端口 | 说明 |
| --- | --- | --- |
| MySQL | 3307 → 容器 3306 | 映射到 3307 以避免与本机 3306 冲突 |
| Redis | 6379 | — |
| 对象存储（SILO） | 9000 / 9002 | S3 API / 管理控制台（容器内 9001，本机 9001 被占用时映射到 9002） |
| Kafka | 9092 | KRaft 模式，免 Zookeeper |
| EMQX | 1883 / 8083 / 8883 / 18083 | MQTT TCP / WebSocket / TLS / Dashboard（已关闭匿名登录） |
| TDengine | 6030 / 6041 / 6042-6049 | Native / RESTful / RPC |

对象存储使用 SILO（`pgsty/silo`）：MinIO 官方镜像已从 Docker Hub 下架，SILO 为兼容替代，`MINIO_ROOT_*` 环境变量、9000 API 与 S3 接口均与 MinIO 一致；首次启动自动创建 `avatar`（公开读）、`device`、`attachment`（私有读）三个桶。头像通过 `POST /api/file/upload` 上传、`GET /api/file/{id}` 读取，元数据记录在 `sys_file`，`sys_user.avatar` 保存文件访问地址。

### 2. 启动后端

```bash
cd position-server
./mvnw spring-boot:run        # Windows 用 mvnw.cmd spring-boot:run
```

启动后访问 `http://localhost:8080/api/health` 应返回健康检查响应，即表示后端就绪。

配置文件在 `src/main/resources/application.yml`，连接信息与密码均已支持环境变量覆盖（`${ENV_VAR:默认值}`），本地开发默认值已对齐 `deploy/docker-compose.yml`（MySQL 宿主机端口 3307，各密码与 compose 一致），直接启动即可连接 Docker 容器；生产环境请通过 `MYSQL_PASSWORD`、`REDIS_PASSWORD`、`MINIO_SECRET_KEY`、`MQTT_PASSWORD`、`TDENGINE_PASSWORD`、`JWT_SECRET` 等环境变量覆盖，详见文件头部注释。

### 3. 启动前端

```bash
cd position-web
npm install
npm run dev
```

访问 http://localhost:6173 。天地图密钥通过前端环境变量 `VITE_TIANDITU_TK` 配置：复制 `position-web/.env.example` 为 `.env` 并填入自己的密钥（`.env` 已被 git 忽略，不会提交）。

前端开发服务器已将 `/api` 代理到后端 `http://localhost:8080`，本地联调无需额外配置跨域。

**前端工程化**（Vue3 + TypeScript + Vite）：

| 项 | 说明 |
| --- | --- |
| 技术栈 | Vue3 + TypeScript + Vite + Element Plus + Vue Router + Pinia |
| 功能库 | Leaflet（天地图）、ECharts（按需引入）、Axios、Dayjs（中文+插件） |
| 工程化 | ESLint（flat config）+ Prettier + unplugin-auto-import |
| 自动导入 | Vue / Vue Router / Pinia 常用 API 免手写 import，声明在 `src/auto-imports.d.ts` |
| 静态资源 | `src/assets/icons`（SVG 图标，`<SvgIcon name="文件名" :size="16" />` 按需加载）、`src/assets/images`（图片，使用 `@assets/images/xxx.png` 引用） |

常用命令：

```bash
npm run dev           # 开发
npm run build         # 类型检查 + 生产构建
npm run typecheck     # 仅类型检查
npm run lint          # ESLint 检查（lint:fix 自动修复）
npm run format        # Prettier 格式化（format:check 检查）
```

> 首次 `dev`/`build` 会自动生成 `src/auto-imports.d.ts` 与 `.eslintrc-auto-import.json`（自动导入的类型/全局声明），已纳入工程，无需手动维护。

### 4. 启动独立 MQTT 模拟器（可选）

需先启动基础设施（EMQX 1883、Kafka 9092、MySQL、Redis、TDengine）与后端服务。在设备管理中创建设备并记录 `device_no` 与 `mqtt_token`，填入模拟器配置的 `devices[].device_no/token`：

```bash
cd position-simulator
pip install -r requirements.txt
# config.json 已按 config.example.json 生成（已 gitignore），按需修改 broker、设备编号、token
python main.py --config config.json
# 另开一个终端订阅验证报文
python tools/subscribe.py --count 5 --timeout 20
```

常用参数：`--count 2`（前 N 台设备）、`--interval 1`（上报间隔秒）、`--duration 30`（运行时长秒，0 为持续）、`--mode route|random`、`--speed-mode constant|variable|stop`。配置字段、报文格式与验证步骤详见 `position-simulator/README.md`。

后端运行后，模拟器报文经 EMQX → 后端 MQTT 桥接 → Kafka `device-location` → Kafka 消费校验入库：TDengine 可按设备查询轨迹回放，Redis 写入 `device:latest:{deviceNo}` 与 `device:online:{deviceNo}`，设备列表的快照（最后经纬度/上报时间/在线状态）随之刷新；非法 Token、停用/已删除设备、越界坐标、时间超前/过期等报文会被丢弃（后端日志记录原因），且高频位置不写入 `device_report`。

## 默认账号

- 管理员：`admin` / `admin123`（初始化脚本中的 BCrypt 示例值，上线前必须修改）
