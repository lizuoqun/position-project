"""M1 联调辅助脚本：订阅 `device/+/location` 查看模拟器发布的报文。

用法：
    python tools/subscribe.py --count 5
    python tools/subscribe.py --host 127.0.0.1 --port 1883 --topic "device/+/location"
"""

from __future__ import annotations

import argparse
import json
import sys
import threading
import time

import paho.mqtt.client as mqtt
from paho.mqtt.enums import CallbackAPIVersion


def main() -> int:
    parser = argparse.ArgumentParser(description="订阅模拟器发布的 MQTT 位置报文")
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=1883)
    parser.add_argument("--topic", default="device/+/location")
    parser.add_argument("--username", default="")
    parser.add_argument("--password", default="")
    parser.add_argument("--count", type=int, default=0, help="收到 N 条后退出，0 表示持续订阅")
    parser.add_argument("--timeout", type=float, default=0.0, help="最长运行秒数，0 表示不限")
    args = parser.parse_args()

    received = 0
    done = threading.Event()
    lock = threading.Lock()
    connected = threading.Event()

    def on_connect(client, userdata, flags, reason_code, properties):
        if reason_code.is_failure:
            print(f"[sub] 连接失败：{reason_code}（{reason_code.value}）", flush=True)
            done.set()
            return
        connected.set()
        client.subscribe(args.topic, qos=1)
        print(f"[sub] 已连接 {args.host}:{args.port}，订阅 {args.topic}", flush=True)

    def on_message(client, userdata, msg):
        nonlocal received
        with lock:
            received += 1
            index = received
        try:
            payload = json.loads(msg.payload.decode("utf-8"))
            summary = (
                f"deviceNo={payload.get('deviceNo')} lng={payload.get('lng')} "
                f"lat={payload.get('lat')} speed={payload.get('speed')} "
                f"direction={payload.get('direction')} battery={payload.get('battery')} "
                f"ts={payload.get('timestamp')}"
            )
        except Exception:  # noqa: BLE001 - 非 JSON 报文直接展示原文
            summary = msg.payload.decode("utf-8", errors="replace")
            payload = None
        print(f"[sub #{index}] topic={msg.topic} qos={msg.qos} {summary}", flush=True)
        if payload is not None and args.count and index >= args.count:
            done.set()

    client = mqtt.Client(CallbackAPIVersion.VERSION2, client_id=f"sim-sub-{int(time.time())}")
    if args.username:
        client.username_pw_set(args.username, args.password)
    client.on_connect = on_connect
    client.on_message = on_message
    client.reconnect_delay_set(min_delay=1, max_delay=10)
    try:
        client.connect_async(args.host, args.port, keepalive=30)
        client.loop_start()
    except Exception as exc:  # noqa: BLE001
        print(f"[sub] 连接异常：{exc}", flush=True)
        return 2

    deadline = time.monotonic() + args.timeout if args.timeout > 0 else None
    try:
        while not done.wait(timeout=0.2):
            if deadline is not None and time.monotonic() >= deadline:
                print(
                    f"[sub] 已达到等待时长 {args.timeout:g}s，共收到 {received} 条",
                    flush=True,
                )
                break
    except KeyboardInterrupt:
        print(f"\n[sub] 手动停止，共收到 {received} 条", flush=True)
    finally:
        client.disconnect()
        client.loop_stop()
    if not connected.is_set():
        print("[sub] 未能连接到 broker", flush=True)
        return 1
    print(f"[sub] 结束，共收到 {received} 条消息", flush=True)
    return 0


if __name__ == "__main__":
    sys.exit(main())
