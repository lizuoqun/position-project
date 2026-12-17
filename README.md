# 设备位置上报与实时监控平台

## 项目结构

```
position-project/
├── 设备位置监控平台-项目规划方案.md   # 规划方案（v0.2 决策版）
├── sql/                              # 建库建表脚本
│   ├── 01_mysql_business.sql         # MySQL 业务库
│   └── 02_tdengine_track.sql         # TDengine 时序库
├── deploy/                           # 部署与接入配置
│   ├── docker-compose.yml            # 基础设施一键部署
│   └── application.yml               # Spring Boot 配置样例
├── position-web/                     # 前端（Vue3 + Vite + Leaflet + 天地图）
└── position-server/                  # 后端（Spring Boot 3.x + Java 21）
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

## 启动方式

### 1. 启动基础设施

```bash
cd deploy
docker compose up -d
```

首次启动会自动建库建表、创建对象存储桶。端口：MySQL 3307→容器 3306 / Redis 6379 / 对象存储 9000(S3 API),9001(控制台) / Kafka 9092 / EMQX 1883,18083 / TDengine 6030,6041。MySQL 映射到宿主机 3307 以避免与本机 3306 冲突。对象存储使用 SILO（MinIO 官方镜像已从 Docker Hub 下架，SILO 为兼容替代，环境变量与 S3 接口均一致）。

### 2. 启动后端

```bash
cd position-server
./mvnw spring-boot:run        # Windows 用 mvnw.cmd spring-boot:run
```

配置文件在 `src/main/resources/application.yml`，连接信息与密码均已支持环境变量覆盖（`${ENV_VAR:默认值}`），本地开发默认值已对齐 `deploy/docker-compose.yml`（MySQL 宿主机端口 3307，各密码与 compose 一致），直接启动即可连接 Docker 容器；生产环境请通过 `MYSQL_PASSWORD`、`REDIS_PASSWORD`、`MINIO_SECRET_KEY`、`MQTT_PASSWORD`、`TDENGINE_PASSWORD`、`JWT_SECRET` 等环境变量覆盖，详见文件头部注释。

### 3. 启动前端

```bash
cd position-web
npm install
npm run dev
```

访问 http://localhost:6173 。天地图密钥通过前端环境变量 `VITE_TIANDITU_TK` 配置：复制 `position-web/.env.example` 为 `.env` 并填入自己的密钥（`.env` 已被 git 忽略，不会提交）。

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

## 默认账号

- 管理员：`admin` / `admin123`（初始化脚本中的 BCrypt 示例值，上线前必须修改）
