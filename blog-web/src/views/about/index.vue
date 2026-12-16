<template>
    <div class="about-box container">
        <el-card class="box1">
            <h1 class="title">关于本站</h1>
            <div class="content" v-safe-html="siteStore.getWebInfo.aboutMe" ref="preview" />
        </el-card>

    </div>
</template>
<script setup name='About'>
import { useSiteStore } from "@/store/moudel/site.js";
const siteStore = useSiteStore()
</script>

<style scoped>
.box1 { width: min(94%, 880px); margin-top: calc(var(--header-height) + 24px); padding: clamp(20px, 4vw, 48px); }
.title { font-size: 28px; color: var(--text-color1); }
.content { margin-top: 26px; line-height: 1.9; overflow-wrap: anywhere; color: var(--article-color); }
.content :deep(img) { max-width: 100%; height: auto; border-radius: 12px; }
.content :deep(a) { color: var(--theme-color); }
.content :deep(p) { margin: 1em 0; }
.content :deep(pre) { overflow: auto; }
</style>
