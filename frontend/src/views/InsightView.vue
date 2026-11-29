<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { insightApi } from '@/api'
import type { ChartType, QueryLog } from '@/api/types'
import { useRequest } from '@/composables/useRequest'
import {
  UiButton,
  UiCard,
  UiEmpty,
  UiSegmented,
  UiSkeleton,
  UiTag,
  UiTextarea,
  toast,
} from '@/components/ui'
import ChartView from '@/components/biz/ChartView.vue'
import DataTable from '@/components/biz/DataTable.vue'
import { formatTime } from '@/utils/format'

const question = ref('')
const suggestions = ref<string[]>([])
const history = ref<QueryLog[]>([])
const { data: result, loading, run } = useRequest(insightApi.query)

// 用户可以手动切换图表类型，默认使用 AI 推荐的类型
const chartType = ref<ChartType>('table')
const chartOptions = [
  { label: '折线', value: 'line' as ChartType },
  { label: '柱状', value: 'bar' as ChartType },
  { label: '饼图', value: 'pie' as ChartType },
  { label: '表格', value: 'table' as ChartType },
]
const canChart = computed(
  () => !!result.value?.chart.xField && result.value.chart.yFields.length > 0,
)

async function ask(q = question.value) {
  const text = q.trim()
  if (!text) return
  question.value = text
  const r = await run(text)
  if (r) {
    chartType.value = r.chart.type
    loadHistory()
  }
}

async function loadHistory() {
  history.value = await insightApi.history()
}

async function copySql() {
  if (!result.value) return
  await navigator.clipboard.writeText(result.value.sql)
  toast.success('SQL 已复制')
}

onMounted(async () => {
  suggestions.value = await insightApi.suggestions()
  loadHistory()
})
</script>

<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h1 class="page-title">智能查数</h1>
        <p class="page-desc">用自然语言提问，AI 自动生成 SQL、执行查询并推荐图表</p>
      </div>
    </div>

    <UiCard>
      <div class="ask-box">
        <UiTextarea
          v-model="question"
          placeholder="例如：今年各大区的销量和销售额对比"
          :maxlength="300"
          @submit="ask()"
        />
        <UiButton type="primary" :loading="loading" @click="ask()">查询</UiButton>
      </div>
      <div class="suggestions">
        <UiTag v-for="s in suggestions" :key="s" clickable @click="ask(s)">{{ s }}</UiTag>
      </div>
    </UiCard>

    <div class="content">
      <div class="result">
        <UiCard v-if="loading">
          <p class="thinking">AI 正在理解问题并生成 SQL…</p>
          <UiSkeleton height="300px" />
        </UiCard>

        <template v-else-if="result">
          <UiCard :title="result.chart.title || result.question" :subtitle="result.explanation">
            <template #extra>
              <UiSegmented v-if="canChart" v-model="chartType" :options="chartOptions" />
            </template>
            <ChartView
              v-if="canChart && chartType !== 'table'"
              :type="chartType"
              :rows="result.rows"
              :x-field="result.chart.xField!"
              :y-fields="result.chart.yFields"
              height="360px"
            />
            <DataTable v-else :columns="result.columns" :rows="result.rows" />
            <div class="meta">
              <span>{{ result.rows.length }} 行</span>
              <span>耗时 {{ result.costMs }} ms</span>
              <UiTag v-if="result.fromCache" type="success">命中缓存</UiTag>
            </div>
          </UiCard>

          <UiCard title="生成的 SQL">
            <template #extra>
              <UiButton size="sm" type="text" @click="copySql">复制</UiButton>
            </template>
            <pre class="sql">{{ result.sql }}</pre>
          </UiCard>

          <UiCard v-if="canChart && chartType !== 'table'" title="数据明细">
            <DataTable :columns="result.columns" :rows="result.rows" max-height="300px" />
          </UiCard>
        </template>

        <UiCard v-else>
          <UiEmpty text="输入问题或点击上方推荐问题开始分析" />
        </UiCard>
      </div>

      <UiCard title="查询记录" class="history">
        <UiEmpty v-if="!history.length" text="暂无记录" />
        <ul v-else class="history__list">
          <li v-for="h in history" :key="h.id" @click="ask(h.question)">
            <div class="history__q">{{ h.question }}</div>
            <div class="history__meta">
              <UiTag :type="h.success ? 'success' : 'danger'">{{
                h.success ? '成功' : '失败'
              }}</UiTag>
              <span>{{ formatTime(h.createdAt) }}</span>
            </div>
          </li>
        </ul>
      </UiCard>
    </div>
  </div>
</template>

<style scoped>
.ask-box {
  display: flex;
  align-items: flex-end;
  gap: var(--space-3);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  padding: 4px 6px 6px 12px;
}
.ask-box:focus-within {
  border-color: var(--color-primary);
}
.suggestions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-top: var(--space-3);
}
.content {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 280px;
  gap: var(--space-4);
  margin-top: var(--space-4);
  align-items: start;
}
.result {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.thinking {
  margin: 0 0 12px;
  color: var(--color-text-secondary);
}
.meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin-top: var(--space-3);
  font-size: 12px;
  color: var(--color-text-secondary);
}
.sql {
  margin: 0;
  padding: 12px;
  background: var(--color-surface-muted);
  border-radius: var(--radius-sm);
  white-space: pre-wrap;
  word-break: break-all;
  font-size: 13px;
}
.history__list {
  list-style: none;
  margin: 0;
  padding: 0;
}
.history__list li {
  padding: 8px 0;
  border-bottom: 1px solid var(--color-border);
  cursor: pointer;
}
.history__list li:last-child {
  border-bottom: none;
}
.history__q {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.history__list li:hover .history__q {
  color: var(--color-primary);
}
.history__meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
  font-size: 12px;
  color: var(--color-text-placeholder);
}
@media (max-width: 1100px) {
  .content {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
