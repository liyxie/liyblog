<template>
  <el-drawer
    class="nav-drawer"
    direction="ltr"
    :with-header="false"
    v-model="dialogVisible"
    :show-close="false"
  >
    <aside class="mobile-nav">
      <div class="mobile-brand">
        <el-avatar :src="siteStore.getWebInfo.authorAvatar">{{
          siteStore.webInfo.author?.slice(0, 1) || "L"
        }}</el-avatar>
        <div>
          <strong>{{ siteStore.getWebInfo.author || siteStore.getWebInfo.name }}</strong
          ><span>{{ siteStore.getWebInfo.authorInfo }}</span>
        </div>
        <button type="button" aria-label="关闭导航" @click="dialogVisible = false">×</button>
      </div>
      <div class="mobile-nav-label">浏览</div>
      <nav class="mobile-nav-links" @click="dialogVisible = false">
        <router-link
          v-for="item in links"
          :key="item.path"
          :to="item.path"
          :class="{ active: route.path === item.path }"
        >
          <el-icon><component :is="item.icon" /></el-icon><span>{{ item.label }}</span
          ><el-icon class="nav-arrow"><ArrowRight /></el-icon>
        </router-link>
      </nav>
      <section v-if="userStore.getUserInfo" class="mobile-account">
        <button type="button" @click="go('/calendar')">
          <el-icon><Calendar /></el-icon>事件日历
        </button>
        <button type="button" @click="go('/msg')">
          <el-icon><Bell /></el-icon>消息
        </button>
        <button type="button" @click="go('/user')">
          <el-icon><User /></el-icon>个人中心
        </button>
        <button type="button" @click="handleLogout">
          <el-icon><CircleClose /></el-icon>退出登录
        </button>
      </section>
      <button v-else type="button" class="mobile-login" @click="openLogin">
        <el-icon><User /></el-icon> 登录网站
      </button>
    </aside>
  </el-drawer>
</template>
<script setup name="SideNavBar">
import { logout } from "@/api";
import { useSiteStore } from "@/store/moudel/site.js";
import { useUserStore } from "@/store/moudel/user.js";
const route = useRoute();
const router = useRouter();
const siteStore = useSiteStore();
const userStore = useUserStore();
const { proxy } = getCurrentInstance();
const links = [
  { path: "/", label: "首页", icon: "House" },
  { path: "/archive", label: "文章归档", icon: "Calendar" },
  { path: "/category", label: "文章分类", icon: "Folder" },
  { path: "/tags", label: "文章标签", icon: "CollectionTag" },
  { path: "/hot", label: "热门搜索", icon: "TrendCharts" },
  { path: "/tools", label: "工具", icon: "Tools" },
  { path: "/say", label: "说说", icon: "ChatDotRound" },
  { path: "/message", label: "留言板", icon: "ChatLineRound" },
  { path: "/link", label: "友情链接", icon: "Link" },
  { path: "/about", label: "关于本站", icon: "InfoFilled" },
];
const dialogVisible = computed({
  get: () => siteStore.getNavBarDialogVisible,
  set: (value) => siteStore.setNavBarDialogVisible(value),
});
function go(path) {
  dialogVisible.value = false;
  router.push(path);
}
function openLogin() {
  dialogVisible.value = false;
  userStore.setLoginFlag(true);
}
async function handleLogout() {
  await logout();
  userStore.clearSession();
  dialogVisible.value = false;
  await router.replace("/");
  proxy.$modal.msgSuccess("注销成功");
}
</script>
<style lang="scss">
.nav-drawer {
  --el-drawer-padding-primary: 0;
  width: min(360px, 88vw) !important;
  background: var(--background-color);
}
.nav-drawer .el-drawer__body {
  padding: 0;
}
.mobile-nav {
  min-height: 100%;
  display: flex;
  flex-direction: column;
  padding: 18px 20px 20px;
  box-sizing: border-box;
  background: var(--background-color);
  color: var(--text-color1);
}
.mobile-brand {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 9px 4px 24px;
  border-bottom: 1px solid var(--border-line);
}
.mobile-brand > div {
  flex: 1;
  min-width: 0;
  overflow-wrap: anywhere;
  display: grid;
  gap: 4px;
}
.mobile-brand strong {
  font-size: 16px;
}
.mobile-brand .el-avatar {
  background: var(--accent-soft);
  color: var(--theme-color);
  font-weight: bold;
}
.mobile-brand span {
  color: var(--muted);
  font-size: 12px;
}
.mobile-brand > button {
  border: 0;
  background: transparent;
  color: var(--muted);
  font-size: 26px;
}
.mobile-nav-label {
  margin: 23px 10px 9px;
  color: var(--muted);
  font-size: 12px;
}
.mobile-nav-links {
  display: grid;
  gap: 5px;
}
.mobile-nav-links a,
.mobile-account button,
.mobile-login {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 46px;
  padding: 0 12px;
  border: 0;
  border-radius: 10px;
  background: transparent;
  color: var(--text-color);
  text-decoration: none;
  text-align: left;
}
.mobile-nav-links a.active {
  background: var(--accent-soft);
  color: var(--theme-color);
  font-weight: 600;
}
.nav-arrow {
  margin-left: auto;
  color: var(--muted);
  opacity: 0.6;
}
.mobile-account {
  display: grid;
  gap: 3px;
  margin-top: auto;
  padding-top: 18px;
  border-top: 1px solid var(--border-line);
}
.mobile-login {
  margin-top: 20px;
  background: var(--accent-soft);
  color: var(--theme-color);
  justify-content: center;
}
</style>
