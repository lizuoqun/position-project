<template>
  <div ref="chartRef" class="panel chart-wrap">
    <div class="panel-header">
      <span class="panel-title">在线趋势</span>
      <span class="panel-sub">最近 24 小时</span>
    </div>
    <div class="panel-body chart-body"></div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref, watch } from 'vue'
import echarts from '@/utils/echarts'

interface TrendPoint {
  time: string
  value: number
}

const props = defineProps<{ trend: TrendPoint[] }>()

const chartRef = ref<HTMLDivElement>()
let chart: echarts.ECharts | null = null

const optionOf = (data: TrendPoint[]) => ({
  tooltip: {
    trigger: 'axis',
    backgroundColor: 'rgba(8, 28, 54, 0.95)',
    borderColor: 'rgba(56, 189, 248, 0.35)',
    textStyle: { color: '#cfe6ff', fontSize: 12 },
    formatter: (params: Array<{ axisValue: string; value: number }>) => {
      const p = params[0]
      return `${p.axisValue}<br/><span style="color:#38bdf8">●</span> 在线数: <b>${p.value}</b> 台`
    }
  },
  grid: { top: 8, right: 12, bottom: 22, left: 40, containLabel: true },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: data.map(d => d.time),
    axisLine: { lineStyle: { color: 'rgba(56, 189, 248, 0.3)' } },
    axisTick: { show: false },
    axisLabel: { color: '#5b8fc4', fontSize: 10, interval: 3 }
  },
  yAxis: {
    type: 'value',
    splitLine: { lineStyle: { color: 'rgba(56, 189, 248, 0.08)', type: 'dashed' } },
    axisLabel: { color: '#5b8fc4', fontSize: 10 },
    axisLine: { show: false },
    axisTick: { show: false }
  },
  series: [
    {
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 5,
      showSymbol: false,
      emphasis: { focus: 'series', scale: 2 },
      lineStyle: { color: '#38bdf8', width: 2, shadowColor: 'rgba(56, 189, 248, 0.6)', shadowBlur: 8 },
      itemStyle: { color: '#38bdf8' },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(56, 189, 248, 0.5)' },
          { offset: 0.5, color: 'rgba(56, 189, 248, 0.15)' },
          { offset: 1, color: 'rgba(56, 189, 248, 0)' }
        ])
      },
      data: data.map(d => d.value)
    }
  ]
})

onMounted(() => {
  if (!chartRef.value) return
  const body = chartRef.value.querySelector('.chart-body') as HTMLElement
  chart = echarts.init(body)
  chart.setOption(optionOf(props.trend))
  const onResize = () => chart?.resize()
  window.addEventListener('resize', onResize)
  onBeforeUnmount(() => {
    window.removeEventListener('resize', onResize)
    chart?.dispose()
    chart = null
  })
})

watch(() => props.trend, val => chart?.setOption(optionOf(val)), { deep: true })
</script>

<style scoped>
.chart-wrap {
  flex: 1 1 0;
  min-height: 0;
}
.chart-body {
  min-height: 0;
}
</style>
