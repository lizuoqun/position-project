"""单台设备的 MQTT 发布客户端封装（断线自动重连、连接状态感知）。"""

from __future__ import annotations

import logging
import ssl
import threading

import paho.mqtt.client as mqtt
from paho.mqtt.enums import CallbackAPIVersion

from .config import BrokerConfig

logger = logging.getLogger("simulator.publisher")


class DevicePublisher:
    """每台模拟设备对应一个 MQTT 客户端，客户端 ID 带设备编号。"""

    def __init__(self, device_no: str, broker: BrokerConfig) -> None:
        self.device_no = device_no
        self.broker = broker
        suffix = f"{id(self) & 0xFFFF:04x}"
        self._client = mqtt.Client(
            CallbackAPIVersion.VERSION2,
            client_id=f"{broker.client_id_prefix}-{device_no}-{suffix}",
            protocol=mqtt.MQTTv311,
            clean_session=True,
        )
        if broker.username:
            self._client.username_pw_set(broker.username, broker.password)
        if broker.tls:
            self._client.tls_set(cert_reqs=ssl.CERT_REQUIRED)
        self._client.reconnect_delay_set(min_delay=1, max_delay=30)
        self._client.on_connect = self._on_connect
        self._client.on_disconnect = self._on_disconnect
        self._client.on_publish = self._on_publish
        self._connected = threading.Event()
        self._stopped = False

    def start(self) -> None:
        self._client.connect_async(self.broker.host, self.broker.port, keepalive=self.broker.keepalive)
        self._client.loop_start()

    def stop(self) -> None:
        self._stopped = True
        try:
            self._client.disconnect()
        except Exception:  # noqa: BLE001 - 断开时忽略底层异常
            pass
        try:
            self._client.loop_stop()
        except Exception:  # noqa: BLE001
            pass

    def is_connected(self) -> bool:
        return self._connected.is_set()

    def wait_connected(self, timeout: float, stop_event: threading.Event) -> bool:
        waited = 0.0
        step = 0.2
        while waited < timeout and not stop_event.is_set():
            if self._connected.wait(step):
                return True
            waited += step
        return self._connected.is_set()

    def publish(self, topic: str, payload: bytes) -> bool:
        if not self._connected.is_set():
            return False
        try:
            info = self._client.publish(topic, payload, qos=self.broker.qos)
            if info.rc != mqtt.MQTT_ERR_SUCCESS:
                return False
            info.wait_for_publish(timeout=5.0)
            return info.is_published()
        except Exception:  # noqa: BLE001 - 发布异常由调用方计数
            return False

    def _on_connect(
        self,
        client: mqtt.Client,
        userdata: object,
        flags: mqtt.ConnectFlags,
        reason_code: mqtt.ReasonCode,
        properties: mqtt.Properties | None,
    ) -> None:
        if reason_code.is_failure:
            logger.error(
                "[%s] 连接 broker 失败：%s（%s）", self.device_no, reason_code, reason_code.value
            )
            self._connected.clear()
            return
        self._connected.set()
        logger.info("[%s] 已连接 broker %s:%s", self.device_no, self.broker.host, self.broker.port)

    def _on_disconnect(
        self,
        client: mqtt.Client,
        userdata: object,
        disconnect_flags: mqtt.DisconnectFlags,
        reason_code: mqtt.ReasonCode,
        properties: mqtt.Properties | None,
    ) -> None:
        was_connected = self._connected.is_set()
        self._connected.clear()
        if not self._stopped and was_connected:
            logger.warning(
                "[%s] 与 broker 连接断开：%s，将自动重连", self.device_no, reason_code
            )

    def _on_publish(
        self,
        client: mqtt.Client,
        userdata: object,
        mid: int,
        reason_code: mqtt.ReasonCode,
        properties: mqtt.Properties | None,
    ) -> None:
        if reason_code.is_failure:
            logger.warning("[%s] 消息发布确认失败：%s", self.device_no, reason_code)
