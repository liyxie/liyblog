<template>
  <div>
    <el-dialog title="搜索文章" v-model="dialogFormVisible" width="min(680px, 92vw)">
      <div>
        <el-input v-model="pageData.keyword" @input="inputChage" placeholder="请输入"></el-input>
      </div>

      <div class="tagBox" v-if="!list.length">
        <div class="tag-title">标签搜索</div>
        <div>
          <button @click="handleToTag(tag.id)"
            class="tag-item" v-for="(tag, index) in tagList" :key="index">{{ tag.name }}</button>
        </div>
      </div>
      <!-- 搜索文章 -->
      <el-scrollbar :height="list.length ? 'min(500px, 52vh)' : '0px'">
        <div class="search-article" :key="refKey">
          <div class="item box-shadow-top" v-for="(item, index) in list" :key="index">
            <router-link :to="'/article/' + item.id">
              <span class="xiahuaxian article-title" v-safe-html="item.title"></span>
            </router-link>
            <div class="summary">
              <el-text line-clamp="2" v-safe-html="item.summary" />
            </div>
          </div>
          <!-- 分页按钮 -->
          <sy-pagination v-show="list.length" :pageNo="pageData.pageNo" :pages="pages" @changePage="handlePage" />
        </div>
      </el-scrollbar>
    </el-dialog>
  </div>
</template>

<script setup name="SearchModel">
import { searchArticle, listTagAll } from "@/api";
import { useSiteStore } from "@/store/moudel/site.js";

let timers = null;

const router = useRouter();
const siteStore = useSiteStore();
const pageData = ref({
  pageNo: 1,
  pageSize: 10,
  keyword: "",
});
const pages = ref(0);
const list = ref([]);
const tagList = ref([]);
const refKey = ref(0);

const dialogFormVisible = computed({
  get() {
    return siteStore.getSearchDialogVisible;
  },
  set(value) {
    list.value = [];
    pageData.value.keyword = "";
    siteStore.setSearchDialogVisible(value);
  },
});

function handleToTag(id) {
  siteStore.setSearchDialogVisible(false);
  router.push({ path: "/tags", query: { id: id } });
}
function inputChage(event) {
  clearTimeout(timers);
  timers = setTimeout(() => {
    pageData.value.keyword = event.replace(/\s/g, "");
    if (pageData.value.keyword == "") {
      list.value = [];
      return;
    }
    refKey.value = new Date().getTime();
    pageData.value.pageNo = 1;
    searchArticle(pageData.value).then((res) => {
      list.value = res.data.records;
      pages.value = res.data.pages;
    });
  }, 500); //多久时间内执行一次
}
// 分页
function handlePage(val) {
  pageData.value.pageNo = val;
  fetchArticleList();
}
function fetchArticleList() {
  searchArticle(pageData.value).then((res) => {
    list.value.push(...res.data.records);
    pages.value = res.data.pages;
  });
}
function getTagList() {
  listTagAll().then((res) => {
    tagList.value = res.data;
  });
}

onBeforeUnmount(() => {
  clearTimeout(timers);
  siteStore.setSearchDialogVisible(false);
});

getTagList();
</script>

<style scoped>
.tagBox { margin-top: 20px; }
.tag-title { margin-bottom: 10px; font-weight: 600; }
.item { padding: 18px 6px; border-bottom: 1px solid var(--border-line); overflow-wrap: anywhere; }
a { color: var(--text-color1); font-size: 17px; font-weight: 600; text-decoration: none; }
.summary { margin-top: 8px; line-height: 1.7; }
</style>
