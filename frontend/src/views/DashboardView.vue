<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { dashboardApi } from '@/api'
import { useRequest } from '@/composables/useRequest'
import { UiCard, UiSegmented, UiSkeleton, UiStatCard } from '@/components/ui'
import ChartView from '@/components/biz/ChartView.vue'
import DataTable from '@/components/biz/DataTable.vue'
import { formatNumber } from '@/utils/format'

const year = ref(2026)
const { data, loading, run } = useRequest(dashboardApi.overview)

onMounted(() => run(year.value))
watch(year, (y) => run(y))

const kpis = computed(() => {
  const k = data.value?.kpi
  if (!k) return []
  return [
    { label: '年度销量', value: formatNumber(k.salesQty), unit: '台' },
    { label: '年度销售额', value: formatNumber(k.salesAmount / 10000, 2), unit: '亿元' },
    { label: '新能源渗透率', value: k.nevRatio, unit: '%', hint: '插混 + 纯电' },
    { label: '最新月末库存', value: formatNumber(k.stockQty), unit: '台' },
    { label: '维修/索赔工单', value: formatNumber(k.serviceOrders), unit: '单' },
  ]
})
</script>

<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h1 class="page-title">经营看板</h1>
        <p class="page-desc">全国经销商网络的销售、库存与售后概览（模拟数据）</p>
      </div>
      <UiSegmented
        v-model="year"
        :options="[
          { label: '2025 年', value: 2025 },
          { label: '2026 年', value: 2026 },
        ]"
      />
    </div>

    <div class="kpi-grid">
      <template v-if="loading && !data">
        <UiCard v-for="i in 5" :key="i"><UiSkeleton :rows="2" /></UiCard>
      </template>
      <UiStatCard v-for="k in kpis" :key="k.label" v-bind="k" />
    </div>

    <div v-if="data" class="chart-grid">
      <UiCard title="月度销量与销售额" subtitle="销售额单位：万元" class="span-2">
        <ChartView
          type="line"
          :rows="data.monthlyTrend"
          x-field="month"
          :y-fields="['salesQty', 'salesAmount']"
          :labels="{ salesQty: '销量（台）', salesAmount: '销售额（万元）' }"
          dual-axis
        />
      </UiCard>
      <UiCard title="大区销量占比">
        <ChartView type="pie" :rows="data.regionShare" x-field="region" :y-fields="['salesQty']" />
      </UiCard>
      <UiCard title="能源结构变化" subtitle="燃油 / 插混 / 纯电 月度销量" class="span-2">
        <ChartView
          type="bar"
          :rows="data.energyMix"
          x-field="month"
          :y-fields="['fuel', 'phev', 'bev']"
          :labels="{ fuel: '燃油', phev: '插混', bev: '纯电' }"
          stack
        />
      </UiCard>
      <UiCard title="大区库存与平均库龄" subtitle="最新月末快照">
        <ChartView
          type="bar"
          :rows="data.inventoryByRegion"
          x-field="region"
          :y-fields="['stockQty', 'avgStockAge']"
          :labels="{ stockQty: '库存（台）', avgStockAge: '平均库龄（天）' }"
          dual-axis
        />
      </UiCard>
      <UiCard title="高频故障码 Top 8" subtitle="维修 + 索赔工单" class="span-3">
        <DataTable
          :columns="['faultCode', 'category', 'cnt']"
          :rows="data.topFaultCodes"
          max-height="320px"
        />
      </UiCard>
    </div>
  </div>
</template>

<style scoped>
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: var(--space-4);
  margin-bottom: var(--space-4);
}
.chart-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-4);
}
.span-2 {
  grid-column: span 2;
}
.span-3 {
  grid-column: span 3;
}
@media (max-width: 1100px) {
  .kpi-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .chart-grid {
    grid-template-columns: minmax(0, 1fr);
  }
  .span-2,
  .span-3 {
    grid-column: auto;
  }
}
@media (max-width: 768px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .page-header {
    flex-wrap: wrap;
  }
}
</style>
