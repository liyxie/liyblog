<script setup lang="ts">
import hljs from "highlight.js/lib/core";
import java from "highlight.js/lib/languages/java";
import xml from "highlight.js/lib/languages/xml";
import highlightPlugin from "@highlightjs/vue-plugin";
import "highlight.js/styles/atom-one-dark.css";
import { getTablePage, preview, download } from "@/api/generate";

defineOptions({
  name: "Generate",
  inheritAttrs: false,
});

hljs.registerLanguage("java", java);
hljs.registerLanguage("xml", xml);
const HighlightCode = highlightPlugin.component;

const { copy } = useClipboard();

const loading = ref(false);
const total = ref(0);

const queryParams = reactive<any>({
  pageNo: 1,
  pageSize: 10,
});

const tabelData = ref<any[]>();

const dialog = reactive({
  title: "",
  visible: false,
  data: {} as Record<string, string>,
  activeName: "domain.java",
});

/** 查询 */
function handleQuery() {
  loading.value = true;
  getTablePage(queryParams)
    .then(({ data }) => {
      tabelData.value = data.records;
      total.value = data.total;
    })
    .finally(() => {
      loading.value = false;
    });
}
/** 复制代码 */
function handleClipboard(text: any) {
  copy(text)
    .then(() => {
      ElMessage.success("复制成功");
    })
    .catch(() => {
      ElMessage.warning("复制失败");
    });
}

async function openPreview(tableName: string) {
  const { data } = await preview(tableName);
  dialog.data = data;
  dialog.activeName = "domain.java";
  dialog.title = "代码预览";
  dialog.visible = true;
}

async function handleDownload(tableName: string) {
  loading.value = true;
  try {
    const { data } = await download(tableName);
    const url = URL.createObjectURL(data);
    const link = document.createElement("a");
    link.href = url;
    link.download = tableName + ".zip";
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  } finally {
    loading.value = false;
  }
}

onMounted(() => {
  handleQuery();
});
</script>

<template>
  <div class="app-container">
    <el-card shadow="never" class="table-container">
      <el-table
        ref="dataTableRef"
        v-loading="loading"
        :data="tabelData"
        highlight-current-row
        stripe
        fit
        max-height="calc(100vh - 280px)"
      >
        <el-table-column label="表名称" align="center">
          <template #default="scope">
            <span>{{ scope.row.name }}</span>
          </template>
        </el-table-column>
        <el-table-column label="表描述" align="center">
          <template #default="scope">
            <span>{{ scope.row.comment }}</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" align="center">
          <template #default="scope">
            <span>{{ scope.row.createTime }}</span>
          </template>
        </el-table-column>
        <el-table-column label="修改时间" align="center">
          <template #default="scope">
            <span>{{ scope.row.updateTime }}</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" align="center">
          <template #default="scope">
            <el-button
              @click="openPreview(scope.row.name)"
              type="primary"
              link
              icon="View"
              v-hasPerm="['system:generate:preview']"
            >
              预览
            </el-button>
            <el-button
              @click="handleDownload(scope.row.name)"
              type="success"
              link
              icon="Download"
              v-hasPerm="['system:generate:download']"
            >
              下载 ZIP
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <pagination
        v-if="total > 0"
        v-model:total="total"
        v-model:page="queryParams.pageNo"
        v-model:limit="queryParams.pageSize"
        @pagination="handleQuery"
      />
    </el-card>
    <!-- 预览弹窗 -->
    <el-dialog
      center
      :title="dialog.title"
      v-model="dialog.visible"
      top="5vh"
      width="80%"
    >
      <el-tabs v-model="dialog.activeName">
        <el-tab-pane
          v-for="(value, key) in dialog.data"
          :label="key.substring(key.lastIndexOf('/') + 1, key.indexOf('.vm'))"
          :name="key.substring(key.lastIndexOf('/') + 1, key.indexOf('.vm'))"
          :key="key"
        >
          <el-scrollbar height="700px">
            <HighlightCode :language="key.endsWith('.xml.vm') ? 'xml' : 'java'" :autodetect="false" :code="value" />
            <el-link
              :underline="false"
              icon="DocumentCopy"
              type="success"
              @click="handleClipboard(value)"
              class="copy"
              >&nbsp;复制</el-link
            >
          </el-scrollbar>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>

  </div>
</template>

<style scoped>
.copy {
  position: absolute;
  top: 20px;
  right: 10px;
}
</style>
