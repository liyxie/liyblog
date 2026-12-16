<template>
  <div class="container">
    <div class="tag-wapper">
      <div class="left">
        <div class="tag-box panel">
          <div class="tag-title"><svg-icon :name="kind" /> {{ label }} ({{ filters.length }})</div>
          <div class="tag-list">
            <button
              v-for="filter in filters"
              :key="filter.id"
              type="button"
              class="tag-item hand-style"
              :class="{ active: filter.id === selectedId }"
              :aria-pressed="filter.id === selectedId"
              @click="selectFilter(filter.id)"
            >
              {{ filter.name }} <span class="num">{{ filter.articleNum }}</span>
            </button>
          </div>
        </div>

        <ArticleList v-if="articles.length" :articles="articles" />
        <p v-if="loading || filtersLoading" role="status">正在加载…</p>
        <el-button v-else-if="failed || filtersFailed" @click="filtersFailed ? loadFilters() : loadNext()"
          >加载失败，重试</el-button
        >
        <sy-pagination v-else-if="articles.length" :pageNo="page" :pages="pages" @changePage="loadNext" />
        <sy-empty v-else :message="`此${label}下暂无发布文章`" />
      </div>
      <div class="right"><AuthorInfo /></div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from "vue";
import { useRoute } from "vue-router";
import { listArticle, listCategory, listTagAll } from "@/api";
import AuthorInfo from "@/components/authorInfo/index.vue";
import { useArticleList } from "@/composables/useArticleList";
import ArticleList from "@/components/ArticleList.vue";

const props = defineProps({ kind: { type: String, required: true } });
const route = useRoute();
const label = computed(() => (props.kind === "tag" ? "标签" : "分类"));
const filters = ref([]);
const selectedId = ref(null);
const { articles, page, pages, loading, failed, select, loadNext } = useArticleList(listArticle, 8);
const filtersLoading = ref(true);
const filtersFailed = ref(false);
let disposed = false;

async function loadFilters() {
  filtersLoading.value = true;
  filtersFailed.value = false;
  try {
    const { data } = await (props.kind === "tag" ? listTagAll() : listCategory());
    if (disposed) return;
    filters.value = data;
    const selected =
      route.query.id == null
        ? filters.value[0]
        : filters.value.find((filter) => String(filter.id) === route.query.id);
    if (selected) selectFilter(selected.id);
  } catch {
    if (!disposed) filtersFailed.value = true;
  } finally {
    if (!disposed) filtersLoading.value = false;
  }
}

function selectFilter(id) {
  if (id === selectedId.value) return;
  selectedId.value = id;
  return select({ [props.kind + "Id"]: id });
}

onMounted(loadFilters);
onUnmounted(() => {
  disposed = true;
});
</script>

<style scoped>
.tag-wapper {
  width: min(1120px, 94%);
  margin-top: calc(var(--header-height) + 24px);
  display: grid;
  grid-template-columns: minmax(0, 1fr) 280px;
  gap: 20px;
}
.tag-box {
  padding: 22px;
  margin-bottom: 18px;
}
.tag-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 650;
  color: var(--text-color1);
  font-size: 20px;
  margin-bottom: 14px;
}
.tag-title svg {
  width: 22px;
  height: 22px;
}
.right {
  position: sticky;
  top: 88px;
  align-self: start;
}
@media (max-width: 950px) {
  .tag-wapper {
    display: block;
  }
  .right {
    display: none;
  }
  .tag-box {
    padding: 14px;
  }
}
</style>
