import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { UiPlugin } from './components/ui'
import './styles/base.css'

createApp(App).use(createPinia()).use(router).use(UiPlugin).mount('#app')
