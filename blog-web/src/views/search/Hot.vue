<template>
  <div class="hotSearchMain container">
    <div class="box">
      <!-- <div class="nav">
        <div class="siteBox">
          <svg-icon :name="svgList[selectSite]"></svg-icon>
          <el-icon
            @click="dialogVisible = true"
            class="hand-style"
            style="vertical-align: -10px !important"
            ><CaretBottom
          /></el-icon>
        </div>
        <el-input
          class="input"
          v-model="text"
          placeholder="请输入内容"
          @keyup.enter="handleCommit"
        ></el-input>
        <div class="searchCommit hand-style" @click="handleCommit">
          <i class="iconfont icon-search"></i>
        </div>
      </div> -->
      <div class="hot">
        <div class="xianbao">
          <div class="title">
            <a href="http://new.xianbao.fun" target="_blank">
              <span>线报热搜</span>
            </a>
          </div>
          <ul>
            <li
              v-for="(item, index) in xianbaoList"
              class="hand-style"
              style="margin-bottom: 2px;"
              :key="index"
              @click="go('http://new.xianbao.fun' + item.url)"
            >
              <span class="index">
                {{ index + 1 }}
              </span>
              <span>{{ item.title }}</span>
            </li>
          </ul>
        </div>
        <div class="doying">
          <div class="title">
            <span>抖音热搜</span>
          </div>
          <ul>
            <li
              v-for="(item, index) in doyingList"
              class="hand-style"
              :key="index"
              @click="go(item.url)"
            >
              <span class="index">
                {{ index + 1 }}
              </span>
              <span>{{ item.title }}</span>
            </li>
          </ul>
        </div>
        <div class="weibo">
          <div class="title">
            <span>微博热搜</span>
          </div>
          <ul>
            <li
              v-for="(item, index) in weiboList"
              class="hand-style"
              :key="index"
              @click="go(item.url)"
            >
              <span class="index">
                {{ index + 1 }}
              </span>
              <span>{{ item.keyword }}</span>
            </li>
          </ul>
        </div>
        <div class="baidu">
          <div class="title">
            <span>百度热搜</span>
          </div>
          <ul>
            <li
              v-for="(item, index) in baiduList"
              class="hand-style"
              :key="index"
              @click="go(item.url)"
            >
              <span class="index">
                {{ index + 1 }}
              </span>
              <span>{{ item.keyword }}</span>
            </li>
          </ul>
        </div>

        <div class="zhihu">
          <div class="title">
            <span>知乎热搜</span>
          </div>
          <ul>
            <li
              v-for="(item, index) in zhihuList"
              class="hand-style"
              :key="index"
              @click="go(item.url)"
            >
              <span class="index">
                {{ index + 1 }}
              </span>
              <span>{{ item.keyword }}</span>
            </li>
          </ul>
        </div>
        <div class="csdn">
          <div class="title">
            <span>CSDN热搜</span>
          </div>
          <ul>
            <li
              v-for="(item, index) in csdnList"
              class="hand-style"
              :key="index"
              @click="go(item.url)"
            >
              <span class="index">
                {{ index + 1 }}
              </span>
              <span>{{ item.keyword }}</span>
            </li>
          </ul>
        </div>
        <div class="toutiao">
          <div class="title">
            <span>头条热搜</span>
          </div>
          <ul>
            <li
              v-for="(item, index) in toutiaoList"
              class="hand-style"
              :key="index"
              @click="go(item.url)"
            >
              <span class="index">
                {{ index + 1 }}
              </span>
              <span>{{ item.keyword }}</span>
            </li>
          </ul>
        </div>
      </div>
    </div>
    <el-dialog
      :lock-scroll="false"
      title="切换搜索引擎"
      v-model="dialogVisible"
      width="30%"
      center
    >
      <el-radio-group v-model="tabPosition" style="margin-bottom: 30px">
        <el-radio-button
          v-for="(item, index) in siteList"
          :key="index"
          :label="item"
          :value="index"
          ></el-radio-button
        >
      </el-radio-group>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取 消</el-button>
          <el-button type="primary" @click="handleClose">确 定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>
<script setup name='Hot'>
import { getHot } from "@/api";

const { proxy } = getCurrentInstance();
// 热榜
const baiduList = ref([]);
const xianbaoList = ref([])
const weiboList = ref([]);
const zhihuList = ref([]);
const doyingList = ref([])
const csdnList = ref([]);
const toutiaoList = ref([]);

const text = ref(null);
// 搜索引擎
const siteList = ref([
  "百度",
  "谷歌",
  "知乎",
  "Csdn",
  "码云",
  "Github",
  "哔哩哔哩",
]);
const dialogVisible = ref(false);
const tabPosition = ref(0);
const selectSite = ref(0);
const svgList = ref([
  "baidu",
  "chrome",
  "zhihu",
  "csdn",
  "gitee",
  "github",
  "bili",
]);
const searchUrl = ref([
  "https://www.baidu.com/s?&wd=",
  "https://www.google.com/search?q=",
  "https://www.zhihu.com/search?type=content&q=",
  "https://so.csdn.net/so/search?spm=1000.2115.3001.4498&q=",
  "https://search.gitee.com/?skin=rec&type=repository&q=",
  "https://github.com/search?q=",
  "https://search.bilibili.com/all?keyword=",
]);

function color(index) {
  if (index == 0) {
    return "color:red";
  }
  if (index == 1) {
    return "color:#ea9518";
  }
  if (index == 2) {
    return "color:#1296db";
  }
}
function go(url) {
  window.location.href = url;
  // window.open(url);
}
// 搜索
function handleCommit() {
  if (!text.value) {
    proxy.$modal.msgWarning("请输入搜索内容");
    return;
  }
  window.open(searchUrl.value[selectSite.value] + text.value, "_blank");
}
function handleClose() {
  dialogVisible.value = false;
  selectSite.value = tabPosition.value;
  proxy.$modal.msgSuccess("切换成功");
}

getHot("xianbao").then((res) => {
  xianbaoList.value = res.data;
});
getHot("baidu").then((res) => {
  baiduList.value = res.data.data;
});
getHot("weibo").then((res) => {
  weiboList.value = res.data.data;
});
getHot("zhihu").then((res) => {
  zhihuList.value = res.data.data;
});
getHot("csdn").then((res) => {
  csdnList.value = res.data.data;
});
getHot("doying").then((res) => {
  doyingList.value = res.data.data;
});
getHot("toutiao").then((res) => {
  toutiaoList.value = res.data.data;
});
</script>
<style scoped>
.box { width: var(--site-width); margin-top: calc(var(--header-height) + 24px); }
.hot { display: grid; grid-template-columns: repeat(auto-fit,minmax(min(340px, 100%),1fr)); gap: 20px; align-items: start; }
.hot > div {
  min-width: 0; background: var(--background-color); box-shadow: var(--shadow);
  border: 1px solid var(--border-line); border-radius: var(--radius); padding: 20px;
}
.title { padding-bottom: 14px; margin-bottom: 8px; font-size: 18px; color: var(--text-color1); font-weight: bold; border-bottom: 1px solid var(--border-line); }
.title a { text-decoration: none; color: inherit; }
ul { max-height: 510px; overflow: auto; scrollbar-width: thin; }
li { display: flex; gap: 12px; padding: 10px 8px; border-radius: 8px; font-size: 15px; line-height: 1.6; overflow-wrap: anywhere; }
li:hover { color: var(--theme-color); background: var(--hover-color); }
.index { flex: 0 0 24px; font-variant-numeric: tabular-nums; color: var(--muted); text-align: center; }
li:nth-child(-n+3) .index { color: var(--theme-color); font-weight: 700; }
</style>
