<template>
  <aside
    v-if="!dismissed && Number(site.webInfo.showBulletin) === 1 && site.webInfo.bulletin"
    class="bulletin"
  >
    <el-icon><Bell /></el-icon>
    <div v-safe-html="site.webInfo.bulletin"></div>
    <button aria-label="关闭公告" @click="dismissed = true">
      <el-icon><Close /></el-icon>
    </button>
  </aside>
</template>

<script setup>
import { useSiteStore } from "@/store/moudel/site.js";
const site = useSiteStore();
const dismissed = ref(false);
</script>

<style scoped>
.bulletin {
  position: relative;
  top: calc(var(--header-height) + 10px);
  display: flex;
  align-items: center;
  gap: 12px;
  width: var(--site-width);
  margin: auto;
  box-sizing: border-box;
  padding: 8px 16px;
  font-size: 14px;
  line-height: 1.6;
  border-radius: 12px;
  background: var(--accent-soft);
  color: var(--text-color);
}
.bulletin div {
  flex: 1;
  overflow-wrap: anywhere;
  max-height: 120px;
  overflow: auto;
}
.bulletin :deep(a) {
  color: var(--theme-color);
}
button {
  background: none;
  color: inherit;
  border: none;
  font-size: 18px;
  padding: 4px;
}
</style>
