<template>
  <div ref="chartRef" class="panel chart-wrap">
    <div class="panel-header">
      <span class="panel-title">区域分布</span>
      <span class="panel-sub">TOP 6</span>
    </div>
    <div class="panel-body chart-body"></div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref, watch } from 'vue'
import echarts from '@/utils/echarts'

interface RegionItem {
  name: string
  value: number
}

const props = defineProps<{ regions: RegionItem[] }>()

const chartRef = ref<HTMLDivElement>()
let chart: echarts.ECharts | null = null

const optionOf = (data: RegionItem[]) => ({
  tooltip: {
    trigger: 'axis',
    axisPointer: { type: 'shadow' },
    backgroundColor: 'rgba(8, 28, 54, 0.95)',
    borderColor: 'rgba(56, 189, 248, 0.35)',
    textStyle: { color: '#cfe6ff', fontSize: 12 }
  },
  grid: { top: 4, right: 28, bottom: 4, left: 56, containLabel: true },
  xAxis: {
    type: 'value',
    splitLine: { lineStyle: { color: 'rgba(56, 189, 248, 0.08)', type: 'dashed' } },
    axisLabel: { color: '#5b8fc4', fontSize: 10 },
    axisLine: { show: false },
    axisTick: { show: false }
  },
  yAxis: {
    type: 'category',
    inverse: true,
    data: data.map(d => d.name),
    axisLine: { lineStyle: { color: 'rgba(56, 189, 248, 0.3)' } },
    axisTick: { show: false },
    axisLabel: { color: '#bfe3ff', fontSize: 12 }
  },
  series: [
    {
      type: 'bar',
      barWidth: 14,
      label: {
        show: true,
        position: 'right',
        color: '#9fd0ff',
        fontSize: 11,
        fontFamily: 'Consolas, monospace'
      },
      data: data.map((d, i) => {
        const colors = [
          ['#0ea5e9', '#38bdf8'],
          ['#0284c7', '#38bdf8'],
          ['#0369a1', '#0ea5e9'],
          ['#075985', '#0369a1'],
          ['#0c4a6e', '#075985'],
          ['#164e63', '#0c4a6e']
        ]
        const [c1, c2] = colors[i] ?? colors[colors.length - 1]
        return {
          value: d.value,
          itemStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
              { offset: 0, color: c1 },
              { offset: 1, color: c2 }
            ]),
            borderRadius: [0, 3, 3, 0],
            shadowColor: 'rgba(56, 189, 248, 0.3)',
            shadowBlur: 4
          }
        }
      })
    }
  ]
})

onMounted(() => {
  if (!chartRef.value) return
  const body = chartRef.value.querySelector('.chart-body') as HTMLElement
  chart = echarts.init(body)
  chart.setOption(optionOf(props.regions))
  const onResize = () => chart?.resize()
  window.addEventListener('resize', onResize)
  onBeforeUnmount(() => {
    window.removeEventListener('resize', onResize)
    chart?.dispose()
    chart = null
  })
})

watch(() => props.regions, val => chart?.setOption(optionOf(val)), { deep: true })
</script>

<style scoped>
.chart-wrap { flex: 1 1 0; min-height: 0; }
.chart-body { min-height: 0; }
</style>
