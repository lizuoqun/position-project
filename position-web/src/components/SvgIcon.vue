<template>
  <!-- 图标内容来自本地 src/assets/icons 的静态 svg，可信内容 -->
  <!-- eslint-disable vue/no-v-html -->
  <span
    class="inline-block shrink-0 align-middle leading-none [&_svg]:block [&_svg]:h-full [&_svg]:w-full"
    :style="{ width: iconSize, height: iconSize }"
    v-html="svgContent"
  />
  <!-- eslint-enable vue/no-v-html -->
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { loadIcon } from '@/assets/icons'

const props = defineProps({
  // svg 文件名（不含扩展名），对应 src/assets/icons/name.svg
  name: { type: [String], required: true },
  // 图标尺寸，数字按 px 处理，也可直接传 '1.25rem' 这类字符串
  size: { type: [Number, String], default: 16 }
})

const iconSize = computed(() => (typeof props.size === 'number' ? `${props.size}px` : props.size))

// 图标按需加载，首帧为空（容器尺寸已占位，不影响布局）
const svgContent = ref('')

const syncIcon = async (name: string) => {
  if (!name) {
    svgContent.value = ''
    return
  }
  const svg = await loadIcon(name)
  if (!svg) {
    console.warn(`[SvgIcon] 未找到图标: src/assets/icons/${name}.svg`)
  }
  // 异步返回时组件可能已切换到别的图标，只回填仍是当前 name 的内容
  if (props.name === name) svgContent.value = svg
}

watch(() => props.name, syncIcon, { immediate: true })
</script>
