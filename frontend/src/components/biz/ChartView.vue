<script setup lang="ts">
/**
 * 通用图表组件：传入"表格数据 + 字段映射"即可渲染，调用方不需要写 ECharts option。
 * AI 查数结果和经营看板共用这一个组件。
 *
 * - 实例在 onMounted 创建、onBeforeUnmount 销毁，避免路由切换后内存泄漏
 * - ResizeObserver 监听容器尺寸（侧栏折叠、移动端旋转屏幕都能自适应），比 window.resize 更准确
 * - 暗色模式下自动切换文字颜色
 */
import { computed, onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue'
import echarts, { type EChartsCoreOption } from './echarts'
import type { ChartType, Row } from '@/api/types'

const props = withDefaults(
  defineProps<{
    type: Exclude<ChartType, 'table'>
    rows: Row[]
    xField: string
    yFields: string[]
    /** y 字段的显示名，默认用字段名 */
    labels?: Record<string, string>
    height?: string
    stack?: boolean
    /** 第二个及之后的 y 字段放到右侧 y 轴（量级差异大时，如"销量"与"销售额"） */
    dualAxis?: boolean
  }>(),
  { height: '320px' },
)

const el = ref<HTMLDivElement>()
// 用 shallowRef：ECharts 实例内部结构复杂，深度响应式代理既没必要又影响性能
const chart = shallowRef<echarts.ECharts>()
let observer: ResizeObserver | undefined

const dark = window.matchMedia?.('(prefers-color-scheme: dark)').matches
const textColor = dark ? '#9ca3af' : '#6b7280'
const palette = [
  '#2563eb',
  '#16a34a',
  '#f59e0b',
  '#ef4444',
  '#8b5cf6',
  '#06b6d4',
  '#ec4899',
  '#84cc16',
]

const option = computed<EChartsCoreOption>(() => {
  const { type, rows, xField, yFields, labels = {} } = props
  const name = (f: string) => labels[f] ?? f
  const base = {
    color: palette,
    textStyle: { color: textColor },
    tooltip: { trigger: type === 'pie' ? 'item' : 'axis' },
    legend: { bottom: 0, textStyle: { color: textColor }, type: 'scroll' },
  }

  if (type === 'pie') {
    const y = yFields[0]
    return {
      ...base,
      series: [
        {
          type: 'pie',
          radius: ['40%', '68%'],
          center: ['50%', '46%'],
          itemStyle: { borderRadius: 6, borderColor: dark ? '#161c26' : '#fff', borderWidth: 2 },
          label: { color: textColor, formatter: '{b}\n{d}%' },
          data: rows.map((r) => ({ name: String(r[xField]), value: Number(r[y]) })),
        },
      ],
    }
  }

  const yAxis =
    props.dualAxis && yFields.length > 1
      ? [
          { type: 'value', name: name(yFields[0]) },
          { type: 'value', name: name(yFields[1]), splitLine: { show: false } },
        ]
      : [{ type: 'value' }]

  return {
    ...base,
    grid: { left: 8, right: 8, top: 32, bottom: 32, containLabel: true },
    xAxis: {
      type: 'category',
      data: rows.map((r) => String(r[xField])),
      axisLabel: { color: textColor, hideOverlap: true },
    },
    yAxis: yAxis.map((a) => ({
      ...a,
      axisLabel: { color: textColor },
      nameTextStyle: { color: textColor },
    })),
    series: yFields.map((f, i) => ({
      name: name(f),
      type,
      smooth: type === 'line',
      stack: props.stack ? 'total' : undefined,
      yAxisIndex: props.dualAxis && i > 0 ? 1 : 0,
      barMaxWidth: 36,
      areaStyle: type === 'line' && yFields.length === 1 ? { opacity: 0.08 } : undefined,
      data: rows.map((r) => Number(r[f])),
    })),
  }
})

onMounted(() => {
  chart.value = echarts.init(el.value!)
  chart.value.setOption(option.value)
  observer = new ResizeObserver(() => chart.value?.resize())
  observer.observe(el.value!)
})

// notMerge: 图表类型切换时（柱状 → 饼图）必须整体替换，否则旧的坐标轴会残留
watch(option, (opt) => chart.value?.setOption(opt, { notMerge: true }))

onBeforeUnmount(() => {
  observer?.disconnect()
  chart.value?.dispose()
})
</script>

<template>
  <div ref="el" class="chart-view" :style="{ height }" />
</template>

<style scoped>
.chart-view {
  width: 100%;
}
</style>
