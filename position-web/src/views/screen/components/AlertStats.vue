<template>
  <div ref="chartRef" class="panel chart-wrap">
    <div class="panel-header">
      <span class="panel-title">告警统计</span>
      <span class="panel-sub">近 7 日</span>
    </div>
    <div class="panel-body chart-body"></div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref, watch } from 'vue'
import echarts from '@/utils/echarts'

interface AlertItem {
  name: string
  value: number
  color: string
}

const props = defineProps<{ alerts: AlertItem[] }>()

const chartRef = ref<HTMLDivElement>()
let chart: echarts.ECharts | null = null

const optionOf = (data: AlertItem[]) => ({
  tooltip: {
    trigger: 'axis',
    axisPointer: { type: 'shadow' },
    backgroundColor: 'rgba(8, 28, 54, 0.95)',
    borderColor: 'rgba(56, 189, 248, 0.35)',
    textStyle: { color: '#cfe6ff', fontSize: 12 }
  },
  grid: { top: 12, right: 12, bottom: 28, left: 36, containLabel: true },
  xAxis: {
    type: 'category',
    data: data.map(d => d.name),
    axisLine: { lineStyle: { color: 'rgba(56, 189, 248, 0.3)' } },
    axisTick: { show: false },
    axisLabel: { color: '#9fd0ff', fontSize: 11, interval: 0 }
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
      type: 'bar',
      barWidth: 18,
      barGap: '10%',
      data: data.map(d => ({
        value: d.value,
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: d.color },
            { offset: 1, color: `${d.color}33` }
          ]),
          borderRadius: [4, 4, 0, 0],
          shadowColor: d.color,
          shadowBlur: 6
        }
      }))
    }
  ]
})

onMounted(() => {
  if (!chartRef.value) return
  const body = chartRef.value.querySelector('.chart-body') as HTMLElement
  chart = echarts.init(body)
  chart.setOption(optionOf(props.alerts))
  const onResize = () => chart?.resize()
  window.addEventListener('resize', onResize)
  onBeforeUnmount(() => {
    window.removeEventListener('resize', onResize)
    chart?.dispose()
    chart = null
  })
})

watch(() => props.alerts, val => chart?.setOption(optionOf(val)), { deep: true })
</script>

<style scoped>
.chart-wrap { flex: 1 1 0; min-height: 0; }
.chart-body { min-height: 0; }
</style>
