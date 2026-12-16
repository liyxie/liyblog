<template>
  <header class="header">
    <div id="pre" :style="{ width: widthPre + '%' }"></div>
    <nav aria-label="站点导航">
      <button
        class="icon-button mobile"
        aria-label="打开导航"
        @click="siteStore.setNavBarDialogVisible(true)"
      >
        <el-icon><Expand /></el-icon>
      </button>
      <router-link to="/" class="brand">
        <img v-if="webInfo.logo && !logoFailed" :src="webInfo.logo" alt="" @error="logoFailed = true" />
        <span v-else class="mark" aria-hidden="true">L</span>
        <strong>{{ webInfo.name || "liy" }}</strong>
      </router-link>
      <div class="links">
        <router-link to="/">首页</router-link>
        <el-dropdown>
          <button :class="{ current: ['/archive', '/category', '/tags'].includes(route.path) }">
            文章归档 <el-icon><ArrowDown /></el-icon>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <router-link to="/archive"><el-dropdown-item>归档</el-dropdown-item></router-link>
              <router-link to="/category"><el-dropdown-item>分类</el-dropdown-item></router-link>
              <router-link to="/tags"><el-dropdown-item>标签</el-dropdown-item></router-link>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <router-link to="/hot">热搜</router-link>
        <router-link to="/tools">工具</router-link>
        <router-link to="/link">友情链接</router-link>
        <el-dropdown>
          <button :class="{ current: route.path === '/about' }">
            关于本站 <el-icon><ArrowDown /></el-icon>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <router-link to="/about"><el-dropdown-item>关于本站</el-dropdown-item></router-link>
              <a href="https://gitee.com/LiYie/liyblog" target="_blank" rel="noopener"
                ><el-dropdown-item>网站源码</el-dropdown-item></a
              >
              <a :href="adminUrl" target="_blank" rel="noopener"
                ><el-dropdown-item>后台管理</el-dropdown-item></a
              >
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <router-link v-if="userInfoTemp" to="/calendar">事件日历</router-link>
      </div>
      <div class="actions">
        <button class="search" aria-label="搜索文章" @click="siteStore.setSearchDialogVisible(true)">
          <el-icon><Search /></el-icon><span>搜索文章</span><kbd>Ctrl K</kbd>
        </button>
        <button
          class="icon-button"
          :aria-label="themeLabel"
          :title="themeLabel"
          @click="siteStore.toggleTheme()"
        >
          <el-icon><Sunny v-if="siteStore.isDark" /><Moon v-else /></el-icon>
        </button>
        <template v-if="userInfoTemp">
          <el-dropdown class="account">
            <button class="icon-button" aria-label="消息" @click="handleClickNotice(0)">
              <el-icon><Bell /></el-icon>
              <i v-if="systemNotice?.system > 0 || systemNotice?.comment > 0" class="dot"></i>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="handleClickNotice(0)"
                  >系统通知 {{ systemNotice?.system || "" }}</el-dropdown-item
                >
                <el-dropdown-item @click="handleClickNotice(1)"
                  >评论 {{ systemNotice?.comment || "" }}</el-dropdown-item
                >
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-dropdown class="account">
            <button aria-label="账户">
              <el-avatar :size="34" :src="userInfoTemp.avatar">{{
                userInfoTemp.nickname?.slice(0, 1)
              }}</el-avatar>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <router-link to="/user">
                  <el-dropdown-item>
                    <el-icon>
                      <User />
                    </el-icon>
                    个人中心
                  </el-dropdown-item>
                </router-link>
                <a @click="handleLogout">
                  <el-dropdown-item>
                    <el-icon>
                      <Position />
                    </el-icon>
                    退出登录
                  </el-dropdown-item>
                </a>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <button v-else class="login" @click="userStore.setLoginFlag(true)">登录</button>
      </div>
    </nav>
  </header>
</template>
<script setup>
import { logout } from "@/api";
import { useSiteStore } from "@/store/moudel/site.js";
import { useUserStore } from "@/store/moudel/user.js";
import { storeToRefs } from "pinia";
import { Search } from "@element-plus/icons-vue";

const route = useRoute();
const router = useRouter();
const siteStore = useSiteStore();
const userStore = useUserStore();
const { webInfo, systemNotice } = storeToRefs(siteStore);
const widthPre = ref(0);
const logoFailed = ref(false);
const adminUrl = import.meta.env.VITE_APP_ADMIN_API;
const userInfoTemp = computed(() => userStore.getUserInfo);
const themeLabel = computed(() => (siteStore.isDark ? "切换白蓝主题" : "切换黑灰夜主题"));

function handleClickNotice(index) {
  router.push({ path: "/msg", query: { type: index } });
}

onMounted(() => window.addEventListener("scroll", scrollFn, { passive: true }));
onUnmounted(() => window.removeEventListener("scroll", scrollFn));

function scrollFn() {
  let page = document.body.scrollHeight;
  let client = document.documentElement.clientHeight;
  let comend = page - client;
  let scrTop = document.documentElement.scrollTop;
  widthPre.value = comend > 0 ? Math.round((scrTop / comend) * 10000) / 100 : 0;
}

async function handleLogout() {
  await logout();
  userStore.clearSession();
  await router.replace("/");
}
</script>

<style scoped>
.header {
  position: fixed;
  inset: 0 0 auto;
  z-index: 100;
  background: var(--background-color);
  background: color-mix(in srgb, var(--background-color) 93%, transparent);
  backdrop-filter: blur(18px);
  border-bottom: 1px solid var(--border-line);
}
#pre {
  position: absolute;
  bottom: -1px;
  height: 2px;
  background: var(--theme-color);
}
nav,
.links,
.actions,
.brand,
button {
  display: flex;
  align-items: center;
}
nav {
  width: var(--site-width);
  height: var(--header-height);
  margin: auto;
  gap: clamp(16px, 3vw, 46px);
}
a,
button {
  text-decoration: none;
  color: var(--text-color);
  font-size: 15px;
}
button {
  border: none;
  background: none;
  gap: 5px;
  justify-content: center;
}
.brand {
  gap: 10px;
  min-width: 0;
  color: var(--text-color1);
  font-size: 20px;
}
.brand strong {
  max-width: 14vw;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.brand img,
.mark {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  object-fit: cover;
}
.mark {
  background: #2563d5;
  color: #fff;
  font: italic 800 25px/34px Georgia;
  text-align: center;
}
.links {
  gap: clamp(16px, 1.8vw, 30px);
  white-space: nowrap;
}
.links button .el-icon {
  font-size: 12px;
}
.links .router-link-exact-active,
.current,
.links a:hover,
button:hover {
  color: var(--theme-color);
}
.router-link-exact-active:not(.brand),
.current {
  font-weight: 650;
  position: relative;
}
.router-link-exact-active:not(.brand)::after,
.current::after {
  content: "";
  position: absolute;
  inset: auto 22% -11px;
  background: currentColor;
  height: 3px;
  border-radius: 5px;
}
.account .el-avatar {
  background: var(--accent-soft);
  color: var(--theme-color);
}
.actions {
  margin-left: auto;
  gap: 10px;
  flex: none;
}
.icon-button,
.search {
  height: 38px;
  min-width: 38px;
  border-radius: 11px;
  position: relative;
  font-size: 20px;
}
.icon-button:hover,
.search {
  background: var(--hover-color);
}
.search {
  gap: 8px;
  font-size: 17px;
  color: var(--muted);
}
.search span,
kbd {
  display: none;
  font-size: 13px;
}
kbd {
  font-size: 12px;
  padding: 1px 5px;
  border-radius: 5px;
  border: 1px solid var(--border-line);
}
.login {
  border-radius: 10px;
  padding: 8px 20px;
  background: #2563d5;
  color: white;
  font-size: 14px;
}
.login:hover {
  background: #174cae;
  color: white;
}
.dot {
  position: absolute;
  top: 6px;
  right: 6px;
  width: 7px;
  height: 7px;
  background: #ed5555;
  border-radius: 50%;
}
.mobile {
  display: none;
}
@media (min-width: 1260px) {
  .search {
    padding: 0 10px;
  }
  .search span,
  kbd {
    display: block;
  }
  kbd {
    margin-left: 12px;
  }
}
@media (max-width: 1050px) {
  nav,
  .actions {
    gap: 4px;
  }
  .mobile {
    display: flex;
  }
  .links,
  .account,
  .login {
    display: none;
  }
  .brand {
    font-size: 17px;
    gap: 6px;
  }
  .brand strong {
    max-width: 40vw;
  }
  .brand img,
  .mark {
    width: 29px;
    height: 29px;
    line-height: 29px;
  }
  .search {
    background: none;
  }
}
</style>
