<template>
  <div ref="chartRef" class="panel chart-wrap">
    <div class="panel-header">
      <span class="panel-title">设备状态分布</span>
      <span class="panel-sub">共 {{ total.toLocaleString() }} 台</span>
    </div>
    <div class="panel-body chart-body"></div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onBeforeUnmount, ref, watch } from 'vue'
import echarts from '@/utils/echarts'

interface StatusItem {
  name: string
  value: number
  color: string
}

const props = defineProps<{ stats: StatusItem[] }>()

const chartRef = ref<HTMLDivElement>()
let chart: echarts.ECharts | null = null

const total = computed(() => props.stats.reduce((s, d) => s + d.value, 0))

const optionOf = (data: StatusItem[]) => ({
  tooltip: {
    trigger: 'item',
    backgroundColor: 'rgba(8, 28, 54, 0.95)',
    borderColor: 'rgba(56, 189, 248, 0.35)',
    textStyle: { color: '#cfe6ff', fontSize: 12 },
    formatter: (p: { name: string; value: number; percent: number }) =>
      `${p.name}: ${p.value} 台 (${p.percent}%)`
  },
  legend: {
    orient: 'horizontal',
    bottom: 4,
    itemWidth: 10,
    itemHeight: 10,
    itemGap: 14,
    textStyle: { color: '#9fd0ff', fontSize: 11 },
    data: data.map(d => d.name)
  },
  graphic: [
    {
      type: 'text',
      left: 'center',
      top: '42%',
      style: {
        text: total.value.toLocaleString(),
        fill: '#7dd3fc',
        fontSize: 22,
        fontWeight: 700,
        fontFamily: 'DIN Alternate, Impact, sans-serif',
        textAlign: 'center',
        shadowColor: 'rgba(56, 189, 248, 0.5)',
        shadowBlur: 8
      }
    },
    {
      type: 'text',
      left: 'center',
      top: '56%',
      style: {
        text: '设备总数',
        fill: '#5b8fc4',
        fontSize: 11,
        textAlign: 'center'
      }
    }
  ],
  series: [
    {
      type: 'pie',
      radius: ['55%', '75%'],
      center: ['50%', '46%'],
      avoidLabelOverlap: true,
      itemStyle: { borderColor: '#06111f', borderWidth: 2 },
      label: { show: false },
      labelLine: { show: false },
      data: data.map(d => ({
        name: d.name,
        value: d.value,
        itemStyle: {
          color: d.color,
          shadowColor: d.color,
          shadowBlur: 4
        }
      }))
    }
  ]
})

onMounted(() => {
  if (!chartRef.value) return
  const body = chartRef.value.querySelector('.chart-body') as HTMLElement
  chart = echarts.init(body)
  chart.setOption(optionOf(props.stats))
  const onResize = () => chart?.resize()
  window.addEventListener('resize', onResize)
  onBeforeUnmount(() => {
    window.removeEventListener('resize', onResize)
    chart?.dispose()
    chart = null
  })
})

watch(() => props.stats, val => chart?.setOption(optionOf(val)), { deep: true })
watch(total, () => {
  chart?.setOption({
    graphic: [
      { type: 'text', style: { text: total.value.toLocaleString() } }
    ]
  })
})
</script>

<style scoped>
.chart-wrap { flex: 1 1 0; min-height: 0; }
.chart-body { min-height: 0; }
</style>
