<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { knowledgeApi } from '@/api'
import type { KbDocument, SourceChunk } from '@/api/types'
import { UiButton, UiCard, UiEmpty, UiTag, toast } from '@/components/ui'
import { formatFileSize, formatTime } from '@/utils/format'

const docs = ref<KbDocument[]>([])
const uploading = ref(false)
const dragging = ref(false)
const fileInput = ref<HTMLInputElement>()
const query = ref('')
const hits = ref<SourceChunk[] | null>(null)
let timer: number | undefined

const statusMap = {
  PROCESSING: { text: '解析中', type: 'warning' },
  READY: { text: '可用', type: 'success' },
  FAILED: { text: '失败', type: 'danger' },
} as const

const hasProcessing = computed(() => docs.value.some((d) => d.status === 'PROCESSING'))

async function load() {
  docs.value = await knowledgeApi.list()
  // 有文档在异步解析时轮询状态，全部完成后停止
  clearTimeout(timer)
  if (hasProcessing.value) timer = window.setTimeout(load, 2000)
}

async function upload(files: FileList | null | undefined) {
  if (!files?.length) return
  uploading.value = true
  try {
    for (const f of Array.from(files)) {
      if (f.size > 20 * 1024 * 1024) {
        toast.error(`${f.name} 超过 20MB`)
        continue
      }
      await knowledgeApi.upload(f)
    }
    toast.success('上传成功，正在后台解析')
    await load()
  } finally {
    uploading.value = false
    if (fileInput.value) fileInput.value.value = ''
  }
}

function onDrop(e: DragEvent) {
  dragging.value = false
  upload(e.dataTransfer?.files)
}

async function remove(d: KbDocument) {
  if (!window.confirm(`确定删除「${d.title}」？对应的向量切片也会一并删除。`)) return
  await knowledgeApi.remove(d.id)
  toast.success('已删除')
  load()
}

async function search() {
  if (!query.value.trim()) return
  hits.value = await knowledgeApi.search(query.value.trim())
}

onMounted(load)
onBeforeUnmount(() => clearTimeout(timer))
</script>

<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h1 class="page-title">售后知识库</h1>
        <p class="page-desc">
          上传维修手册、保养规范等文档，切片向量化后供「智能问答 · 售后知识库」模式检索
        </p>
      </div>
    </div>

    <div class="grid">
      <UiCard title="文档管理">
        <div
          class="dropzone"
          :class="{ 'is-drag': dragging }"
          @dragover.prevent="dragging = true"
          @dragleave="dragging = false"
          @drop.prevent="onDrop"
          @click="fileInput?.click()"
        >
          <input
            ref="fileInput"
            type="file"
            accept=".txt,.md,.pdf"
            multiple
            hidden
            @change="upload(($event.target as HTMLInputElement).files)"
          />
          <p><strong>点击或拖拽文件到这里上传</strong></p>
          <p class="sub">支持 txt / md / pdf，单个文件不超过 20MB</p>
          <UiButton :loading="uploading" type="primary" size="sm">选择文件</UiButton>
        </div>

        <UiEmpty v-if="!docs.length" text="知识库为空，可以先上传 docs/sample-kb 下的示例手册" />
        <ul v-else class="doc-list">
          <li v-for="d in docs" :key="d.id">
            <div class="doc-list__main">
              <div class="doc-list__title">{{ d.title }}</div>
              <div class="doc-list__meta">
                {{ d.fileName }} · {{ formatFileSize(d.fileSize) }}
                <template v-if="d.chunkCount"> · {{ d.chunkCount }} 个切片</template>
                · {{ formatTime(d.createdAt) }}
              </div>
              <div v-if="d.errorMsg" class="doc-list__err">{{ d.errorMsg }}</div>
            </div>
            <UiTag :type="statusMap[d.status].type">{{ statusMap[d.status].text }}</UiTag>
            <UiButton size="sm" type="danger" @click="remove(d)">删除</UiButton>
          </li>
        </ul>
      </UiCard>

      <UiCard title="检索测试" subtitle="只做向量召回、不调用大模型，用于调试 topK 和相似度阈值">
        <form class="search" @submit.prevent="search">
          <input v-model="query" placeholder="例如：P0A80 怎么处理" />
          <UiButton native-type="submit" type="primary">检索</UiButton>
        </form>
        <UiEmpty v-if="hits && !hits.length" text="没有召回结果（可能低于相似度阈值）" />
        <div v-for="(h, i) in hits ?? []" :key="i" class="hit">
          <div class="hit__head">
            <strong>{{ h.title }}</strong>
            <UiTag type="primary">{{ (h.score * 100).toFixed(1) }}%</UiTag>
          </div>
          <p>{{ h.snippet }}</p>
        </div>
      </UiCard>
    </div>
  </div>
</template>

<style scoped>
.grid {
  display: grid;
  grid-template-columns: minmax(0, 3fr) minmax(0, 2fr);
  gap: var(--space-4);
  align-items: start;
}
.dropzone {
  border: 1.5px dashed var(--color-border);
  border-radius: var(--radius-md);
  padding: var(--space-5);
  text-align: center;
  cursor: pointer;
  margin-bottom: var(--space-4);
  transition: border-color 0.15s;
}
.dropzone.is-drag,
.dropzone:hover {
  border-color: var(--color-primary);
  background: var(--color-primary-soft);
}
.dropzone p {
  margin: 0 0 6px;
}
.dropzone .sub {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-bottom: 12px;
}
.doc-list {
  list-style: none;
  margin: 0;
  padding: 0;
}
.doc-list li {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) 0;
  border-bottom: 1px solid var(--color-border);
}
.doc-list__main {
  flex: 1;
  min-width: 0;
}
.doc-list__title {
  font-weight: 600;
}
.doc-list__meta {
  font-size: 12px;
  color: var(--color-text-secondary);
}
.doc-list__err {
  font-size: 12px;
  color: var(--color-danger);
}
.search {
  display: flex;
  gap: var(--space-2);
  margin-bottom: var(--space-3);
}
.search input {
  flex: 1;
  min-width: 0;
  height: 36px;
  padding: 0 12px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: var(--color-surface);
  outline: none;
}
.search input:focus {
  border-color: var(--color-primary);
}
.hit {
  padding: var(--space-3);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  margin-bottom: var(--space-2);
}
.hit__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.hit p {
  margin: 6px 0 0;
  font-size: 13px;
  color: var(--color-text-secondary);
  white-space: pre-wrap;
}
@media (max-width: 1000px) {
  .grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
