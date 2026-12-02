<template>
  <div class="container">
    <div class="tag-wapper">
      <div class="left">
        <div class="tag-box">
          <div class="tag-title">
            <svg-icon :name="kind" /> {{ label }} ({{ filters.length }})
          </div>
          <div class="tag-list">
            <button v-for="filter in filters" :key="filter.id" type="button"
              class="tag-item hand-style" :class="{ active: filter.id === selectedId }"
              :aria-pressed="filter.id === selectedId" :style="{ backgroundColor: filter.color }"
              @click="selectFilter(filter.id)">
              {{ filter.name }} <span class="num">{{ filter.articleNum }}</span>
            </button>
          </div>
        </div>

        <div v-if="articles.length" class="article-list">
          <div v-for="article in articles" :key="article.id" class="article-item box-shadow-top">
            <div class="article-cover"><img v-lazy="article.avatar" alt="" /></div>
            <div class="article-right">
              <router-link :to="'/article/' + article.id"><h4>{{ article.title }}</h4></router-link>
              <div class="article-meta">
                <template v-if="kind === 'tag'">
                  <el-avatar class="userAvatar" :size="27" :src="article.userAvatar" />
                  <router-link class="tag-item hand-style" :to="{ path: '/category', query: { id: article.categoryId } }">
                    {{ article.categoryName }}
                  </router-link>
                </template>
                <template v-else>
                  <router-link v-for="tag in article.tagList" :key="tag.id" class="tag-item hand-style"
                    :to="{ path: '/tags', query: { id: tag.id } }">{{ tag.name }}</router-link>
                </template>
                <el-icon><Clock /></el-icon> {{ article.formatCreateTime }}
              </div>
            </div>
          </div>
        </div>
        <p v-if="loading || filtersLoading" role="status">正在加载…</p>
        <el-button v-else-if="failed || filtersFailed" @click="filtersFailed ? loadFilters() : loadNext()">加载失败，重试</el-button>
        <sy-pagination v-else-if="articles.length" :pageNo="page" :pages="pages" @changePage="loadNext" />
        <sy-empty v-else :message="`此${label}下暂无发布文章`" />
      </div>
      <div class="right"><AuthorInfo style="position: sticky; top: 60px" /></div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { listArticle, listCategory, listTagAll } from '@/api'
import AuthorInfo from '@/components/authorInfo/index.vue'
import { useArticleList } from '@/composables/useArticleList'
import { randomColor } from '@/utils/color'

const props = defineProps({ kind: { type: String, required: true } })
const route = useRoute()
const label = computed(() => props.kind === 'tag' ? '标签' : '分类')
const filters = ref([])
const selectedId = ref(null)
const { articles, page, pages, loading, failed, select, loadNext } = useArticleList(listArticle, 8)
const filtersLoading = ref(true)
const filtersFailed = ref(false)
let disposed = false

async function loadFilters() {
  filtersLoading.value = true
  filtersFailed.value = false
  try {
    const { data } = await (props.kind === 'tag' ? listTagAll() : listCategory())
    if (disposed) return
    filters.value = data.map(filter => ({ ...filter, color: randomColor() }))
    const selected = route.query.id == null ? filters.value[0]
      : filters.value.find(filter => String(filter.id) === route.query.id)
    if (selected) selectFilter(selected.id)
  } catch {
    if (!disposed) filtersFailed.value = true
  } finally {
    if (!disposed) filtersLoading.value = false
  }
}

function selectFilter(id) {
  if (id === selectedId.value) return
  selectedId.value = id
  return select({ [props.kind + 'Id']: id })
}

onMounted(loadFilters)
onUnmounted(() => { disposed = true })
</script>

<style lang="scss" scoped>
.tag-wapper {
  margin-top: 80px;

  display: flex;
  justify-content: space-between;

  @media screen and (max-width: 1118px) {
    width: 100%;

    .left {
      width: 100%;

      .article-cover {
        display: none;
      }
    }

    .right {
      display: none;
    }
  }

  @media screen and (min-width: 1119px) {
    width: 65%;

    .left {
      width: 70%;

      .article-cover {
        width: 150px;
        height: 80px;
      }
    }

    .right {
      width: 30%;
    }
  }

  .left {
    color: var(--text-color);
    margin-right: 15px;

    .tag-box {
      background-color: var(--background-color);
      padding: 15px;
      border-radius: 5px;

      .tag-title {
        font-size: 1.2rem;
        margin-bottom: 20px;
        margin-top: 10px;

        svg {
          width: 20px;
          height: 20px;
          vertical-align: -5px;
        }
      }

      .tag-list {
        /* 标签样式已统一在全局样式文件中定义 */
      }
    }

    .article-list {
      margin-top: 20px;

      .article-item {
        padding: 10px;
        display: flex;
        align-items: center;
        margin-bottom: 10px;
        background-color: var(--background-color);

        &:last-child {
          border-bottom: none;
        }

        .article-cover {
          border-radius: 5px;

          img {
            width: 100%;
            height: 100%;
            border-radius: 5px;
          }
        }

        .article-right {
          display: flex;
          flex-direction: column;
          margin-left: 10px;

          a {
            text-decoration: none;
            color: var(--text-color);
            overflow: hidden;
            text-overflow: ellipsis;
            display: -webkit-box;
            -webkit-box-orient: vertical;
            -webkit-line-clamp: 1;

            &:hover {
              color: var(--theme-color);
            }
          }
        }

        .article-meta {
          margin-top: 15px;
          display: flex;
          align-items: center;

          .userAvatar {
            margin-right: 5px;
          }

          i {
            margin: 0 5px;
          }
        }
      }
    }
  }
}
</style>
