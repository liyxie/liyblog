<template>
  <footer v-if="!['/message', '/newposts'].includes(route.path)">
    <div>
      <p>
        © 2022–{{ nowYear }}
        <a href="https://gitee.com/LiYie/liyblog" target="_blank" rel="noopener">{{
          siteStore.webInfo.name
        }}</a>
        <a href="https://beian.miit.gov.cn/" target="_blank" rel="noopener">{{
          siteStore.webInfo.recordNum
        }}</a>
      </p>
      <p>已运行 {{ day }} 天 {{ hours }} 时 {{ minute }} 分 {{ second }} 秒</p>
      <p>访问量 {{ siteStore.getSiteAccess }}　访客量 {{ siteStore.getVsitorAccess }}</p>
    </div>
  </footer>
</template>
<script setup>
import { useSiteStore } from "@/store/moudel/site.js";
const siteStore = useSiteStore();
const route = useRoute();
const day = ref("");
const hours = ref("");
const minute = ref("");
const second = ref("");
const nowYear = ref(new Date().getFullYear());
runTime();
const timer = setInterval(runTime, 1000);
onUnmounted(() => clearInterval(timer));

function runTime() {
  // 2022年7月31日21:00:00
  var timeold = new Date().getTime() - new Date(1659240400000).getTime();
  var msPerDay = 24 * 60 * 60 * 1000;
  var daysold = Math.floor(timeold / msPerDay);
  var time = new Date();
  day.value = daysold;
  hours.value = time.getHours();
  minute.value = time.getMinutes();
  second.value = time.getSeconds();
}
</script>

<style scoped>
footer {
  margin-top: 44px;
  background: var(--background-color);
  border-top: 1px solid var(--border-line);
}
footer div {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 12px;
  padding: 24px 0;
  margin: auto;
  width: var(--site-width);
  font-size: 13px;
  color: var(--muted);
}
a {
  margin-right: 10px;
  color: inherit;
  text-decoration: none;
}
a:hover {
  color: var(--theme-color);
}
</style>
