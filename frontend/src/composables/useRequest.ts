import { ref, shallowRef } from 'vue'

/**
 * 通用异步请求状态管理：loading / data / error。
 * 内置"竞态保护"：连续触发时只采用最后一次请求的结果，避免慢请求覆盖新结果。
 */
export function useRequest<T, A extends unknown[]>(fn: (...args: A) => Promise<T>) {
  const data = shallowRef<T>()
  const loading = ref(false)
  const error = ref<Error>()
  let seq = 0

  async function run(...args: A): Promise<T | undefined> {
    const current = ++seq
    loading.value = true
    error.value = undefined
    try {
      const result = await fn(...args)
      if (current === seq) data.value = result
      return result
    } catch (e) {
      if (current === seq) error.value = e as Error
      return undefined
    } finally {
      if (current === seq) loading.value = false
    }
  }

  return { data, loading, error, run }
}
