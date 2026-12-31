"""配置加载与校验。"""

from __future__ import annotations

import json
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

VALID_MODES = ("route", "random")
VALID_SPEED_MODES = ("constant", "variable", "stop")
DEVICE_NO_MAX_LEN = 64
INVALID_DEVICE_NO_CHARS = set(" \t\r\n/+#")


class ConfigError(Exception):
    """配置错误（字段缺失、取值非法等）。"""


@dataclass
class BrokerConfig:
    host: str = "127.0.0.1"
    port: int = 1883
    username: str = ""
    password: str = ""
    keepalive: int = 30
    qos: int = 1
    client_id_prefix: str = "sim"
    tls: bool = False


@dataclass
class SimulationConfig:
    interval_seconds: float = 2.0
    duration_seconds: float = 0.0
    mode: str = "route"
    speed_mode: str = "variable"
    stop_seconds: float = 15.0
    move_seconds: float = 30.0
    period_seconds: float = 40.0


@dataclass
class DeviceConfig:
    device_no: str
    token: str = ""
    route: str | None = None
    route_loop: bool = True
    speed_kmh: float = 35.0
    start_lng: float | None = None
    start_lat: float | None = None
    heading: float = 0.0
    radius_m: float = 1200.0
    battery: float = 100.0
    altitude: float = 45.0
    accuracy: float = 8.0
    mode: str | None = None
    interval_seconds: float | None = None


@dataclass
class AppConfig:
    broker: BrokerConfig = field(default_factory=BrokerConfig)
    simulation: SimulationConfig = field(default_factory=SimulationConfig)
    topic_template: str = "device/{deviceNo}/location"
    devices: list[DeviceConfig] = field(default_factory=list)
    base_dir: Path = field(default_factory=Path.cwd)


def _as_float(value: Any, field_name: str, default: float | None = None) -> float:
    if value is None:
        if default is None:
            raise ConfigError(f"{field_name} 不能为空")
        return default
    try:
        number = float(value)
    except (TypeError, ValueError) as exc:
        raise ConfigError(f"{field_name} 必须是数字，当前为 {value!r}") from exc
    if number != number:  # NaN
        raise ConfigError(f"{field_name} 不能是 NaN")
    return number


def _as_int(value: Any, field_name: str, default: int | None = None) -> int:
    if value is None:
        if default is None:
            raise ConfigError(f"{field_name} 不能为空")
        return default
    try:
        return int(value)
    except (TypeError, ValueError) as exc:
        raise ConfigError(f"{field_name} 必须是整数，当前为 {value!r}") from exc


def _as_bool(value: Any, field_name: str, default: bool) -> bool:
    if value is None:
        return default
    if isinstance(value, bool):
        return value
    if isinstance(value, str):
        lowered = value.strip().lower()
        if lowered in ("true", "1", "yes", "on"):
            return True
        if lowered in ("false", "0", "no", "off"):
            return False
    raise ConfigError(f"{field_name} 必须是布尔值，当前为 {value!r}")


def _validate_device_no(device_no: str, index: int) -> None:
    if not device_no:
        raise ConfigError(f"devices[{index}].device_no 不能为空")
    if len(device_no) > DEVICE_NO_MAX_LEN:
        raise ConfigError(f"devices[{index}].device_no 长度不能超过 {DEVICE_NO_MAX_LEN}")
    if any(ch in INVALID_DEVICE_NO_CHARS for ch in device_no):
        raise ConfigError(
            f"devices[{index}].device_no 不能包含空格或 MQTT 主题保留字符（/ + #）：{device_no!r}"
        )


def _validate_lng_lat(lng: float, lat: float, field_name: str) -> None:
    if not -180.0 <= lng <= 180.0:
        raise ConfigError(f"{field_name}.lng 必须在 [-180, 180] 范围内，当前为 {lng}")
    if not -90.0 <= lat <= 90.0:
        raise ConfigError(f"{field_name}.lat 必须在 [-90, 90] 范围内，当前为 {lat}")


def parse_config(raw: dict[str, Any], base_dir: Path) -> AppConfig:
    broker_raw = raw.get("broker") or {}
    if not isinstance(broker_raw, dict):
        raise ConfigError("broker 必须是对象")
    broker = BrokerConfig(
        host=str(broker_raw.get("host") or "127.0.0.1").strip(),
        port=_as_int(broker_raw.get("port"), "broker.port", 1883),
        username=str(broker_raw.get("username") or ""),
        password=str(broker_raw.get("password") or ""),
        keepalive=_as_int(broker_raw.get("keepalive"), "broker.keepalive", 30),
        qos=_as_int(broker_raw.get("qos"), "broker.qos", 1),
        client_id_prefix=str(broker_raw.get("client_id_prefix") or "sim").strip(),
        tls=_as_bool(broker_raw.get("tls"), "broker.tls", False),
    )
    if not broker.host:
        raise ConfigError("broker.host 不能为空")
    if not 1 <= broker.port <= 65535:
        raise ConfigError(f"broker.port 必须在 [1, 65535] 范围内，当前为 {broker.port}")
    if broker.qos not in (0, 1, 2):
        raise ConfigError(f"broker.qos 只能是 0/1/2，当前为 {broker.qos}")
    if not 5 <= broker.keepalive <= 3600:
        raise ConfigError(f"broker.keepalive 必须在 [5, 3600] 秒范围内，当前为 {broker.keepalive}")
    if not broker.client_id_prefix:
        raise ConfigError("broker.client_id_prefix 不能为空")

    sim_raw = raw.get("simulation") or {}
    if not isinstance(sim_raw, dict):
        raise ConfigError("simulation 必须是对象")
    simulation = SimulationConfig(
        interval_seconds=_as_float(sim_raw.get("interval_seconds"), "simulation.interval_seconds", 2.0),
        duration_seconds=_as_float(sim_raw.get("duration_seconds"), "simulation.duration_seconds", 0.0),
        mode=str(sim_raw.get("mode") or "route").strip().lower(),
        speed_mode=str(sim_raw.get("speed_mode") or "variable").strip().lower(),
        stop_seconds=_as_float(sim_raw.get("stop_seconds"), "simulation.stop_seconds", 15.0),
        move_seconds=_as_float(sim_raw.get("move_seconds"), "simulation.move_seconds", 30.0),
        period_seconds=_as_float(sim_raw.get("period_seconds"), "simulation.period_seconds", 40.0),
    )
    if simulation.interval_seconds <= 0:
        raise ConfigError("simulation.interval_seconds 必须大于 0")
    if simulation.duration_seconds < 0:
        raise ConfigError("simulation.duration_seconds 不能小于 0")
    if simulation.mode not in VALID_MODES:
        raise ConfigError(f"simulation.mode 只能是 {VALID_MODES}，当前为 {simulation.mode!r}")
    if simulation.speed_mode not in VALID_SPEED_MODES:
        raise ConfigError(
            f"simulation.speed_mode 只能是 {VALID_SPEED_MODES}，当前为 {simulation.speed_mode!r}"
        )
    if simulation.stop_seconds <= 0 or simulation.move_seconds <= 0:
        raise ConfigError("simulation.stop_seconds 与 simulation.move_seconds 必须大于 0")
    if simulation.period_seconds <= 0:
        raise ConfigError("simulation.period_seconds 必须大于 0")

    topic_template = str(raw.get("topic_template") or "device/{deviceNo}/location")
    if "{deviceNo}" not in topic_template:
        raise ConfigError("topic_template 必须包含占位符 {deviceNo}")

    devices_raw = raw.get("devices")
    if not isinstance(devices_raw, list) or not devices_raw:
        raise ConfigError("devices 必须是非空数组")

    devices: list[DeviceConfig] = []
    seen: set[str] = set()
    for index, item in enumerate(devices_raw):
        if not isinstance(item, dict):
            raise ConfigError(f"devices[{index}] 必须是对象")
        device_no = str(item.get("device_no") or "").strip()
        _validate_device_no(device_no, index)
        if device_no in seen:
            raise ConfigError(f"devices[{index}].device_no 重复：{device_no}")
        seen.add(device_no)

        mode = item.get("mode")
        if mode is not None:
            mode = str(mode).strip().lower()
            if mode not in VALID_MODES:
                raise ConfigError(
                    f"devices[{index}].mode 只能是 {VALID_MODES}，当前为 {mode!r}"
                )
        effective_mode = mode or simulation.mode

        route = item.get("route")
        if route is not None:
            route = str(route).strip()
            if not route:
                raise ConfigError(f"devices[{index}].route 不能为空字符串")

        device = DeviceConfig(
            device_no=device_no,
            token=str(item.get("token") or ""),
            route=route,
            route_loop=_as_bool(item.get("route_loop"), f"devices[{index}].route_loop", True),
            speed_kmh=_as_float(item.get("speed_kmh"), f"devices[{index}].speed_kmh", 35.0),
            start_lng=_as_float(item.get("start_lng"), f"devices[{index}].start_lng", None)
            if item.get("start_lng") is not None
            else None,
            start_lat=_as_float(item.get("start_lat"), f"devices[{index}].start_lat", None)
            if item.get("start_lat") is not None
            else None,
            heading=_as_float(item.get("heading"), f"devices[{index}].heading", 0.0),
            radius_m=_as_float(item.get("radius_m"), f"devices[{index}].radius_m", 1200.0),
            battery=_as_float(item.get("battery"), f"devices[{index}].battery", 100.0),
            altitude=_as_float(item.get("altitude"), f"devices[{index}].altitude", 45.0),
            accuracy=_as_float(item.get("accuracy"), f"devices[{index}].accuracy", 8.0),
            mode=mode,
            interval_seconds=_as_float(
                item.get("interval_seconds"), f"devices[{index}].interval_seconds", None
            )
            if item.get("interval_seconds") is not None
            else None,
        )
        if device.speed_kmh < 0:
            raise ConfigError(f"devices[{index}].speed_kmh 不能小于 0")
        if device.radius_m <= 0:
            raise ConfigError(f"devices[{index}].radius_m 必须大于 0")
        if not 0 <= device.battery <= 100:
            raise ConfigError(f"devices[{index}].battery 必须在 [0, 100] 范围内")
        if device.interval_seconds is not None and device.interval_seconds <= 0:
            raise ConfigError(f"devices[{index}].interval_seconds 必须大于 0")
        if device.start_lng is not None or device.start_lat is not None:
            if device.start_lng is None or device.start_lat is None:
                raise ConfigError(f"devices[{index}] 的 start_lng 与 start_lat 需要同时配置")
            _validate_lng_lat(device.start_lng, device.start_lat, f"devices[{index}]")

        if effective_mode == "random":
            if device.start_lng is None or device.start_lat is None:
                raise ConfigError(
                    f"devices[{index}]（{device_no}）使用 random 模式时必须配置 start_lng/start_lat"
                )
        elif effective_mode == "route":
            if not device.route:
                raise ConfigError(f"devices[{index}]（{device_no}）使用 route 模式时必须配置 route")
        devices.append(device)

    return AppConfig(
        broker=broker,
        simulation=simulation,
        topic_template=topic_template,
        devices=devices,
        base_dir=base_dir,
    )


def load_config(path: str | Path) -> AppConfig:
    config_path = Path(path)
    if not config_path.is_file():
        raise ConfigError(
            f"配置文件不存在：{config_path.resolve()}；请将 config.example.json 复制为 config.json 后按需修改"
        )
    try:
        raw = json.loads(config_path.read_text(encoding="utf-8"))
    except json.JSONDecodeError as exc:
        raise ConfigError(f"配置文件不是合法 JSON（{config_path}）：{exc}") from exc
    if not isinstance(raw, dict):
        raise ConfigError("配置文件根节点必须是 JSON 对象")
    return parse_config(raw, config_path.resolve().parent)
