import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
  },
  server: {
    port: 5173,
    proxy: {
      // 开发环境代理到后端，避免跨域；SSE 需要关闭代理缓冲（http-proxy 默认即流式转发）
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
    },
  },
  build: {
    // 拆分第三方依赖：echarts 体积最大且很少变动，单独成包可长期命中浏览器缓存
    rollupOptions: {
      output: {
        manualChunks: {
          echarts: ['echarts/core', 'echarts/charts', 'echarts/components', 'echarts/renderers'],
          vendor: ['vue', 'vue-router', 'pinia', 'axios'],
          markdown: ['markdown-it', 'dompurify'],
        },
      },
    },
    chunkSizeWarningLimit: 800,
  },
})
