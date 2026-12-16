<template>
  <div>
    <!-- 内容 -->
    <router-view />
  </div>
</template>

<script setup>
import { getNewSystemNotice } from "@/api/im";
import { getToken } from "@/utils/cookie.js";
import { useSiteStore } from "@/store/moudel/site.js";

const siteStore = useSiteStore();

// 组件内前置守卫，在路由进入组件之前调用
onBeforeRouteUpdate((to, from, next) => {
  if (getToken()) {
    getNewSystemNotice().then((res) => {
      siteStore.setSystemNotice(res.data);
    });
  }
  next();
});
</script>
