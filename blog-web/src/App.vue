

<template>
  <Header />
  <!-- 登录界面 -->
  <Login />
  <!-- 搜索 -->
  <Search />
  <!-- 右弹边框 -->
  <SideTool />
  <SideNavBar />
  <!-- 顶部公告栏 -->
  <Notice />
  <Loading />
  <router-view style="min-height: 80vh" :key="$route.fullPath"/>

  <Footer />
</template>

<script setup>
import Header from "@/components/layout/Header.vue";
import Footer from "@/components/layout/Footer.vue";
import Loading from "@/components/loading/index.vue";
import SideNavBar from "@/components/layout/SideNavBar.vue";
import SideTool from "@/components/layout/SideTool.vue";
import Login from "@/components/model/Login.vue";
import Search from "@/components/model/Search.vue";
import Notice from '@/components/notice/TopNotice.vue'

import { report, getWebSiteInfo, getUserInfo } from "@/api/index";
import { useSiteStore } from "@/store/moudel/site.js";
import { getToken } from "@/utils/cookie.js";
import { useUserStore } from "@/store/moudel/user.js";

const { proxy } = getCurrentInstance();
const siteStore = useSiteStore();
const userStore = useUserStore();
watchEffect(() => {
  const root = document.documentElement;
  root.dataset.theme = siteStore.getTheme;
  root.classList.toggle("dark", siteStore.isDark);
});

onMounted(() => {
  document.addEventListener("copy", handleCopy);
  document.addEventListener("keydown", handleShortcut);
});
onUnmounted(() => {
  document.removeEventListener("copy", handleCopy);
  document.removeEventListener("keydown", handleShortcut);
});

function handleCopy(e) {
  let clipboardData = e.clipboardData || window.clipboardData;
  if (!clipboardData) return;
  let text = window.getSelection().toString();
  if (text) {
    e.preventDefault();
    clipboardData.setData("text/plain", text);
    proxy.$modal.msgSuccess("复制成功,转载请务必保留原文链接!");
  }
}

function handleShortcut(event) {
  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "k") {
    siteStore.setSearchDialogVisible(true);
    event.preventDefault(); // 阻止默认行为
  }
}

async function restoreUser() {
  const token = getToken();
  if (!token) return;
  const { data } = await getUserInfo();
  if (getToken() === token) userStore.setUserInfo(data);
}

async function loadSite() {
  const { data, extra } = await getWebSiteInfo();
  siteStore.setWebInfo(data);
  siteStore.setSiteAccess(extra.siteAccess);
  siteStore.setVsitorAccess(extra.visitorAccess);
}

Promise.allSettled([restoreUser(), loadSite(), report()]);
</script>
