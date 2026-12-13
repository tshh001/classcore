import { computed, ref } from 'vue'
import { queryString } from './format'

export const DEFAULT_PAGE_SIZE = 20

export function usePagedList(pageSize = DEFAULT_PAGE_SIZE) {
  const items = ref([])
  const pageNum = ref(0)
  const total = ref(0)
  const loading = ref(false)
  const hasMore = computed(() => pageNum.value * pageSize < total.value)

  async function load(fetchPage, reset = false) {
    if (loading.value || (!reset && !hasMore.value)) return

    const nextPage = reset ? 1 : pageNum.value + 1
    loading.value = true
    try {
      const result = await fetchPage(nextPage, pageSize)
      const data = Array.isArray(result?.data) ? result.data : []
      const resultTotal = Number(result?.total)
      items.value = reset ? data : items.value.concat(data)
      total.value = Number.isFinite(resultTotal) ? resultTotal : items.value.length
      pageNum.value = nextPage
      return result
    } finally {
      loading.value = false
    }
  }

  return { items, pageNum, total, loading, hasMore, load }
}

export function pagedUrl(path, pageNum, pageSize, params = {}) {
  const query = queryString({ ...params, pageNum: String(pageNum), pageSize: String(pageSize) })
  return `${path}?${query}`
}
