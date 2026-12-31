"""独立 MQTT 位置上报模拟器入口。

用法：
    python main.py --config config.json
    python main.py --config config.json --count 2 --interval 1 --duration 30
"""

from __future__ import annotations

import sys

from simulator.runner import main

if __name__ == "__main__":
    sys.exit(main())
