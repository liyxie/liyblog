<template>
  <div v-show="y > 180" class="toolbar">
    <el-popover placement="left" trigger="click" :width="220">
      <template #reference>
        <button aria-label="公众号和小程序"><i class="iconfont icon-bg-qrCode"></i></button>
      </template>
      <el-tabs v-model="activeName" type="card" class="demo-tabs">
        <el-tab-pane label="公众号" name="first">
          <el-image :src="defaultSetting.wxOpenImg"> </el-image>
        </el-tab-pane>
        <el-tab-pane label="小程序" name="second">
          <el-image :src="defaultSetting.appletImg"> </el-image>
        </el-tab-pane>
      </el-tabs>
    </el-popover>
    <button aria-label="回到顶部" title="回到顶部" @click="backTop">
      <el-icon><Top /></el-icon>
    </button>
  </div>
</template>

<script setup>
import { useWindowScroll, usePreferredReducedMotion } from "@vueuse/core";
const { proxy } = getCurrentInstance();
const defaultSetting = proxy.$setting;
const activeName = ref("first");
const { y } = useWindowScroll();
const motion = usePreferredReducedMotion();
function backTop() {
  window.scrollTo({ top: 0, behavior: motion.value === "reduce" ? "instant" : "smooth" });
}
</script>

<style scoped>
.toolbar {
  position: fixed;
  right: 12px;
  bottom: 24px;
  z-index: 90;
  display: grid;
  gap: 8px;
}
button {
  width: 40px;
  height: 40px;
  font-size: 19px;
  border-radius: 50%;
  box-shadow: var(--shadow);
  border: 1px solid var(--border-line);
  background: var(--background-color);
  color: var(--text-color);
}
button:hover {
  color: var(--theme-color);
}
.el-tab-pane {
  text-align: center;
}
.el-image {
  max-width: 150px;
}
</style>
