/**
 * 公共组件库出口。
 * - 按需导入：import { UiButton } from '@/components/ui'
 * - 全局注册：app.use(UiPlugin)
 */
import type { App } from 'vue'
import UiButton from './UiButton.vue'
import UiTextarea from './UiTextarea.vue'
import UiCard from './UiCard.vue'
import UiTag from './UiTag.vue'
import UiEmpty from './UiEmpty.vue'
import UiSkeleton from './UiSkeleton.vue'
import UiStatCard from './UiStatCard.vue'
import UiSegmented from './UiSegmented.vue'
import UiToastHost from './UiToastHost.vue'

export { toast } from './toast'
export {
  UiButton,
  UiTextarea,
  UiCard,
  UiTag,
  UiEmpty,
  UiSkeleton,
  UiStatCard,
  UiSegmented,
  UiToastHost,
}

export const UiPlugin = {
  install(app: App) {
    const components = {
      UiButton,
      UiTextarea,
      UiCard,
      UiTag,
      UiEmpty,
      UiSkeleton,
      UiStatCard,
      UiSegmented,
    }
    Object.entries(components).forEach(([name, comp]) => app.component(name, comp))
  },
}
