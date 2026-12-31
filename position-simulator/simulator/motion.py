"""运动模型：路线折线巡航、随机游走、速度曲线。"""

from __future__ import annotations

import json
import math
import random
from dataclasses import dataclass
from pathlib import Path

from .config import ConfigError

EARTH_RADIUS_M = 6371000.0
_STOP_SPEED_THRESHOLD = 0.0


def haversine_m(lng1: float, lat1: float, lng2: float, lat2: float) -> float:
    """两点球面距离（米）。"""
    phi1 = math.radians(lat1)
    phi2 = math.radians(lat2)
    d_phi = math.radians(lat2 - lat1)
    d_lambda = math.radians(lng2 - lng1)
    a = math.sin(d_phi / 2) ** 2 + math.cos(phi1) * math.cos(phi2) * math.sin(d_lambda / 2) ** 2
    return 2 * EARTH_RADIUS_M * math.asin(min(1.0, math.sqrt(a)))


def bearing_deg(lng1: float, lat1: float, lng2: float, lat2: float) -> float:
    """从点 1 指向点 2 的方位角（0~360，正北为 0，顺时针）。"""
    phi1 = math.radians(lat1)
    phi2 = math.radians(lat2)
    d_lambda = math.radians(lng2 - lng1)
    y = math.sin(d_lambda) * math.cos(phi2)
    x = math.cos(phi1) * math.sin(phi2) - math.sin(phi1) * math.cos(phi2) * math.cos(d_lambda)
    return (math.degrees(math.atan2(y, x)) + 360.0) % 360.0


def destination(lng: float, lat: float, bearing: float, distance_m: float) -> tuple[float, float]:
    """从起点沿方位角移动指定距离后的坐标。"""
    if distance_m == 0:
        return lng, lat
    delta = distance_m / EARTH_RADIUS_M
    theta = math.radians(bearing)
    phi1 = math.radians(lat)
    lambda1 = math.radians(lng)
    sin_phi2 = math.sin(phi1) * math.cos(delta) + math.cos(phi1) * math.sin(delta) * math.cos(theta)
    phi2 = math.asin(max(-1.0, min(1.0, sin_phi2)))
    lambda2 = lambda1 + math.atan2(
        math.sin(theta) * math.sin(delta) * math.cos(phi1),
        math.cos(delta) - math.sin(phi1) * math.sin(phi2),
    )
    return math.degrees(lambda2), math.degrees(phi2)


@dataclass
class MotionState:
    lng: float
    lat: float
    direction: float


class RouteMotion:
    """沿预设折线路线按里程巡航。"""

    def __init__(self, points: list[tuple[float, float]], loop: bool = True) -> None:
        if len(points) < 2:
            raise ConfigError("路线至少需要 2 个坐标点")
        self.points = points
        self.loop = loop
        self._segments: list[tuple[float, float, float, float, float, float, float]] = []
        cumulative = 0.0
        for index in range(len(points) - 1):
            lng1, lat1 = points[index]
            lng2, lat2 = points[index + 1]
            length = haversine_m(lng1, lat1, lng2, lat2)
            if length <= 0.01:
                continue
            brng = bearing_deg(lng1, lat1, lng2, lat2)
            self._segments.append((cumulative, cumulative + length, lng1, lat1, lng2, lat2, brng))
            cumulative += length
        if not self._segments:
            raise ConfigError("路线坐标点全部重合，无法模拟移动")
        if loop:
            last_lng, last_lat = self._segments[-1][4], self._segments[-1][5]
            first_lng, first_lat = self._segments[0][2], self._segments[0][3]
            length = haversine_m(last_lng, last_lat, first_lng, first_lat)
            if length > 0.01:
                brng = bearing_deg(last_lng, last_lat, first_lng, first_lat)
                self._segments.append(
                    (cumulative, cumulative + length, last_lng, last_lat, first_lng, first_lat, brng)
                )
                cumulative += length
        self.total_length_m = cumulative
        self._cursor_m = 0.0
        self._state = MotionState(
            lng=self.points[0][0],
            lat=self.points[0][1],
            direction=self._segments[0][6],
        )
        self.finished = False

    @property
    def state(self) -> MotionState:
        return self._state

    def step(self, dt_seconds: float, speed_kmh: float) -> MotionState:
        if dt_seconds > 0 and speed_kmh > _STOP_SPEED_THRESHOLD and not self.finished:
            self._advance(speed_kmh * dt_seconds / 3.6)
        return self._state

    def _advance(self, distance_m: float) -> None:
        target = self._cursor_m + distance_m
        if self.loop:
            target %= self.total_length_m
        else:
            target = min(target, self.total_length_m)
        self._cursor_m = target
        if target >= self.total_length_m and not self.loop:
            self.finished = True
        for start, end, lng1, lat1, lng2, lat2, brng in self._segments:
            if start <= target <= end:
                ratio = (target - start) / (end - start) if end > start else 0.0
                self._state = MotionState(
                    lng=lng1 + (lng2 - lng1) * ratio,
                    lat=lat1 + (lat2 - lat1) * ratio,
                    direction=brng,
                )
                return
        # 里程回绕到终点之外时兜底落在最后一段末尾
        _, _, lng1, lat1, lng2, lat2, brng = self._segments[-1]
        self._state = MotionState(lng=lng2, lat=lat2, direction=brng)


class RandomMotion:
    """围绕起点随机游走，超出半径后朝起点方向折返。"""

    def __init__(
        self,
        start_lng: float,
        start_lat: float,
        heading_deg: float = 0.0,
        radius_m: float = 1200.0,
    ) -> None:
        self.start_lng = start_lng
        self.start_lat = start_lat
        self.radius_m = radius_m
        self._state = MotionState(lng=start_lng, lat=start_lat, direction=heading_deg % 360.0)

    @property
    def state(self) -> MotionState:
        return self._state

    def step(self, dt_seconds: float, speed_kmh: float) -> MotionState:
        if dt_seconds <= 0 or speed_kmh <= _STOP_SPEED_THRESHOLD:
            return self._state
        heading = (self._state.direction + random.uniform(-18.0, 18.0)) % 360.0
        distance_from_start = haversine_m(self._state.lng, self._state.lat, self.start_lng, self.start_lat)
        if distance_from_start >= self.radius_m * 0.85:
            home_bearing = bearing_deg(self._state.lng, self._state.lat, self.start_lng, self.start_lat)
            heading = (home_bearing + random.uniform(-25.0, 25.0)) % 360.0
        lng, lat = destination(
            self._state.lng, self._state.lat, heading, speed_kmh * dt_seconds / 3.6
        )
        lng = max(-180.0, min(180.0, lng))
        lat = max(-90.0, min(90.0, lat))
        self._state = MotionState(lng=lng, lat=lat, direction=heading)
        return self._state


class SpeedProfile:
    """速度曲线：匀速 / 变速 / 行停交替。"""

    def __init__(
        self,
        mode: str,
        base_kmh: float,
        phase: float = 0.0,
        stop_seconds: float = 15.0,
        move_seconds: float = 30.0,
        period_seconds: float = 40.0,
    ) -> None:
        self.mode = mode
        self.base_kmh = base_kmh
        self.phase = phase
        self.stop_seconds = stop_seconds
        self.move_seconds = move_seconds
        self.period_seconds = period_seconds

    def speed_at(self, elapsed_seconds: float) -> float:
        if self.base_kmh <= 0:
            return 0.0
        if self.mode == "constant":
            return self.base_kmh
        if self.mode == "variable":
            wave = 0.85 + 0.3 * math.sin(2 * math.pi * elapsed_seconds / self.period_seconds + self.phase)
            return max(0.0, self.base_kmh * wave)
        # stop: 移动 move_seconds 后停靠 stop_seconds
        cycle = self.move_seconds + self.stop_seconds
        position = (elapsed_seconds + self.phase) % cycle
        if position >= self.move_seconds:
            return 0.0
        # 起步/刹车各 3 秒内平滑过渡，停靠期间速度保持 0
        ramp = 1.0
        if self.move_seconds > 6:
            ramp = min(1.0, position / 3.0, (self.move_seconds - position) / 3.0)
        return self.base_kmh * max(0.0, ramp)


def load_route(path: Path) -> list[tuple[float, float]]:
    if not path.is_file():
        raise ConfigError(f"路线文件不存在：{path}")
    try:
        raw = json.loads(path.read_text(encoding="utf-8"))
    except json.JSONDecodeError as exc:
        raise ConfigError(f"路线文件不是合法 JSON（{path}）：{exc}") from exc
    points_raw = raw.get("points") if isinstance(raw, dict) else raw
    if not isinstance(points_raw, list):
        raise ConfigError(f"路线文件格式错误（{path}）：需要 [lng, lat] 数组或 {{\"points\": [...]}}")
    points: list[tuple[float, float]] = []
    for index, item in enumerate(points_raw):
        if (
            not isinstance(item, (list, tuple))
            or len(item) != 2
            or not all(isinstance(v, (int, float)) and not isinstance(v, bool) for v in item)
        ):
            raise ConfigError(f"路线文件（{path}）第 {index + 1} 个点不是 [lng, lat] 数字对")
        lng, lat = float(item[0]), float(item[1])
        if not -180.0 <= lng <= 180.0 or not -90.0 <= lat <= 90.0:
            raise ConfigError(f"路线文件（{path}）第 {index + 1} 个点经纬度越界：{item}")
        points.append((lng, lat))
    if len(points) < 2:
        raise ConfigError(f"路线文件（{path}）至少需要 2 个坐标点")
    return points
