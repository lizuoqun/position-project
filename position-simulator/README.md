# position-simulator — 独立 MQTT 位置上报模拟器（M1）

独立运行的 Python 进程，模拟多台设备通过 **MQTT** 向 EMQX 发布定位报文，走与真实设备一致的接入协议。

> **当前范围（M1）**：模拟器只负责向 EMQX 发布消息，并把消息发到规范主题 `device/{deviceNo}/location`。
> 平台后端尚未接通「EMQX → Kafka → 消费入库」链路，因此模拟器运行后**管理后台页面暂时不会出现新数据**，M1 的验收方式是 EMQX Dashboard 或订阅脚本能看到持续报文。后续步骤见文末「下一步」。

## 目录结构

```
position-simulator/
├── main.py                  # 入口
├── requirements.txt         # 仅依赖 paho-mqtt
├── config.example.json      # 配置样例（复制为 config.json 后修改）
├── routes/
│   └── beijing_demo.json    # 演示路线（WGS84 折线，首尾相同的环形路线）
├── simulator/
│   ├── config.py            # 配置解析与校验
│   ├── motion.py            # 路线巡航 / 随机游走 / 速度曲线
│   ├── publisher.py         # 单设备 MQTT 客户端（自动重连）
│   └── runner.py            # 多设备线程调度、统计与命令行入口
└── tools/
    └── subscribe.py         # 联调辅助：订阅查看模拟器发出的报文
```

## 环境准备

- Python 3.10+（当前环境 3.13 已验证）
- 已启动 `pos-emqx`（宿主机端口 1883）

```bash
cd position-simulator
pip install -r requirements.txt
```

## 快速开始

```bash
# 1. 复制配置并按需修改 broker、设备编号、token
cp config.example.json config.json

# 2. 另开一个终端订阅主题，观察报文（可选）
python tools/subscribe.py --count 5 --timeout 20

# 3. 启动模拟器（持续运行，Ctrl+C 停止）
python main.py --config config.json

# 或限定运行 30 秒、1 秒上报一次、只模拟前 2 台设备
python main.py --config config.json --count 2 --interval 1 --duration 30
```

`config.json` 已加入 `.gitignore`，避免把真实设备 token / broker 密码提交到仓库。

## 命令行参数

| 参数 | 说明 |
|---|---|
| `--config PATH` | 配置文件路径，默认 `config.json` |
| `--broker URL` | 覆盖 `broker.host/port`，如 `tcp://127.0.0.1:1883`、`ssl://host:8883`（ssl 自动启用 TLS） |
| `--count N` | 只模拟配置文件中的前 N 台设备 |
| `--interval SECONDS` | 覆盖所有设备的上报间隔（秒） |
| `--duration SECONDS` | 运行时长（秒），`0` 表示持续运行；不传时读取 `simulation.duration_seconds` |
| `--mode route\|random` | 覆盖所有设备的运动模式 |
| `--speed-mode constant\|variable\|stop` | 覆盖速度模式 |
| `--log-interval SECONDS` | 统计日志输出间隔，默认 10 秒 |

## 配置文件说明

```jsonc
{
  "broker": {
    "host": "127.0.0.1",
    "port": 1883,
    "username": "",              // broker 未开启认证时留空；开启后填写账号密码
    "password": "",
    "keepalive": 30,
    "qos": 1,                    // 0/1/2，默认 1
    "client_id_prefix": "sim",   // 实际 clientId: {prefix}-{deviceNo}-{随机后缀}
    "tls": false                 // true 时使用 TLS（8883 端口）
  },
  "topic_template": "device/{deviceNo}/location",
  "simulation": {
    "interval_seconds": 2,       // 上报间隔
    "duration_seconds": 0,       // 0 表示一直运行
    "mode": "route",             // 全局默认运动模式：route / random（设备可单独覆盖）
    "speed_mode": "variable",    // constant 匀速 / variable 变速 / stop 行停交替
    "move_seconds": 30,          // stop 模式：行驶时长
    "stop_seconds": 15,          // stop 模式：停靠时长
    "period_seconds": 40         // variable 模式：速度波动周期
  },
  "devices": [
    {
      "device_no": "SIM001",                          // 必填，设备编号（用于主题与报文）
      "token": "replace-with-device-mqtt-token",      // 设备 mqtt_token，M2 消费侧校验用
      "route": "routes/beijing_demo.json",            // route 模式必填，路径相对配置文件目录
      "route_loop": true,                             // 是否循环巡航
      "speed_kmh": 35,                                // 基础速度
      "mode": "random",                               // 可选：覆盖全局模式
      "start_lng": 116.397428,                        // random 模式必填；route 模式可不填
      "start_lat": 39.90923,
      "heading": 45,                                  // random 初始方向
      "radius_m": 800,                                // random 活动半径
      "interval_seconds": 1,                          // 可选：单设备覆盖上报间隔
      "battery": 100, "altitude": 45, "accuracy": 8   // 可选：电量/海拔/定位精度初值
    }
  ]
}
```

**校验规则**：设备编号非空、最长 64、不可重复，不能包含空格或 MQTT 主题保留字符（`/ + #`）；`device_no` 用于拼接主题，避免破坏 `device/{deviceNo}/location` 结构；`route` 模式必须有路线文件（至少 2 个不重合的点）；`random` 模式必须有起点经纬度；坐标范围、上报间隔、时长等均会校验，出错时会给出明确中文提示并以退出码 2 结束。

> 本地开发用 `docker-compose` 启动的 EMQX 当前允许匿名连接，所以样例配置里账号密码留空即可直接发布。生产或已开启认证的 broker 请填写 `username/password`；如果启用每设备独立认证，按 broker 要求配置账号。设备 `token` 本期只是放进报文里透传，M1 阶段 broker 与后端都不会校验它。

## 报文格式

- 主题：`device/{deviceNo}/location`，QoS 1，不保留（retain=false）
- Payload（UTF-8 JSON，紧凑格式）：

```json
{
  "deviceNo": "SIM001",
  "token": "replace-with-device-mqtt-token",
  "lng": 116.391,
  "lat": 39.907,
  "coordType": "WGS84",
  "altitude": 45.12,
  "speed": 31.2,
  "direction": 90,
  "accuracy": 8.3,
  "battery": 99,
  "timestamp": 1765950000000
}
```

| 字段 | 说明 |
|---|---|
| `deviceNo` | 设备编号，与主题中的 `{deviceNo}` 一致 |
| `token` | 设备 `mqtt_token`，供后端消费侧鉴权 |
| `lng` / `lat` | WGS84 经纬度，保留 7 位小数 |
| `coordType` | 固定 `WGS84` |
| `altitude` | 海拔（米），带轻微波动 |
| `speed` | 瞬时速度（km/h），`stop` 模式停靠时为 0 |
| `direction` | 方位角（0~359，正北 0，顺时针） |
| `accuracy` | 定位精度（米），在初值附近抖动 |
| `battery` | 电量（0~100），随运行缓慢下降 |
| `timestamp` | 上报时间戳（13 位毫秒） |

## 运动模型

- **route（路线模式）**：读取路线 JSON（`[lng, lat]` 数组，或 `{"points": [...]}`），按里程沿折线匀速/变速推进并插值坐标，方向取当前路段方位角；默认首尾相连循环，`route_loop=false` 时到终点后停止前进但仍继续上报。
- **random（随机游走模式）**：从起点出发，每步在航向基础上随机偏转、按速度前进，超出 `radius_m` 后自动朝起点折返。
- **速度模式**：
  - `constant`：按 `speed_kmh` 匀速；
  - `variable`：按 `period_seconds` 正弦波动（约 0.55~1.15 倍基础速度）；
  - `stop`：行驶 `move_seconds` 后停靠 `stop_seconds`，停靠期间速度 0、坐标不变（便于后续演示停留/超速类告警）。
- 每台设备有独立线程、独立 MQTT 客户端和相位偏移（不会所有设备同步停走）；上报间隔默认 `simulation.interval_seconds`，可单设备覆盖。

## 运行与验证（M1 验收）

1. 启动模拟器后控制台会输出连接、周期统计与最终汇总：

```
11:30:01 INFO [SIM001] 已连接 broker 127.0.0.1:1883
11:30:01 INFO 模拟器启动：broker=tcp://127.0.0.1:1883，设备 3 台，速度模式=variable，时长=持续运行（Ctrl+C 停止） ...
11:30:11 INFO 运行统计（10.0s）：发送 15 条（1.50 条/秒），失败 0，跳过 0 | SIM001: 发送 5/失败 0/跳过 0，...
```

2. 用辅助订阅脚本确认消息确实进入 broker：

```bash
python tools/subscribe.py --count 5 --timeout 20
# [sub #1] topic=device/SIM001/location qos=1 deviceNo=SIM001 lng=116.391 lat=39.907 speed=18.62 ...
```

3. 也可以打开 EMQX Dashboard（http://localhost:18083）查看连接数（每台模拟设备 1 个连接）与主题消息计数。
4. 断线恢复：停止 `pos-emqx` 容器后模拟器会周期性重连并跳过未连接期间的上报；重新启动 EMQX 后自动恢复发布（统计中的「跳过」会显示断线期间跳过的次数）。
5. 退出方式：`Ctrl+C`，模拟器会停止所有设备线程并断开 MQTT 连接，打印最终汇总；`--duration` 到期同样优雅退出。

## 常见问题

- **连接被拒绝 / 鉴权失败**：确认 `pos-emqx` 已启动、1883 端口可达；若 broker 开启了认证，在 `config.json` 的 `broker.username/password` 填正确账号，或检查是否允许匿名连接。
- **收不到消息**：确认订阅主题是 `device/+/location`，设备编号与配置一致；确认模拟器统计里「发送」在增长且「失败」为 0。
- **控制台中文乱码**：设置 `PYTHONIOENCODING=utf-8` 后重新运行。
- **配置文件报错**：错误信息会指出具体字段与原因；先确认是从 `config.example.json` 复制的合法 JSON（不能有注释与尾逗号）。

## 下一步（M2 已接通，后续 SSE）

平台侧 M2 消费链路已实现，模拟器发出的报文会真正进入平台（详见仓库根目录 `README.md` 与 `position-server` 源码）：

1. 由于 EMQX 5.5 开源版不含 Kafka 数据集成，后端 `MqttIngestBridge` 用 Paho 客户端订阅 `device/+/location`（QoS 1），按 `deviceNo` 作为消息 Key 转发到 Kafka topic `device-location`（3 分区，`deploy/docker-compose.yml` 的 `kafka-init` 自动创建）。
2. 后端 `DeviceLocationListener` + `DeviceLocationService` 批量消费：按 `deviceNo` 查询设备并校验 `token` 与 `device.mqtt_token` 一致，过滤已删除/停用设备、非 WGS84 坐标、越界经纬度/速度/方向/电量、超前 5 分钟或滞后 24 小时的报文；非法报文记录 WARN 日志后丢弃。
3. 合法轨迹写入 TDengine（`t_device_{id}`），刷新 Redis `device:latest:{deviceNo}`（Hash）与 `device:online:{deviceNo}`（TTL 取 `sys_config.device.offline-timeout-seconds`），并更新 `device` 表最后经纬度/上报时间/在线状态快照；高频轨迹不逐条写 `device_report`。
4. 使用前请确保模拟器 `devices[].token` 与设备管理中的 `mqtt_token` 一致（在设备管理页可重置令牌）；后续再接入 SSE 实时推送与监控页/大屏联动。
