<script setup lang="ts">
import { UiToastHost } from '@/components/ui'

const navs = [
  {
    to: '/dashboard',
    label: '经营看板',
    icon: 'M4 13h6V4H4zm0 7h6v-5H4zm10 0h6v-9h-6zm0-16v5h6V4z',
  },
  { to: '/insight', label: '智能查数', icon: 'M3 3v18h18M7 15l4-4 3 3 5-6' },
  { to: '/chat', label: '智能问答', icon: 'M4 5h16v11H8l-4 4z' },
  { to: '/knowledge', label: '售后知识库', icon: 'M5 4h11l3 3v13H5zM8 10h8M8 14h8M8 18h5' },
]
</script>

<template>
  <div class="layout">
    <!-- PC：左侧导航；H5（≤768px）：底部 Tab 栏 -->
    <aside class="sidebar">
      <div class="brand">
        <img src="/favicon.svg" alt="" width="28" height="28" />
        <span>AutoInsight</span>
      </div>
      <nav class="nav">
        <RouterLink v-for="n in navs" :key="n.to" :to="n.to" class="nav__item">
          <svg
            viewBox="0 0 24 24"
            width="18"
            height="18"
            fill="none"
            stroke="currentColor"
            stroke-width="1.8"
            stroke-linecap="round"
            stroke-linejoin="round"
            aria-hidden="true"
          >
            <path :d="n.icon" />
          </svg>
          <span>{{ n.label }}</span>
        </RouterLink>
      </nav>
      <div class="sidebar__foot">汽车经销商智能分析平台<br />模拟数据 · 仅供学习</div>
    </aside>
    <main class="main">
      <RouterView v-slot="{ Component }">
        <KeepAlive include="ChatView">
          <component :is="Component" />
        </KeepAlive>
      </RouterView>
    </main>
    <UiToastHost />
  </div>
</template>

<style scoped>
.layout {
  display: flex;
  height: 100%;
}
.sidebar {
  flex: none;
  width: var(--sidebar-width);
  display: flex;
  flex-direction: column;
  background: var(--color-surface);
  border-right: 1px solid var(--color-border);
  padding: var(--space-4) var(--space-3);
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 17px;
  font-weight: 700;
  padding: 0 var(--space-2) var(--space-5);
}
.nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.nav__item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  border-radius: var(--radius-md);
  color: var(--color-text-secondary);
}
.nav__item:hover {
  background: var(--color-surface-muted);
  color: var(--color-text);
}
.nav__item.router-link-active {
  background: var(--color-primary-soft);
  color: var(--color-primary);
  font-weight: 600;
}
.sidebar__foot {
  margin-top: auto;
  font-size: 12px;
  color: var(--color-text-placeholder);
  padding: 0 var(--space-2);
}
.main {
  flex: 1;
  min-width: 0;
  overflow: auto;
}

@media (max-width: 768px) {
  .layout {
    flex-direction: column-reverse;
  }
  .sidebar {
    width: 100%;
    flex-direction: row;
    padding: 0;
    border-right: none;
    border-top: 1px solid var(--color-border);
    padding-bottom: env(safe-area-inset-bottom);
  }
  .brand,
  .sidebar__foot {
    display: none;
  }
  .nav {
    flex: 1;
    flex-direction: row;
    gap: 0;
  }
  .nav__item {
    flex: 1;
    flex-direction: column;
    gap: 2px;
    padding: 8px 0 6px;
    font-size: 11px;
    border-radius: 0;
  }
  .nav__item.router-link-active {
    background: transparent;
  }
}
</style>
