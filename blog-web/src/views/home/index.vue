<template>
  <div class="home">
    <FeedNav
      v-if="!compact"
      class="panel sidebar"
      v-bind="navProps"
      @choose="handleSelect"
      @video="showVideo"
    />
    <el-drawer v-model="showFilter" direction="ltr" title="文章筛选" size="min(88vw, 340px)">
      <FeedNav v-bind="navProps" @choose="handleSelect" @video="showVideo" />
    </el-drawer>
    <el-drawer title="随机视频" v-model="drawer" size="min(92vw, 450px)" :before-close="closeVideo">
      <video ref="videoRef" controls autoplay muted :src="videoSrc"></video>
      <el-button type="primary" @click="nextVideo">下一个视频</el-button>
    </el-drawer>

    <main>
      <FeaturedArticles v-if="bannerList.length" :articles="bannerList" />
      <router-link v-if="sayList.length" to="/say" class="say panel" @mouseleave="start" @mouseenter="stop">
        <el-icon><ChatLineRound /></el-icon>
        <span v-safe-html="sayList[currentIndex]?.content"></span>
        <el-icon><ArrowRight /></el-icon>
      </router-link>
      <div class="feed-heading" ref="feed">
        <h2>{{ selection }}</h2>
        <button v-if="compact" @click="showFilter = true">
          <el-icon><Filter /></el-icon>筛选
        </button>
      </div>
      <ArticleList v-if="articleList.length" :articles="articleList" />
      <p v-if="loading" role="status">正在加载…</p>
      <el-button v-else-if="failed" @click="loadNext">加载失败，重试</el-button>
      <sy-pagination v-else-if="articleList.length" :pageNo="page" :pages="pages" @changePage="loadNext" />
      <sy-empty v-else message="暂无文章" />
    </main>

    <aside class="extras">
      <SiteInfo />
      <section v-if="newArticleList.length" class="panel">
        <h2>推荐文章</h2>
        <router-link
          class="recommend"
          v-for="(item, index) in newArticleList"
          :key="item.id"
          :to="'/article/' + item.id"
        >
          <span>{{ String(index + 1).padStart(2, "0") }}</span>
          <div>
            <strong>{{ item.title }}</strong
            ><time>{{ item.createTime }}</time>
          </div>
        </router-link>
      </section>
      <section class="panel social" v-if="[1, 2, 3, 4, 5].some(isShow)">
        <h2>关注我</h2>
        <ul class="guanzhuList">
          <li v-show="isShow(2)">
            <div class="guanzhu-item qq">
              <svg-icon name="qq" />
              <a
                class="hand-style"
                :href="'//wpa.qq.com/msgrd?v=3&amp;uin=' + webInfo.qqNumber + '&amp;site=qq&amp;menu=yes'"
                target="_blank"
              >
                {{ webInfo.qqNumber }}
              </a>
              <span title="点击复制" @click="copy(webInfo.qqNumber)" class="copyBtn name hand-style">
                QQ
              </span>
            </div>
          </li>
          <li v-show="isShow(3)">
            <div class="guanzhu-item github">
              <svg-icon name="github" />
              <a class="hand-style" :href="webInfo.github" target="_blank">
                {{ webInfo.github }}
              </a>
              <span title="点击复制" @click="copy(webInfo.github)" class="copyBtn name hand-style">
                github
              </span>
            </div>
          </li>
          <li v-show="isShow(4)">
            <div class="guanzhu-item gitee">
              <svg-icon name="gitee" />
              <a class="hand-style" :href="webInfo.gitee" target="_blank">
                {{ webInfo.gitee }}
              </a>
              <span title="点击复制" @click="copy(webInfo.gitee)" class="copyBtn name hand-style">
                gitee
              </span>
            </div>
          </li>
          <li v-show="isShow(1)">
            <div class="guanzhu-item email">
              <svg-icon name="email" />
              <a class="hand-style" :href="'mailto:' + webInfo.email" target="_blank" title="邮箱">
                {{ webInfo.email }}
              </a>
              <span title="点击复制" @click="copy(webInfo.email)" class="copyBtn name hand-style">
                邮箱
              </span>
            </div>
          </li>
          <li v-show="isShow(5)">
            <div class="guanzhu-item wechat">
              <svg-icon name="wechat" />
              {{ webInfo.wechat }}
              <span title="点击复制" @click="copy(webInfo.wechat)" class="copyBtn name hand-style">
                微信
              </span>
            </div>
          </li>
        </ul>
      </section>
      <section class="panel weather">
        <h2>今日天气</h2>
        <iframe
          title="天气预报"
          loading="lazy"
          width="232"
          height="80"
          frameborder="0"
          src="https://i.tianqi.com?c=code&id=8&py=&icon=1&site=12&lang=cn"
        ></iframe>
        <div id="he-plugin-standard"></div>
      </section>
      <section class="panel applet">
        <img loading="lazy" :src="defaultSetting.appletImg" alt="小程序码" />
        <span>扫一扫体验小程序</span>
      </section>
    </aside>
  </div>
</template>

<script setup name="Home">
import { usePreferredReducedMotion, useMediaQuery } from "@vueuse/core";
import ArticleList from "@/components/ArticleList.vue";
import FeaturedArticles from "./FeaturedArticles.vue";
import FeedNav from "./FeedNav.vue";
import Clipboard from "clipboard";
import { useArticleList } from "@/composables/useArticleList";
import { listArticle, featchHomeData, listCategory, listTool } from "@/api";
import { listSay } from "@/api/say";
import SiteInfo from "@/components/authorInfo/index.vue";
import { useSiteStore } from "@/store/moudel/site.js";
import { nextTick, ref, watch } from "vue";

import { storeToRefs } from "pinia"; //引入pinia转换

const { proxy } = getCurrentInstance();
const defaultSetting = ref(proxy.$setting);

const siteStore = useSiteStore();
const webInfo = storeToRefs(siteStore).getWebInfo;
const drawer = ref(false);
const videoRef = ref(null);
watch(drawer, async (open) => {
  if (open) {
    await nextTick();
    videoRef.value?.play()?.catch(() => {});
  }
});
const videoSrc = ref("http://api.yujn.cn/api/zzxjj.php");
const bannerList = ref([]);
const {
  articles: articleList,
  page,
  pages,
  loading,
  failed,
  select,
  loadNext,
} = useArticleList(listArticle, 10);
// 工具链接
const toolList = ref([]);
const categoryList = ref([]);
const tagList = ref([]);
const newArticleList = ref([]);
const sayList = ref([]);
const currentIndex = ref(0);
let timer;
let disposed = false;

let weatherScript;
const feed = ref();
const showFilter = ref(false);
const compact = useMediaQuery("(max-width: 760px)");
const motion = usePreferredReducedMotion();

const activeFilter = ref("latest");
const navProps = computed(() => ({
  selected: activeFilter.value,
  categories: categoryList.value,
  tags: tagList.value,
  tools: toolList.value,
}));

onBeforeUnmount(() => {
  disposed = true;
  stop();
  weatherScript?.remove();
});

const selection = computed(() => {
  const [kind, id] = activeFilter.value.split(":");
  if (kind === "latest") return "最新发布";
  if (kind === "popular") return "热门文章";
  const list = kind === "category" ? categoryList.value : tagList.value;
  return list.find((item) => String(item.id) === id)?.name;
});

function showVideo() {
  showFilter.value = false;
  drawer.value = true;
}

function handleSelect(key) {
  showFilter.value = false;
  if (feed.value?.getBoundingClientRect().top < 70) feed.value.scrollIntoView();
  activeFilter.value = key;
  if (key === "latest" || key === "popular") {
    select({ orderByDescColumn: key === "popular" ? "quantity" : "create_time" });
  } else if (key.startsWith("category:")) {
    select({ categoryId: key.slice("category:".length) });
  } else if (key.startsWith("tag:")) {
    select({ tagId: key.slice("tag:".length) });
  }
}
//获取主页数据
function getHomeData() {
  return featchHomeData().then((res) => {
    bannerList.value = res.extra.articles ?? [];
    tagList.value = res.extra.tagCloud ?? [];
    newArticleList.value = res.extra.newArticleList ?? [];
  });
}
//获取所有分类
function fetchCategoryList() {
  return listCategory().then((res) => {
    categoryList.value = res.data ?? [];
  });
}

//要显示的联系方式
function isShow(type) {
  return webInfo.value?.showList?.includes(type) ?? false;
}

function getToolList() {
  return listTool().then((res) => {
    toolList.value = res.data ?? [];
  });
}
//切换视频
function nextVideo() {
  const url = new URL(videoSrc.value);
  url.searchParams.set("temps", Date.now());
  videoSrc.value = url.href;
}
// 自动关闭视频
function closeVideo(done) {
  videoRef.value?.pause();
  done();
}
//复制
function copy(value) {
  try {
    Clipboard.copy(String(value));
    proxy.$modal.msgSuccess("复制成功");
  } catch {
    proxy.$modal.msgError("复制失败");
  }
}
//初始化天气
function insertWeather() {
  window.WIDGET = {
    CONFIG: {
      layout: "2",
      width: 230,
      height: 270,
      background: "2",
      dataColor: "000000",
      borderRadius: "5",
      key: "632bf35b75f643fda4f7154697df9f47",
    },
  };
  weatherScript = document.createElement("script");
  weatherScript.src = "https://widget.qweather.net/standard/static/js/he-standard-common.js?v=2.0";
  document.body.appendChild(weatherScript);
}

//说说列表
function handleGetSayList() {
  let pageData = {
    pageNo: 1,
    pageSize: 5,
  };
  return listSay(pageData).then(({ data }) => {
    if (disposed) return;
    sayList.value = data.records.filter((item) => !item.content?.includes("<video"));
    start();
  });
}

function stop() {
  clearInterval(timer);
}
function start() {
  stop();
  if (sayList.value.length > 1 && motion.value !== "reduce") {
    timer = setInterval(() => {
      currentIndex.value = (currentIndex.value + 1) % sayList.value.length;
    }, 3500);
  }
}

watch(motion, start);
watch(compact, () => {
  showFilter.value = false;
});

onMounted(() => {
  select({ orderByDescColumn: "create_time" });
  Promise.allSettled([getHomeData(), getToolList(), fetchCategoryList(), handleGetSayList()]);
  insertWeather();
});
</script>

<style scoped>
.home {
  display: grid;
  grid-template-columns: 212px minmax(0, 1fr) 280px;
  gap: 22px;
  align-items: start;
  width: var(--site-width);
  margin: 0 auto;
  padding-top: calc(var(--header-height) + 24px);
}
.sidebar {
  position: sticky;
  top: 84px;
  max-height: calc(100dvh - 104px);
  overflow: auto;
  scrollbar-width: thin;
}
video {
  width: 100%;
  max-height: 70vh;
  margin-bottom: 12px;
}
main,
.extras {
  min-width: 0;
}
a {
  text-decoration: none;
  color: inherit;
}
a:hover {
  color: var(--theme-color);
}
.say,
.feed-heading,
.feed-heading button,
.applet,
.guanzhu-item {
  display: flex;
  align-items: center;
  gap: 10px;
}
.say {
  margin-top: 16px;
  font-size: 14px;
  height: 50px;
  padding: 0 18px;
}
.say .el-icon {
  font-size: 18px;
  color: var(--theme-color);
  flex: none;
}
.say span {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
}
.say :deep(img) {
  max-height: 20px;
  vertical-align: middle;
}
.say :deep(p) {
  display: inline;
}
.feed-heading {
  justify-content: space-between;
  margin-bottom: 15px;
  scroll-margin-top: 85px;
}
main > .feed-heading:not(:first-child) {
  margin-top: 24px;
}
h2 {
  color: var(--text-color1);
  font-size: 18px;
  overflow-wrap: anywhere;
}
.feed-heading h2 {
  font-size: 21px;
}
.feed-heading button {
  flex: none;
  color: var(--theme-color);
  background: var(--accent-soft);
  border-radius: 10px;
  padding: 9px 14px;
  border: none;
  gap: 6px;
}
.extras {
  display: grid;
  gap: 18px;
  grid-template-columns: minmax(0, 1fr);
}
.extras section {
  padding: 20px;
  overflow: hidden;
}
.recommend {
  display: flex;
  gap: 12px;
  margin-top: 18px;
  font-size: 14px;
  line-height: 1.55;
  overflow-wrap: anywhere;
}
.recommend span {
  flex: none;
  font-size: 17px;
  color: var(--muted);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.recommend:nth-child(-n + 4) span {
  color: var(--theme-color);
}
.recommend strong {
  font-weight: 550;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
time {
  display: block;
  font-size: 12px;
  color: var(--muted);
  margin-top: 4px;
}
.guanzhuList {
  list-style: none;
}
.guanzhu-item {
  margin-top: 16px;
  font-size: 14px;
  overflow-wrap: anywhere;
}
.guanzhu-item svg {
  width: 19px;
  height: 19px;
  flex: none;
}
.guanzhu-item a {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.copyBtn {
  color: var(--theme-color);
  margin-left: auto;
  flex: none;
}
iframe {
  max-width: 100%;
}
.applet img {
  width: 86px;
}
.applet {
  font-size: 14px;
}
@media (max-width: 1120px) {
  .home {
    grid-template-columns: 208px minmax(0, 1fr);
    gap: 22px;
  }
  .extras {
    display: none;
  }
}
@media (max-width: 760px) {
  .home {
    display: block;
    padding-top: calc(var(--header-height) + 14px);
  }
  .feed-heading {
    margin-bottom: 12px;
  }
  main > .feed-heading:not(:first-child) {
    margin-top: 16px;
  }
  .feed-heading h2 {
    font-size: 19px;
  }
}
</style>
