<template>
  <div class="profile panel">
    <div class="user">
      <div class="avatar_wrapper">
        <el-avatar :size="76" :src="webInfo.authorAvatar">{{ webInfo.author?.slice(0, 1) || "L" }}</el-avatar>
      </div>
      <strong class="username">
        {{ webInfo.author }}
        <el-tooltip class="box-item" effect="dark" content="博主" placement="right">
          <svg-icon name="bozhu"></svg-icon>
        </el-tooltip>
      </strong>
      <span class="desc" :title="webInfo.authorInfo">
        {{ webInfo.authorInfo }}
      </span>

      <div class="lianxi">
        <a class="hand-style" title="GitHub" v-show="isShow(3)" :href="webInfo.github">
          <svg-icon name="github" />
        </a>
        <a
          v-show="isShow(4)"
          class="gitee hand-style"
          :href="webInfo.gitee"
          target="_blank"
          title="Gitee"
          rel="noopener noreferrer nofollow"
        >
          <svg-icon name="gitee" />
        </a>
        <a
          v-show="isShow(2)"
          class="qq hand-style"
          :href="'//wpa.qq.com/msgrd?v=3&amp;uin=' + webInfo.qqNumber + '&amp;site=qq&amp;menu=yes'"
          target="_blank"
          title="QQ"
          rel="noopener noreferrer nofollow"
        >
          <svg-icon name="qq" />
        </a>
        <a
          v-show="isShow(1)"
          class="email hand-style"
          :href="'mailto:' + webInfo.email"
          target="_blank"
          title="邮箱"
          rel="noopener noreferrer nofollow"
        >
          <svg-icon name="email" />
        </a>
      </div>
      <!-- 收藏本站 -->
      <div class="collect">
        <el-button class="btn" @click="handleCollect">加入书签</el-button>
      </div>
    </div>
  </div>
</template>
<script setup name="site">
import { useSiteStore } from "@/store/moudel/site.js";
import { storeToRefs } from "pinia"; //引入pinia转换

const { proxy } = getCurrentInstance();

const siteStore = useSiteStore();
const webInfo = storeToRefs(siteStore).getWebInfo;

function isShow(type) {
  return webInfo.value.showList?.includes(type) ?? false;
}
function handleCollect() {
  proxy.$modal.msgSuccess("按 Ctrl + D 将本页加入书签");
}
</script>
<style scoped>
.profile {
  overflow: hidden;
  text-align: center;
  padding-bottom: 20px;
}
.profile::before {
  content: "";
  display: block;
  height: 90px;
  background: repeating-radial-gradient(
      ellipse at 90% 150%,
      transparent 0 10px,
      #ffffff21 11px 12px,
      transparent 13px 18px
    ),
    linear-gradient(120deg, #12396e, #4c8ddc);
}
.user {
  margin: -40px 20px 0;
  overflow-wrap: anywhere;
}
.el-avatar {
  border: 4px solid var(--background-color);
  background: var(--accent-soft);
  color: var(--theme-color);
  font-size: 28px;
}
.username,
.lianxi {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 7px;
}
.username {
  margin: 7px 0;
  font-size: 20px;
  color: var(--text-color1);
}
.desc {
  font-size: 14px;
  line-height: 1.65;
}
.lianxi {
  gap: 20px;
  margin: 14px 0;
}
svg {
  width: 20px;
  height: 20px;
  flex: none;
}
.btn {
  width: 100%;
  height: 36px;
  border: 0;
  background: var(--accent-soft);
  color: var(--theme-color);
}
</style>
