<template>
  <div
    class="link-main container"
    v-sy-loading="fullscreenLoading"
  >
    <el-card class="link-content">
      <h1>友情链接</h1>
      <h3 class="directory1">
        友链列表
        <span class="num"> {{ linkList.length }} 条</span>
        <span class="num">以下友链仅是时间排序，不分先后</span>
      </h3>
      <div class="links">
        <div class="linksItem" v-for="item in linkList" :key="item.id">
          <a class="item" target="_blank" :href="item.url">
            <div class="avatarItem">
              <img v-lazy="item.avatar" :key="item.avatar" />
            </div>
            <div class="item-content">
              <span class="name">{{ item.name }}</span>
              <div class="info">{{ item.info }}</div>
            </div>
          </a>
        </div>
      </div>
      <div class="condition">
        <div class="title">
          <h3 class="directory2">申请条件</h3>
        </div>
        <div class="condition-info">
          <div>🍅不接受贵站承接任何广告</div>
          <div>🎄先友后链，申请前请先提前做好本站友情链接</div>
          <div>💖稳定更新，每月至少发布1篇 原创 文章</div>
          <div>
            🍧凡内容污秽、暴力的、广告挂马的、违背社会主义核心价值观的勿扰
          </div>
        </div>
      </div>
      <div class="infoBox">
        <div style="display: flex; position: relative">
          <h3 class="directory2">申请格式</h3>
          <div class="btn-box hand-style" @click="openDialog">
            <svg-icon name="add"></svg-icon>
            加入友链
          </div>
        </div>

        <div class="site">
          <span>博客名称：{{ siteStore.getWebInfo.name }}</span>
          <span>博客简介：{{ siteStore.getWebInfo.summary }}</span>
          <span>
            博客头像:
            <a :href="siteStore.getWebInfo.logo" target="_blank">
              {{ siteStore.getWebInfo.logo }}
            </a>
          </span>
          <span>
            博客地址:
            <a :href="siteStore.getWebInfo.webUrl" target="_blank">
              {{ siteStore.getWebInfo.webUrl }}
            </a>
          </span>
        </div>
      </div>
      <div class="delTips">
        <div class="title">
          <h3 class="directory2">无法访问或单方面取消❌</h3>
        </div>
        <div class="delTips-info">
          不定时排查，长期不更新文章、无法访问或单方面取消，将会移除链接，恕不告知🧐
        </div>
      </div>
    </el-card>

    <el-dialog
      class="dialog"
      :title="!showTips ? '申请友链' : '友情提示'"
      center
      v-model="dialogFormVisible"
      :lock-scroll="false"
    >
      <div v-if="showTips">
        申请友链之前请确保贵站点已经添加了本站点的友链，否则申请之后会被删除！
      </div>

      <el-form v-else :model="form" :rules="rules" ref="formRef">
        <el-form-item
          label="网站名称"
          :label-width="formLabelWidth"
          prop="name"
        >
          <el-input v-model="form.name" autocomplete="off"></el-input>
        </el-form-item>
        <el-form-item
          label="网站简介"
          :label-width="formLabelWidth"
          prop="info"
        >
          <el-input v-model="form.info" autocomplete="off"></el-input>
        </el-form-item>
        <el-form-item label="网站地址" :label-width="formLabelWidth" prop="url">
          <el-input v-model="form.url" autocomplete="off"></el-input>
        </el-form-item>
        <el-form-item
          label="网站头像"
          :label-width="formLabelWidth"
          prop="avatar"
        >
          <el-input v-model="form.avatar" autocomplete="off"></el-input>
        </el-form-item>
        <el-form-item
          label="邮箱地址"
          :label-width="formLabelWidth"
          prop="email"
        >
          <el-input v-model="form.email" autocomplete="off"></el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogFormVisible = false">取 消</el-button>
          <el-button v-if="showTips" type="primary" @click="showTips = false"
            >确 定</el-button
          >
          <el-button v-else type="primary" @click="handleAddLink"
            >确 定</el-button
          >
        </div>
      </template>
    </el-dialog>
  </div>
</template>
<script setup name="Link">
import { listLink, addLink } from "@/api/link";
import { useSiteStore } from "@/store/moudel/site.js";

const siteStore = useSiteStore();
const { proxy } = getCurrentInstance();
const linkList = ref([]);
const dialogFormVisible = ref(false);
const showTips = ref(false);
const form = ref({});
const formLabelWidth = ref("80px");
const rules = ref({
  name: [{ required: true, message: "请输入网站名称", trigger: "blur" }],
  info: [{ required: true, message: "请输入网站简介", trigger: "blur" }],
  url: [{ required: true, message: "请输入网站地址", trigger: "blur" }],
  avatar: [{ required: true, message: "请输入网站头像", trigger: "blur" }],
  email: [{ required: true, message: "请输入邮箱地址", trigger: "blur" }],
});
const formRef = ref();
const fullscreenLoading = ref(true);

/**打开表单 */
function openDialog() {
  form.value = {};
  showTips.value = true;
  dialogFormVisible.value = true;
}
/**提交 */
function handleAddLink() {
  formRef.value.validate((valid) => {
    if (valid) {
      addLink(form.value).then((res) => {
        dialogFormVisible.value = false;
        proxy.$modal.msgSuccess("提交成功，请等待审核");
      });
    } else {
      console.log("error submit!!");
      return false;
    }
  });
}
onMounted(() => {
  listLink()
    .then((res) => {
      linkList.value = res.data;
    })
    .finally(() => (fullscreenLoading.value = false));
});
</script>
<style scoped>
.link-content { width: min(94%, 1050px); margin-top: calc(var(--header-height) + 24px); padding: clamp(18px, 3vw, 40px); line-height: 1.8; overflow-wrap: anywhere; }
h1 { font-size: 28px; }
h3 { margin: 24px 0 12px; }
.num { font-weight: 400; font-size: 13px; color: var(--muted); margin-left: 8px; }
.links { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(260px,100%),1fr)); gap: 12px; }
a { text-decoration: none; color: var(--theme-color); }
.item { display: flex; align-items: center; gap: 12px; background: var(--hover-color); border-radius: 12px; padding: 16px; color: var(--text-color1); }
.item:hover { color: var(--theme-color); background: var(--accent-soft); }
.avatarItem img { display: block; width: 50px; height: 50px; object-fit: cover; border-radius: 50%; }
.name { font-weight: 650; }
.info, .condition-info, .site, .delTips-info { font-size: 15px; color: var(--text-color); }
.item-content { min-width: 0; }
.info { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.btn-box { margin: 24px 0 12px auto; color: var(--theme-color); }
.btn-box svg { width: 18px; height: 18px; vertical-align: middle; }
.site { display: grid; background: var(--accent-soft); border-radius: 12px; padding: 18px; }
</style>
