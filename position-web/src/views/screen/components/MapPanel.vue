<template>
  <section class="map-panel">
    <!-- 网格背景 -->
    <div class="grid-bg"></div>

    <!-- 扫描圆环 -->
    <div class="ring ring-1"></div>
    <div class="ring ring-2"></div>
    <div class="ring ring-3"></div>

    <!-- 中心十字准星 -->
    <div class="crosshair">
      <span class="ch-h"></span>
      <span class="ch-v"></span>
    </div>

    <!-- 中心图标 -->
    <div class="map-center">
      <svg viewBox="0 0 64 64" width="64" height="64" fill="none">
        <defs>
          <radialGradient id="pinGlow" cx="50%" cy="50%" r="50%">
            <stop offset="0%" stop-color="#38bdf8" stop-opacity="0.8" />
            <stop offset="100%" stop-color="#38bdf8" stop-opacity="0" />
          </radialGradient>
        </defs>
        <circle cx="32" cy="32" r="28" fill="url(#pinGlow)" />
        <path
          d="M32 8 C22 8 14 16 14 26 C14 40 32 56 32 56 C32 56 50 40 50 26 C50 16 42 8 32 8 Z"
          stroke="#38bdf8"
          stroke-width="2"
          fill="rgba(56,189,248,0.15)"
        />
        <circle cx="32" cy="26" r="6" fill="#38bdf8" />
      </svg>
    </div>

    <!-- 角标信息 -->
    <div class="corner-info top-left">
      <div class="ci-label">经度</div>
      <div class="ci-value">121.4737°E</div>
    </div>
    <div class="corner-info top-right">
      <div class="ci-label">纬度</div>
      <div class="ci-value">31.2304°N</div>
    </div>
    <div class="corner-info bottom-left">
      <div class="ci-label">在线设备</div>
      <div class="ci-value highlight">1,042</div>
    </div>
    <div class="corner-info bottom-right">
      <div class="ci-label">覆盖区域</div>
      <div class="ci-value">6 大区 · 32 省市</div>
    </div>

    <!-- 浮动点（模拟设备位置） -->
    <div
      v-for="dot in dots"
      :key="dot.id"
      class="float-dot"
      :style="{ left: dot.x + '%', top: dot.y + '%', '--dot-color': dot.color }"
    ></div>

    <!-- 四角装饰 -->
    <div class="corner corner-tl"></div>
    <div class="corner corner-tr"></div>
    <div class="corner corner-bl"></div>
    <div class="corner corner-br"></div>
  </section>
</template>

<script setup lang="ts">
// 模拟设备浮动点
const dots = [
  { id: 1, x: 22, y: 35, color: '#67c23a' },
  { id: 2, x: 38, y: 52, color: '#38bdf8' },
  { id: 3, x: 55, y: 30, color: '#38bdf8' },
  { id: 4, x: 68, y: 62, color: '#f56c6c' },
  { id: 5, x: 45, y: 72, color: '#67c23a' },
  { id: 6, x: 75, y: 25, color: '#38bdf8' },
  { id: 7, x: 18, y: 60, color: '#e6a23c' },
  { id: 8, x: 60, y: 45, color: '#38bdf8' },
  { id: 9, x: 32, y: 22, color: '#67c23a' },
  { id: 10, x: 82, y: 55, color: '#38bdf8' }
]
</script>

<style scoped>
.map-panel {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: radial-gradient(ellipse at center, rgba(9, 40, 72, 0.6) 0%, rgba(6, 25, 50, 0.8) 80%);
  border-radius: 2px;
  border: 1px solid rgba(56, 189, 248, 0.2);
}

/* 网格 */
.grid-bg {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(rgba(56, 189, 248, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(56, 189, 248, 0.06) 1px, transparent 1px);
  background-size: 40px 40px;
  pointer-events: none;
}

/* 扫描圆环 */
.ring {
  position: absolute;
  top: 50%;
  left: 50%;
  border: 1px dashed rgba(56, 189, 248, 0.2);
  border-radius: 50%;
  transform: translate(-50%, -50%);
  pointer-events: none;
}
.ring-1 {
  width: 200px;
  height: 200px;
  animation: ring-rotate 25s linear infinite;
}
.ring-2 {
  width: 340px;
  height: 340px;
  animation: ring-rotate 40s linear infinite reverse;
  border-style: dotted;
}
.ring-3 {
  width: 480px;
  height: 480px;
  animation: ring-rotate 60s linear infinite;
}

@keyframes ring-rotate {
  from {
    transform: translate(-50%, -50%) rotate(0deg);
  }
  to {
    transform: translate(-50%, -50%) rotate(360deg);
  }
}

/* 十字准星 */
.crosshair {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  pointer-events: none;
}
.crosshair .ch-h {
  position: absolute;
  top: 50%;
  left: -50vw;
  right: -50vw;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(56, 189, 248, 0.3), transparent);
}
.crosshair .ch-v {
  position: absolute;
  left: 50%;
  top: -50vh;
  bottom: -50vh;
  width: 1px;
  background: linear-gradient(180deg, transparent, rgba(56, 189, 248, 0.3), transparent);
}

/* 中心图标 */
.map-center {
  position: relative;
  z-index: 2;
  filter: drop-shadow(0 0 20px rgba(56, 189, 248, 0.6));
  animation: center-pulse 3s ease-in-out infinite;
}
@keyframes center-pulse {
  0%,
  100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.05);
  }
}

/* 浮动点 */
.float-dot {
  position: absolute;
  width: 8px;
  height: 8px;
  background: var(--dot-color);
  border-radius: 50%;
  box-shadow:
    0 0 10px var(--dot-color),
    0 0 20px var(--dot-color);
  animation: dot-pulse 2s ease-in-out infinite;
}
.float-dot::after {
  content: '';
  position: absolute;
  inset: -4px;
  border-radius: 50%;
  border: 1px solid var(--dot-color);
  opacity: 0.4;
  animation: dot-ring 2s ease-out infinite;
}
@keyframes dot-pulse {
  0%,
  100% {
    transform: scale(1);
    opacity: 1;
  }
  50% {
    transform: scale(1.3);
    opacity: 0.7;
  }
}
@keyframes dot-ring {
  0% {
    transform: scale(0.5);
    opacity: 0.8;
  }
  100% {
    transform: scale(2);
    opacity: 0;
  }
}

/* 角标信息 */
.corner-info {
  position: absolute;
  z-index: 3;
  padding: 6px 10px;
  background: rgba(6, 25, 50, 0.75);
  border: 1px solid rgba(56, 189, 248, 0.25);
  border-radius: 2px;
  backdrop-filter: blur(4px);
}
.corner-info .ci-label {
  font-size: 10px;
  color: #5b8fc4;
  letter-spacing: 0.08em;
}
.corner-info .ci-value {
  font-size: 14px;
  color: #bfe3ff;
  font-family: 'Consolas', monospace;
  font-weight: 600;
  margin-top: 2px;
}
.corner-info .ci-value.highlight {
  color: #7dd3fc;
  font-size: 18px;
  font-family: 'DIN Alternate', 'Impact', sans-serif;
  text-shadow: 0 0 12px rgba(56, 189, 248, 0.6);
}
.top-left {
  top: 16px;
  left: 16px;
}
.top-right {
  top: 16px;
  right: 16px;
  text-align: right;
}
.bottom-left {
  bottom: 16px;
  left: 16px;
}
.bottom-right {
  bottom: 16px;
  right: 16px;
  text-align: right;
}

/* 四角装饰 */
.corner {
  position: absolute;
  width: 20px;
  height: 20px;
  border-color: #38bdf8;
  border-style: solid;
  pointer-events: none;
  z-index: 3;
}
.corner-tl {
  top: 6px;
  left: 6px;
  border-width: 2px 0 0 2px;
}
.corner-tr {
  top: 6px;
  right: 6px;
  border-width: 2px 2px 0 0;
}
.corner-bl {
  bottom: 6px;
  left: 6px;
  border-width: 0 0 2px 2px;
}
.corner-br {
  bottom: 6px;
  right: 6px;
  border-width: 0 2px 2px 0;
}
</style>
