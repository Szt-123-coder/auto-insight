import { createRouter, createWebHistory } from 'vue-router'

// 路由懒加载：每个页面单独打包，首屏只加载当前页面的代码
const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/dashboard' },
    {
      path: '/dashboard',
      component: () => import('@/views/DashboardView.vue'),
      meta: { title: '经营看板' },
    },
    {
      path: '/insight',
      component: () => import('@/views/InsightView.vue'),
      meta: { title: '智能查数' },
    },
    {
      path: '/chat/:id?',
      component: () => import('@/views/ChatView.vue'),
      meta: { title: '智能问答' },
    },
    {
      path: '/knowledge',
      component: () => import('@/views/KnowledgeView.vue'),
      meta: { title: '售后知识库' },
    },
    { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
  ],
})

router.afterEach((to) => {
  document.title = `${to.meta.title ?? ''} · AutoInsight`
})

export default router
