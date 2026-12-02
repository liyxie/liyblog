import { onScopeDispose, ref } from 'vue'

export function useArticleList(fetchPage, pageSize) {
  const articles = ref([])
  const page = ref(0)
  const pages = ref(0)
  const loading = ref(false)
  const failed = ref(false)
  let filters = {}
  let version = 0

  async function loadNext() {
    if (loading.value || (page.value > 0 && page.value >= pages.value)) return
    const current = version
    const nextPage = page.value + 1
    loading.value = true
    failed.value = false
    try {
      const { data } = await fetchPage({ ...filters, pageNo: nextPage, pageSize })
      if (current !== version) return
      articles.value.push(...data.records)
      page.value = nextPage
      pages.value = data.pages
    } catch {
      if (current === version) failed.value = true
    } finally {
      if (current === version) loading.value = false
    }
  }

  function select(nextFilters) {
    version++
    filters = nextFilters
    articles.value = []
    page.value = 0
    pages.value = 0
    loading.value = false
    return loadNext()
  }

  onScopeDispose(() => { version++ })
  return { articles, page, pages, loading, failed, select, loadNext }
}
