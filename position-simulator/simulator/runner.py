"""模拟器运行器：多设备线程调度、上报统计与命令行入口。"""

from __future__ import annotations

import argparse
import json
import logging
import math
import random
import threading
import time
from dataclasses import dataclass
from pathlib import Path

from .config import (
    VALID_MODES,
    VALID_SPEED_MODES,
    AppConfig,
    ConfigError,
    DeviceConfig,
    load_config,
)
from .motion import RandomMotion, RouteMotion, SpeedProfile, load_route
from .publisher import DevicePublisher

logger = logging.getLogger("simulator")

BATTERY_DRAIN_MOVING_PER_SECOND = 0.03
BATTERY_DRAIN_STOPPED_PER_SECOND = 0.005
BATTERY_MIN = 5.0


@dataclass
class DeviceStats:
    sent: int = 0
    failed: int = 0
    skipped: int = 0
    last_speed_kmh: float = 0.0


class DeviceWorker(threading.Thread):
    """单台模拟设备：独立 MQTT 客户端 + 独立定时上报线程。"""

    def __init__(
        self,
        index: int,
        device: DeviceConfig,
        config: AppConfig,
        stop_event: threading.Event,
        stats: DeviceStats,
    ) -> None:
        super().__init__(name=f"sim-{device.device_no}", daemon=True)
        self.index = index
        self.device = device
        self.config = config
        self.stop_event = stop_event
        self.stats = stats
        self.interval = device.interval_seconds or config.simulation.interval_seconds
        self.mode = device.mode or config.simulation.mode
        self.topic = config.topic_template.format(deviceNo=device.device_no)
        self.phase = index * 7.0
        self._last_skip_log = 0.0

        if self.mode == "route":
            route_value = device.route
            if not route_value:
                raise ConfigError(f"设备 {device.device_no} 使用 route 模式但未配置 route")
            route_path = Path(route_value)
            if not route_path.is_absolute():
                route_path = config.base_dir / route_path
            points = load_route(route_path.resolve())
            self.motion: RouteMotion | RandomMotion = RouteMotion(
                points, loop=device.route_loop
            )
        else:
            if device.start_lng is None or device.start_lat is None:
                raise ConfigError(f"设备 {device.device_no} 使用 random 模式但缺少 start_lng/start_lat")
            self.motion = RandomMotion(
                device.start_lng, device.start_lat, device.heading, device.radius_m
            )

        sim = config.simulation
        self.speed_profile = SpeedProfile(
            mode=sim.speed_mode,
            base_kmh=device.speed_kmh,
            phase=self.phase,
            stop_seconds=sim.stop_seconds,
            move_seconds=sim.move_seconds,
            period_seconds=sim.period_seconds,
        )
        self.publisher = DevicePublisher(device.device_no, config.broker)
        self._battery = device.battery

    def run(self) -> None:
        self.publisher.start()
        if not self.publisher.wait_connected(10.0, self.stop_event):
            if not self.stop_event.is_set():
                logger.warning(
                    "[%s] 10 秒内未连接 broker，将继续自动重连并跳过未连接期间的上报",
                    self.device.device_no,
                )
        start = time.monotonic()
        last_tick = start
        first = True
        while not self.stop_event.is_set():
            now = time.monotonic()
            elapsed = now - start
            dt = 0.0 if first else max(0.0, now - last_tick)
            last_tick = now
            first = False
            self._tick(dt, elapsed)
            if self.stop_event.wait(self.interval):
                break
        self.publisher.stop()

    def _tick(self, dt_seconds: float, elapsed_seconds: float) -> None:
        speed_kmh = self.speed_profile.speed_at(elapsed_seconds)
        state = self.motion.step(dt_seconds, speed_kmh)
        self.stats.last_speed_kmh = speed_kmh

        if dt_seconds > 0:
            drain = (
                BATTERY_DRAIN_MOVING_PER_SECOND
                if speed_kmh > 0
                else BATTERY_DRAIN_STOPPED_PER_SECOND
            )
            self._battery = max(BATTERY_MIN, self._battery - drain * dt_seconds)

        alt = self.device.altitude + 2.5 * math.sin(elapsed_seconds / 25.0 + self.phase)
        alt += random.uniform(-0.4, 0.4)
        accuracy = max(1.0, min(50.0, self.device.accuracy + random.uniform(-2.5, 2.5)))
        payload = {
            "deviceNo": self.device.device_no,
            "token": self.device.token,
            "lng": round(state.lng, 7),
            "lat": round(state.lat, 7),
            "coordType": "WGS84",
            "altitude": round(alt, 2),
            "speed": round(speed_kmh, 2),
            "direction": int(round(state.direction)) % 360,
            "accuracy": round(accuracy, 2),
            "battery": int(round(self._battery)),
            "timestamp": int(time.time() * 1000),
        }

        if not self.publisher.is_connected():
            self.stats.skipped += 1
            if elapsed_seconds - self._last_skip_log >= 10.0:
                logger.warning(
                    "[%s] broker 未连接，跳过本次上报（累计跳过 %d 次）",
                    self.device.device_no,
                    self.stats.skipped,
                )
                self._last_skip_log = elapsed_seconds
            return

        body = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
        if self.publisher.publish(self.topic, body):
            self.stats.sent += 1
        else:
            self.stats.failed += 1
            if elapsed_seconds - self._last_skip_log >= 10.0:
                logger.warning(
                    "[%s] 上报发布失败（累计失败 %d 次）",
                    self.device.device_no,
                    self.stats.failed,
                )
                self._last_skip_log = elapsed_seconds


class SimulatorRunner:
    def __init__(self, config: AppConfig) -> None:
        self.config = config
        self.stop_event = threading.Event()
        self.stats: list[DeviceStats] = []
        self.workers: list[DeviceWorker] = []
        for index, device in enumerate(config.devices):
            stats = DeviceStats()
            worker = DeviceWorker(index, device, config, self.stop_event, stats)
            self.stats.append(stats)
            self.workers.append(worker)

    def run(self, log_interval: float = 10.0) -> None:
        duration = self.config.simulation.duration_seconds
        start = time.monotonic()
        for worker in self.workers:
            worker.start()
        next_summary = start + log_interval
        try:
            while any(worker.is_alive() for worker in self.workers):
                now = time.monotonic()
                if duration > 0 and now - start >= duration:
                    logger.info("已达到设定运行时长 %ss，准备停止模拟", duration)
                    break
                if now >= next_summary:
                    self._log_summary(now - start)
                    next_summary = now + log_interval
                time.sleep(0.2)
        except KeyboardInterrupt:
            logger.info("收到中断信号，正在停止模拟...")
        finally:
            self.stop_event.set()
            for worker in self.workers:
                worker.join(timeout=5.0)
            self._log_summary(time.monotonic() - start, final=True)

    def _log_summary(self, elapsed: float, final: bool = False) -> None:
        sent = sum(s.sent for s in self.stats)
        failed = sum(s.failed for s in self.stats)
        skipped = sum(s.skipped for s in self.stats)
        rate = sent / elapsed if elapsed > 0 else 0.0
        details = "，".join(
            f"{worker.device.device_no}: 发送 {stats.sent}/失败 {stats.failed}/跳过 {stats.skipped}"
            for worker, stats in zip(self.workers, self.stats)
        )
        prefix = "模拟结束汇总" if final else "运行统计"
        logger.info(
            "%s（%.1fs）：发送 %d 条（%.2f 条/秒），失败 %d，跳过 %d | %s",
            prefix,
            elapsed,
            sent,
            rate,
            failed,
            skipped,
            details,
        )


def _parse_broker_override(value: str) -> tuple[str, int, bool]:
    text = value.strip()
    if not text:
        raise ConfigError("--broker 不能为空")
    tls = False
    if "://" in text:
        scheme, rest = text.split("://", 1)
        scheme = scheme.lower()
        if scheme in ("tcp", "mqtt"):
            tls = False
        elif scheme in ("ssl", "tls", "mqtts"):
            tls = True
        else:
            raise ConfigError(f"--broker 协议不支持：{scheme}（支持 tcp:// 或 ssl://）")
    else:
        rest = text
    if ":" not in rest:
        raise ConfigError("--broker 格式应为 tcp://host:port")
    host, port_text = rest.rsplit(":", 1)
    host = host.strip()
    if not host:
        raise ConfigError("--broker 缺少主机名")
    try:
        port = int(port_text)
    except ValueError as exc:
        raise ConfigError(f"--broker 端口不合法：{port_text}") from exc
    if not 1 <= port <= 65535:
        raise ConfigError(f"--broker 端口必须在 [1, 65535] 范围内：{port}")
    return host, port, tls


def apply_cli_overrides(config: AppConfig, args: argparse.Namespace) -> None:
    if args.broker:
        host, port, tls = _parse_broker_override(args.broker)
        config.broker.host = host
        config.broker.port = port
        config.broker.tls = tls
    if args.count is not None:
        if args.count <= 0:
            raise ConfigError("--count 必须大于 0")
        config.devices = config.devices[: args.count]
    if args.interval is not None:
        if args.interval <= 0:
            raise ConfigError("--interval 必须大于 0")
        config.simulation.interval_seconds = args.interval
        for device in config.devices:
            device.interval_seconds = None
    if args.duration is not None:
        if args.duration < 0:
            raise ConfigError("--duration 不能小于 0")
        config.simulation.duration_seconds = args.duration
    if args.mode is not None:
        config.simulation.mode = args.mode
        for device in config.devices:
            device.mode = None
    if args.speed_mode is not None:
        config.simulation.speed_mode = args.speed_mode
    if args.log_interval is not None and args.log_interval <= 0:
        raise ConfigError("--log-interval 必须大于 0")

    # CLI 覆盖后重新校验每台设备的模式必填项
    for device in config.devices:
        mode = device.mode or config.simulation.mode
        if mode == "random" and (device.start_lng is None or device.start_lat is None):
            raise ConfigError(f"设备 {device.device_no} 使用 random 模式时必须配置 start_lng/start_lat")
        if mode == "route" and not device.route:
            raise ConfigError(f"设备 {device.device_no} 使用 route 模式时必须配置 route")


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        prog="position-simulator",
        description="独立 MQTT 位置上报模拟器：模拟多台设备向 EMQX 发布定位报文",
    )
    parser.add_argument("--config", default="config.json", help="配置文件路径（默认 config.json）")
    parser.add_argument("--broker", help="覆盖 broker 地址，如 tcp://127.0.0.1:1883 或 ssl://host:8883")
    parser.add_argument("--count", type=int, help="只模拟配置中的前 N 台设备")
    parser.add_argument("--interval", type=float, help="覆盖上报间隔（秒）")
    parser.add_argument(
        "--duration", type=float, help="运行时长（秒），0 表示持续运行；默认读取 simulation.duration_seconds"
    )
    parser.add_argument("--mode", choices=VALID_MODES, help="覆盖运动模式：route / random")
    parser.add_argument(
        "--speed-mode", choices=VALID_SPEED_MODES, help="覆盖速度模式：constant / variable / stop"
    )
    parser.add_argument("--log-interval", type=float, default=10.0, help="统计日志输出间隔（秒，默认 10）")
    return parser


def main(argv: list[str] | None = None) -> int:
    logging.basicConfig(
        level=logging.INFO,
        format="%(asctime)s %(levelname)s %(message)s",
        datefmt="%H:%M:%S",
    )
    args = build_parser().parse_args(argv)
    try:
        config = load_config(args.config)
        apply_cli_overrides(config, args)
        runner = SimulatorRunner(config)
    except ConfigError as exc:
        logger.error("配置错误：%s", exc)
        return 2

    interval_text = ", ".join(
        f"{w.device.device_no}={w.interval:g}s/{w.mode}/{w.device.speed_kmh:g}km/h"
        for w in runner.workers
    )
    duration = config.simulation.duration_seconds
    logger.info(
        "模拟器启动：broker=%s://%s:%s，设备 %d 台，速度模式=%s，时长=%s | %s",
        "ssl" if config.broker.tls else "tcp",
        config.broker.host,
        config.broker.port,
        len(runner.workers),
        config.simulation.speed_mode,
        f"{duration:g}s" if duration > 0 else "持续运行（Ctrl+C 停止）",
        interval_text,
    )
    logger.info("主题模板：%s，每台设备携带 deviceNo/token/WGS84 坐标/timestamp(ms)", config.topic_template)
    runner.run(log_interval=args.log_interval or 10.0)
    return 0
