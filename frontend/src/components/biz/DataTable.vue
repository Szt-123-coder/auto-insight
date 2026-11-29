<script setup lang="ts">
/**
 * 轻量数据表格：列由数据推断，数值列右对齐并千分位格式化，支持点击表头排序。
 */
import { computed, ref } from 'vue'
import type { Row } from '@/api/types'
import { formatNumber } from '@/utils/format'

const props = withDefaults(defineProps<{ columns: string[]; rows: Row[]; maxHeight?: string }>(), {
  maxHeight: '420px',
})

const sortKey = ref<string>()
const sortAsc = ref(true)

const numericCols = computed(
  () =>
    new Set(
      props.columns.filter(
        (c) =>
          props.rows.length && props.rows.every((r) => r[c] === null || typeof r[c] === 'number'),
      ),
    ),
)

const sorted = computed(() => {
  if (!sortKey.value) return props.rows
  const k = sortKey.value
  const dir = sortAsc.value ? 1 : -1
  return [...props.rows].sort((a, b) => {
    const x = a[k]
    const y = b[k]
    if (typeof x === 'number' && typeof y === 'number') return (x - y) * dir
    return String(x ?? '').localeCompare(String(y ?? ''), 'zh-CN') * dir
  })
})

function toggleSort(col: string) {
  if (sortKey.value === col) sortAsc.value = !sortAsc.value
  else {
    sortKey.value = col
    sortAsc.value = false
  }
}
</script>

<template>
  <div class="data-table" :style="{ maxHeight }">
    <table>
      <thead>
        <tr>
          <th
            v-for="c in columns"
            :key="c"
            :class="{ num: numericCols.has(c) }"
            @click="toggleSort(c)"
          >
            {{ c }}
            <span v-if="sortKey === c" class="arrow">{{ sortAsc ? '↑' : '↓' }}</span>
          </th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(r, i) in sorted" :key="i">
          <td v-for="c in columns" :key="c" :class="{ num: numericCols.has(c) }">
            {{ numericCols.has(c) ? formatNumber(r[c], 2) : (r[c] ?? '-') }}
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<style scoped>
.data-table {
  overflow: auto;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
}
table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}
th,
td {
  padding: 8px 12px;
  text-align: left;
  border-bottom: 1px solid var(--color-border);
  white-space: nowrap;
}
th {
  position: sticky;
  top: 0;
  background: var(--color-surface-muted);
  font-weight: 600;
  cursor: pointer;
  user-select: none;
}
.num {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
.arrow {
  color: var(--color-primary);
}
tbody tr:hover {
  background: var(--color-surface-muted);
}
</style>
