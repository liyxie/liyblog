# 用户前台

在本目录用 `npm ci` 安装依赖，`npm run dev` 启动开发服务，`npm test` 运行回归用例，`npm run build` 输出 `dist/`。HTTP 代理和聊天室地址请按[根目录运行说明](../README.md)设置。

## 修改页面

路由在 `src/router/index.js` 按需加载页面。首页、分类和标签通过 `src/composables/useArticleList.js` 管理当前页、请求失败重试和筛选切换。个人资料由 Pinia 在当前会话内保存，刷新页面后通过后端恢复。展示来自文章、评论或聊天的 HTML 时使用 `v-safe-html`。

深浅色样式集中在 `src/style.css`。组件可使用 `var(--text-color)` 等已有 CSS 变量；切换主题时同步更新根元素的 `data-theme` 与站点的主题偏好。
