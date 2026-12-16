<template>
  <nav aria-label="文章筛选">
    <button
      v-for="sort in sorts"
      :key="sort.key"
      class="row"
      :aria-pressed="selected === sort.key"
      @click="$emit('choose', sort.key)"
    >
      <el-icon><component :is="sort.icon" /></el-icon>{{ sort.title }}
    </button>
    <details v-if="categories.length" open>
      <summary>
        文章分类<el-icon><ArrowDown /></el-icon>
      </summary>
      <button
        v-for="item in categories"
        :key="item.id"
        class="row"
        :aria-pressed="selected === 'category:' + item.id"
        @click="$emit('choose', 'category:' + item.id)"
      >
        <el-icon><component :is="icons[item.icon] || icons.Folder" /></el-icon>
        <span>{{ item.name }}</span>
        <small>{{ item.articleNum }}</small>
      </button>
    </details>
    <details v-if="tags.length" open>
      <summary>
        文章标签<el-icon><ArrowDown /></el-icon>
      </summary>
      <div class="chips">
        <button
          v-for="item in expanded ? tags : tags.slice(0, 10)"
          :key="item.id"
          :aria-pressed="selected === 'tag:' + item.id"
          @click="$emit('choose', 'tag:' + item.id)"
        >
          # {{ item.name }}
        </button>
      </div>
      <button v-if="tags.length > 10" class="expand" :aria-expanded="expanded" @click="expanded = !expanded">
        {{ expanded ? "收起标签" : "全部标签 (" + tags.length + ")" }}
      </button>
    </details>
    <details>
      <summary>
        工具<el-icon><ArrowDown /></el-icon>
      </summary>
      <router-link class="row" to="/tools"
        ><el-icon><EditPen /></el-icon>文本处理</router-link
      >
      <el-menu v-if="tools.length" class="tools"><MenuList :items="tools" /></el-menu>
      <button class="row" @click="$emit('video')">
        <el-icon><VideoPlay /></el-icon>随机视频
      </button>
    </details>
  </nav>
</template>

<script setup>
import * as icons from "@element-plus/icons-vue";
import MenuList from "@/components/comment/MenuList.vue";
const props = defineProps({ selected: String, categories: Array, tags: Array, tools: Array });
defineEmits(["choose", "video"]);
const expanded = ref(props.tags.slice(10).some((tag) => props.selected === "tag:" + tag.id));
const sorts = [
  { key: "latest", title: "最新发布", icon: "Clock" },
  { key: "popular", title: "热门文章", icon: "TrendCharts" },
];
</script>

<style scoped>
nav {
  padding: 14px;
}
button,
a {
  border: 0;
  text-decoration: none;
  color: var(--text-color);
  background: none;
}
.row,
summary {
  display: flex;
  align-items: center;
  gap: 12px;
  border-radius: 10px;
}
.row {
  width: 100%;
  box-sizing: border-box;
  min-height: 44px;
  padding: 8px 13px;
  text-align: left;
  font-size: 15px;
  transition:
    background 0.18s,
    color 0.18s;
  overflow-wrap: anywhere;
}
.row .el-icon {
  font-size: 18px;
  flex: none;
}
.row small,
summary .el-icon {
  margin-left: auto;
  font-size: 13px;
}
.row small {
  color: var(--muted);
}
details {
  border-top: 1px solid var(--border-line);
  padding-top: 10px;
  margin-top: 12px;
}
summary {
  list-style: none;
  cursor: pointer;
  font-size: 13px;
  font-weight: 600;
  color: var(--muted);
  padding: 10px 12px;
}
summary::-webkit-details-marker {
  display: none;
}
details:not([open]) summary .el-icon {
  transform: rotate(-90deg);
}
.expand {
  color: var(--theme-color);
  font-size: 13px;
  padding: 8px;
}
.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  padding: 4px 7px;
}
.chips button {
  padding: 6px 9px;
  background: var(--hover-color);
  border-radius: 8px;
  font-size: 13px;
  overflow-wrap: anywhere;
}
.row:hover,
summary:hover {
  background: var(--hover-color);
}
nav [aria-pressed="true"],
.chips button:hover {
  background: var(--accent-soft);
  color: var(--theme-color);
  font-weight: 600;
}
.row[aria-pressed="true"]::before {
  content: "";
  width: 3px;
  height: 17px;
  border-radius: 4px;
  margin: 0 -4px 0 -11px;
  background: currentColor;
}
.tools {
  border: none;
  --el-menu-item-height: 40px;
  --el-menu-base-level-padding: 12px;
  --el-menu-text-color: var(--text-color);
}
.tools :deep(.el-menu-item),
.tools :deep(.el-sub-menu__title) {
  border-radius: 9px;
  overflow: hidden;
}
</style>
