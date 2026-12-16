<template>
  <div class="article-container" v-sy-loading="fullscreenLoading">
    <main class="article panel" id="articleBox">
      <header v-if="article.id">
        <router-link
          v-if="article.category?.id"
          class="category"
          :to="{ path: '/category', query: { id: article.category.id } }"
        >
          <el-icon><Folder /></el-icon>{{ article.category.name }}
        </router-link>
        <h1>{{ article.title }}</h1>
        <div class="meta">
          <strong>{{ article.nickname }}</strong>
          <time v-if="article.createTime"
            ><el-icon><Clock /></el-icon>{{ formatDate(article.createTime) }}</time
          >
          <span v-if="article.quantity != null"
            ><el-icon><View /></el-icon>{{ article.quantity }} 阅读</span
          >
        </div>
      </header>

      <details v-if="titles.length" class="mobile-toc" ref="mobileToc">
        <summary>文章目录</summary>
        <button v-for="item in titles" :key="item.id" @click="handleNodeClick(item.id)">
          {{ item.title }}
        </button>
      </details>

      <div class="box-article">
        <article
          v-if="!locked"
          class="content"
          ref="articleRef"
          v-safe-html="article.content"
          @click="previewImage"
        ></article>
        <template v-else>
          <p v-if="article.summary">{{ article.summary }}</p>
          <div class="reading-access">
            <div class="item-title">{{ readTypeList[article.readType] || "受限文章" }}</div>
            <div class="item-box">
              <template v-if="article.readType === 1">
                <el-button v-if="commentsOpen" type="primary" @click="handleNodeClick('comment')"
                  >评论后阅读全文</el-button
                >
                <span v-else>本站暂未开放评论。</span>
              </template>
              <el-button
                v-else-if="article.readType === 2"
                type="primary"
                :loading="updatingAccess"
                @click="doLike(article.id)"
                >点赞后阅读全文</el-button
              >
              <el-button v-else-if="article.readType === 3" type="primary" @click="dialogVisible = true"
                >扫码验证</el-button
              >
            </div>
          </div>
        </template>
        <el-button
          v-if="article.readType === 2 && !locked"
          :loading="updatingAccess"
          @click="doLike(article.id)"
          >取消点赞</el-button
        >
        <el-button v-if="loadFailed" @click="loadArticle">重新加载文章</el-button>
      </div>

      <div v-if="article.tagList?.length" class="tags">
        <router-link
          v-for="tag in article.tagList"
          :key="tag.id"
          class="tag-item"
          :to="{ path: '/tags', query: { id: tag.id } }"
          ># {{ tag.name }}</router-link
        >
      </div>

      <!-- 评论 -->
      <div v-if="article.readType === 1 && commentsOpen" id="comment" class="comment-mian">
        <div class="title">评论</div>
        <Comment :articleUserId="article.userId" @posted="refreshAfterComment" />
      </div>
    </main>
    <nav v-if="titles.length" class="directory panel" aria-label="文章目录">
      <h2>
        <el-icon><List /></el-icon>文章目录
      </h2>
      <div ref="toc">
        <button
          v-for="(item, index) in titles"
          :key="item.id"
          :aria-current="active === index ? 'location' : undefined"
          :style="{ paddingLeft: 12 + item.indent * 12 + 'px' }"
          @click="handleNodeClick(item.id)"
        >
          {{ item.title }}
        </button>
      </div>
    </nav>

    <!-- 公众号扫码验证框 -->
    <el-dialog :lock-scroll="false" title="关注公众号验证" center v-model="dialogVisible">
      <div style="text-align: center">
        <div>关注本站公众号</div>
        <div>回复<span style="color: red">【 验证码 】</span>获取验证码</div>
      </div>
      <el-image v-if="defaultSetting.wxOpenImg" class="wxImg" :src="defaultSetting.wxOpenImg">
        <template #error> 加载中<span class="dot">...</span> </template>
      </el-image>

      <el-input v-model="code" @keyup.enter="handleCheckCode" placeholder="请输入验证码"></el-input>
      <template #footer>
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="updatingAccess" @click="handleCheckCode">确 定</el-button>
      </template>
    </el-dialog>

    <image-preview hidden :img="images" />
  </div>
</template>
<script setup name="Article">
import Clipboard from "clipboard";
import { usePreferredReducedMotion } from "@vueuse/core";
import { articleInfo, articleLike, checkCode } from "@/api";
import Comment from "@/components/comment/index.vue";
import imagePreview from "@/components/image-preview/index.vue";

import { useSiteStore } from "@/store/moudel/site.js";
import { useUserStore } from "@/store/moudel/user.js";

const { proxy } = getCurrentInstance();
const siteStore = useSiteStore();
const userStore = useUserStore();
const route = useRoute();
const article = ref({
  category: {},
  comments: [],
  tagList: [],
});
const code = ref(null);
const locked = computed(
  () => !!article.value.id && article.value.readType !== 0 && !article.value.activeReadType,
);
const commentsOpen = computed(() => Number(siteStore.getWebInfo.openComment) === 1);
const updatingAccess = ref(false);
const loadFailed = ref(false);
let loadVersion = 0;
const titles = ref([]);
const images = ref({});
const readTypeList = ref(["", "评论阅读", "点赞阅读", "扫码阅读"]);
const dialogVisible = ref(false);
const active = ref(0);
const articleId = ref(route.params.articleId);
const articleRef = ref();
const toc = ref();
const mobileToc = ref();
const motion = usePreferredReducedMotion();
const fullscreenLoading = ref(true);
const defaultSetting = ref(proxy.$setting);

onMounted(() => window.addEventListener("scroll", onScroll, { passive: true }));
onBeforeUnmount(() => {
  loadVersion++;
  window.removeEventListener("scroll", onScroll);
});

function previewImage(event) {
  if (event.target instanceof HTMLImageElement) {
    images.value = { urls: event.target.currentSrc, time: Date.now() };
  }
}

async function loadArticle() {
  const version = ++loadVersion;
  loadFailed.value = false;
  try {
    const { data } = await articleInfo(articleId.value);
    if (version !== loadVersion) return;
    article.value = data;
    document.title = data.title;
    document.querySelector('meta[name="keywords"]')?.setAttribute("content", data.keywords ?? "");
    document.querySelector('meta[name="description"]')?.setAttribute("content", data.summary ?? "");
  } catch {
    if (version === loadVersion) loadFailed.value = true;
  } finally {
    if (version === loadVersion) fullscreenLoading.value = false;
  }
}

watch(
  () => [article.value.content, locked.value],
  async () => {
    await nextTick();
    const nodes = articleRef.value?.querySelectorAll("h1,h2,h3,h4,h5,h6") ?? [];
    titles.value = Array.from(nodes, (node, index) => {
      node.id = "h" + node.tagName.slice(1) + index;
      return { id: node.id, title: node.innerText, level: Number(node.tagName[1]) };
    });
    const base = Math.min(...titles.value.map((item) => item.level));
    titles.value.forEach((item) => {
      item.indent = item.level - base;
    });
    if (articleRef.value) prepareCodeBlocks();
    onScroll();
  },
);

function hideProtectedBody() {
  article.value = { ...article.value, content: null, contentMd: null, activeReadType: false };
}

// A session change invalidates a previous reader's entitlement.
watch(
  () => userStore.getUserInfo?.id,
  () => {
    if (article.value.readType === 0) return;
    hideProtectedBody();
    loadArticle();
  },
);

function refreshAfterComment() {
  if (locked.value && article.value.readType === 1) loadArticle();
}

loadArticle();

function handleNodeClick(id) {
  if (mobileToc.value) mobileToc.value.open = false;
  document.getElementById(id)?.scrollIntoView({ behavior: motion.value === "reduce" ? "instant" : "smooth" });
}

function onScroll() {
  let index = 0;
  for (const [i, item] of titles.value.entries()) {
    const heading = document.getElementById(item.id);
    if (heading?.getBoundingClientRect().top > 105) break;
    index = i;
  }
  active.value = index;
}

watch(active, (index) => {
  const container = toc.value;
  const button = container?.children[index];
  if (!button) return;
  const top = button.offsetTop;
  if (top < container.scrollTop || top + button.offsetHeight > container.scrollTop + container.clientHeight) {
    container.scrollTop = top - container.clientHeight / 2;
  }
});

// 复制按钮放在 pre 外，保持代码文本和横向滚动彼此独立。
function prepareCodeBlocks() {
  for (const pre of articleRef.value.querySelectorAll("pre")) {
    if (pre.parentElement.classList.contains("code-block")) continue;
    const wrapper = document.createElement("div");
    wrapper.className = "code-block";
    const button = document.createElement("button");
    button.textContent = "复制代码";
    button.onclick = async () => {
      try {
        if (navigator.clipboard) await navigator.clipboard.writeText(pre.textContent);
        else Clipboard.copy(pre.textContent);
        proxy.$modal.msgSuccess("复制成功");
      } catch {
        proxy.$modal.msgError("复制失败，请选中代码后手动复制");
      }
    };
    pre.replaceWith(wrapper);
    wrapper.append(button, pre);
  }
}

async function handleCheckCode() {
  if (updatingAccess.value) return;
  if (!code.value?.trim()) {
    proxy.$modal.msgError("验证码不能为空！");
    return;
  }
  updatingAccess.value = true;
  try {
    await checkCode(code.value.trim());
    dialogVisible.value = false;
    code.value = "";
    await loadArticle();
  } finally {
    updatingAccess.value = false;
  }
}
//格式化时间
function formatDate(value) {
  var dt = new Date(value);
  let year = dt.getFullYear();
  let month = (dt.getMonth() + 1).toString().padStart(2, "0");
  let date = dt.getDate().toString().padStart(2, "0");
  return `${year}-${month}-${date}`;
}
//点赞
async function doLike(id) {
  if (!userStore.getUserInfo) {
    userStore.setLoginFlag(true);
    return;
  }
  if (updatingAccess.value) return;
  updatingAccess.value = true;
  try {
    await articleLike(id);
    if (article.value.isLike) hideProtectedBody();
    await loadArticle();
  } finally {
    updatingAccess.value = false;
  }
}
</script>

<style scoped>
.article-container {
  display: flex;
  align-items: flex-start;
  justify-content: center;
  gap: 24px;
  width: var(--site-width);
  margin: auto;
  padding-top: calc(var(--header-height) + 24px);
}
.article {
  width: 844px;
  max-width: 100%;
  min-width: 0;
  padding: clamp(24px, 4vw, 52px);
  overflow-wrap: anywhere;
}
header {
  padding-bottom: 26px;
  margin-bottom: 28px;
  border-bottom: 1px solid var(--border-line);
}
h1 {
  color: var(--text-color1);
  font-size: clamp(26px, 3vw, 36px);
  line-height: 1.4;
  margin: 14px 0 18px;
}
.meta,
.meta span,
time,
.category,
.directory h2,
.reading-access {
  display: flex;
  align-items: center;
  gap: 7px;
}
.meta,
.category {
  color: var(--muted);
  font-size: 14px;
}
.meta {
  flex-wrap: wrap;
  gap: 10px 20px;
}
.meta strong {
  color: var(--text-color);
}
.category {
  display: inline-flex;
  color: var(--theme-color);
  font-weight: 600;
}
a {
  text-decoration: none;
}
.tags,
.comment-mian {
  margin-top: 32px;
  padding-top: 20px;
  border-top: 1px solid var(--border-line);
}
.title {
  font-weight: 650;
  margin-bottom: 14px;
  font-size: 20px;
}
.box-article > p {
  line-height: 1.85;
}
.reading-access {
  justify-content: space-between;
  flex-wrap: wrap;
  padding: 22px;
  margin-top: 18px;
  background: var(--accent-soft);
  border-radius: 12px;
}
.wxImg {
  display: block;
  margin: 16px auto;
  width: min(240px, 80%);
}
.directory {
  width: 260px;
  flex: none;
  position: sticky;
  top: 88px;
  padding: 20px 14px;
}
.directory h2 {
  font-size: 17px;
  margin: 0 10px 14px;
  color: var(--text-color1);
}
.directory div {
  position: relative;
  max-height: calc(100dvh - 192px);
  overflow-y: auto;
  scrollbar-width: thin;
}
:is(.directory, .mobile-toc) button {
  display: block;
  width: 100%;
  padding: 10px;
  font-size: 14px;
  text-align: left;
  line-height: 1.6;
  overflow-wrap: anywhere;
  background: transparent;
  border: none;
  border-radius: 8px;
  color: var(--text-color);
}
:is(.directory, .mobile-toc) button:hover,
button[aria-current] {
  background: var(--accent-soft);
  color: var(--theme-color);
}
button[aria-current] {
  font-weight: 650;
}
.mobile-toc {
  display: none;
  margin-bottom: 24px;
}
summary {
  cursor: pointer;
  padding: 10px;
  border-radius: 8px;
  background: var(--hover-color);
}
.content {
  font-size: 17px;
  line-height: 1.95;
  color: var(--article-color);
}
.content :deep(:is(h1, h2, h3, h4, h5, h6)),
#comment {
  scroll-margin-top: 88px;
}
.content :deep(:is(h1, h2, h3, h4, h5, h6)) {
  color: var(--text-color1);
  line-height: 1.48;
  margin: 1.8em 0 0.7em;
}
.content :deep(h1) {
  font-size: 1.7em;
}
.content :deep(h2) {
  font-size: 1.45em;
}
.content :deep(> :first-child) {
  margin-top: 0;
}
.content :deep(:is(p, ol, ul)) {
  margin: 1em 0;
}
.content :deep(:is(ol, ul)) {
  padding-left: 1.6em;
}
.content :deep(.hljs-center) {
  text-align: center;
}
.content :deep(a) {
  color: var(--theme-color);
  text-underline-offset: 4px;
}
.content :deep(blockquote) {
  padding: 1px 20px;
  margin: 1.4em 0;
  border-left: 3px solid var(--theme-color);
  background: var(--accent-soft);
  border-radius: 0 10px 10px 0;
}
.content :deep(hr) {
  margin: 2em 0;
  border: none;
  border-top: 1px solid var(--border-line);
}
.content :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 10px;
  cursor: zoom-in;
  vertical-align: middle;
}
.content :deep(table) {
  display: block;
  overflow: auto;
  border-collapse: collapse;
  margin: 1em 0;
  font-size: 0.93em;
  overflow-wrap: normal;
}
.content :deep(:is(td, th)) {
  border: 1px solid var(--border-line);
  padding: 8px 14px;
}
.content :deep(th) {
  white-space: nowrap;
}
.content :deep(th),
.content :deep(tr:nth-child(even)) {
  background: var(--hover-color);
}
.content :deep(:is(pre, code)) {
  font-family: Consolas, Menlo, monospace;
}
.content :deep(:not(pre) > code) {
  font-size: 0.92em;
  padding: 0.14em 0.32em;
  color: var(--theme-color);
  background: var(--accent-soft);
  border-radius: 5px;
}
.content :deep(.code-block) {
  background: #23262d;
  border-radius: 12px;
  margin: 1.4em 0;
  overflow: hidden;
}
.content :deep(.code-block button) {
  display: block;
  margin-left: auto;
  padding: 10px 16px;
  background: transparent;
  border: none;
  color: #cdd8ea;
}
.content :deep(pre) {
  overflow: auto;
  padding: 18px;
  background: #191c23;
  color: #e1e6ee;
  font-size: 15px;
  line-height: 1.7;
}
.content :deep(pre code) {
  padding: 0;
  background: none;
  overflow: visible;
}
@media (max-width: 960px) {
  .directory {
    display: none;
  }
  .mobile-toc {
    display: block;
  }
}
@media (max-width: 640px) {
  .article-container {
    padding-top: calc(var(--header-height) + 14px);
  }
  .article {
    padding: 22px 17px;
  }
  .meta {
    font-size: 13px;
  }
  .content {
    font-size: 16px;
  }
}
</style>
