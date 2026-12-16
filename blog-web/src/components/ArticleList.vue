<template>
  <div class="articles panel">
    <article v-for="item in articles" :key="item.id">
      <div class="details">
        <div class="meta">
          <span v-if="item.isStick" class="pin"
            ><el-icon><Top /></el-icon>置顶</span
          >
          <router-link v-if="item.categoryName" :to="{ path: '/category', query: { id: item.categoryId } }">
            {{ item.categoryName }}
          </router-link>
          <time>{{ item.formatCreateTime || item.createTime }}</time>
          <span v-if="item.isOriginal">原创</span>
        </div>
        <h3>
          <router-link :to="'/article/' + item.id">{{ item.title }}</router-link>
        </h3>
        <p v-if="item.summary">{{ item.summary }}</p>
        <div v-if="item.nickname || item.tagList?.length" class="byline">
          <span v-if="item.nickname">
            <el-avatar v-if="item.userAvatar" :size="22" :src="item.userAvatar">{{ item.nickname.slice(0, 1) }}</el-avatar>
            {{ item.nickname }}
          </span>
          <router-link
            v-for="tag in item.tagList"
            :key="tag.id"
            :to="{ path: '/tags', query: { id: tag.id } }"
          >
            # {{ tag.name }}
          </router-link>
        </div>
      </div>
      <router-link class="thumb" :to="'/article/' + item.id" :aria-label="item.title" tabindex="-1">
        <ArticleCover :src="item.avatar" :id="item.id" />
      </router-link>
    </article>
  </div>
</template>

<script setup>
import ArticleCover from "./ArticleCover.vue";
defineProps({ articles: { type: Array, required: true } });
</script>

<style scoped>
.articles {
  padding: 0 24px;
}
article {
  display: flex;
  gap: 22px;
  align-items: center;
  padding: 24px 0;
}
article + article {
  border-top: 1px solid var(--border-line);
}
.details {
  flex: 1;
  min-width: 0;
  overflow-wrap: anywhere;
}
.meta,
.byline,
.pin {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px 14px;
  color: var(--muted);
  font-size: 13px;
}
.meta a,
.pin,
a:hover {
  color: var(--theme-color);
}
.pin {
  gap: 3px;
}
.meta a {
  font-weight: 600;
}
.byline {
  margin-top: 14px;
}
.byline > span {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: var(--text-color);
}
a {
  text-decoration: none;
  color: inherit;
}
h3,
p {
  display: -webkit-box;
  overflow: hidden;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
h3 {
  text-wrap: balance;
  margin: 8px 0 6px;
  color: var(--text-color1);
  font-size: 20px;
  line-height: 1.45;
}
p {
  color: var(--text-color);
  font-size: 15px;
  line-height: 1.7;
}
.thumb {
  width: 29%;
  flex: none;
}
.cover {
  aspect-ratio: 1.5;
  border-radius: 12px;
}
@media (max-width: 640px) {
  .articles {
    padding: 0 15px;
  }
  article {
    padding: 18px 0;
    gap: 12px;
    align-items: start;
  }
  .thumb {
    margin-top: 27px;
  }
  .cover {
    aspect-ratio: 1.1;
    border-radius: 9px;
  }
  h3 {
    font-size: 17px;
  }
  .meta,
  .byline {
    font-size: 12px;
    gap: 5px 10px;
  }
  p {
    font-size: 14px;
  }
}
</style>
