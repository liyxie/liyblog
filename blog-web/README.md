# 用户前台

在本目录用 `npm ci` 安装依赖，`npm run dev` 启动开发服务，`npm test` 运行回归用例，`npm run build` 输出 `dist/`。HTTP 代理见[根目录运行说明](../README.md#本地运行)。门户目前不需要建立聊天连接。

## 修改页面

路由在 `src/router/index.js` 按需加载页面。首页、分类和标签通过 `src/composables/useArticleList.js` 管理当前页、请求失败重试和筛选切换。个人资料由 Pinia 在当前会话内保存，刷新页面后通过后端恢复。展示来自文章、评论或聊天的 HTML 时使用 `v-safe-html`。

## 主题和布局

在顶栏点击太阳切到白蓝主题，点击月亮切回黑灰夜。首次访问默认黑灰夜。刷新时，`src/store/moudel/site.js` 从 localStorage 中 `site` 对象的 `theme` 字段恢复已有的 `light` 或 `dark` 偏好。损坏的偏好回退到黑灰夜。`App.vue` 同步根元素的 `data-theme` 和 Element Plus 使用的 `dark` 类。

在 `src/style.css` 维护颜色与尺寸。页面底色用 `--body-color`，卡片用 `--background-color`，标题、正文和辅助信息分别用 `--text-color1`、`--text-color`、`--muted`。链接和选中态用 `--theme-color` 与 `--accent-soft`，实心按钮使用 `--el-color-primary` 配白色文字。新增页面为固定顶栏预留 `--header-height` 和内容间距。

| 功能 | 主要文件（相对 `src/`） | 交互和数据 |
| --- | --- | --- |
| 站点导航 | `components/layout/Header.vue`、`SideNavBar.vue` | 1050px 及以下使用左侧抽屉。搜索支持 Ctrl / ⌘ + K。主题按钮在两端均可见。 |
| 首页筛选 | `views/home/index.vue`、`FeedNav.vue` | 1120px 及以下收起右栏，760px 及以下从「筛选」打开左侧面板。选择最新、热门、分类或标签会从第一页重新请求。标签超过 10 个可展开。「工具」保留文本处理、`/v1/tool/` 分组外链和随机视频。 |
| 精选文章 | `views/home/FeaturedArticles.vue` | 数据来自 `/v1/` 的 `extra.articles`。无数据时隐藏，单篇时不显示切换按钮。多篇支持左右方向键、触摸滑动和暂停。偏好减少动态效果时默认暂停，滚轮用于页面滚动。 |
| 列表与封面 | `components/ArticleList.vue`、`ArticleCover.vue` | 首页、分类和标签页复用文章列表。封面缺失或加载失败时使用本地 `assets/peaks.svg`。首张轮播图优先加载。 |
| 文章阅读 | `views/article/index.vue` | 目录从已获准展示且经 `v-safe-html` 清理的正文中提取。960px 及以下使用正文上方折叠目录。代码块和宽表格各自滚动。复制代码需要浏览器剪贴板权限。 |
| 消息和二维码 | `router/index.js`、`components/layout/SideTool.vue` | 旧 `/chat` 链接跳转首页。顶栏保留系统通知和评论，浮动工具保留公众号、小程序和回到顶部。即使站点配置开启打赏，阅读页也不展示收款码。 |

聊天页面源码和服务端接口仍保留。隐藏入口只改变门户展示，服务端权限和数据没有调整。文章评论、点赞、公众号扫码解锁仍由后端判断阅读资格。

### 样式验收

1. 运行 `npm test`、`npm run build`，再用配置好开发代理的 `npm run dev` 联调。预览生产包时，需另行提供 `/liy` 接口或模拟响应。
2. 在 390px、768px 和 1440px 下切换主题并刷新。检查导航抽屉、搜索、登录弹窗、工具、分类筛选、分页与空状态。检查长标题和缺图时页面无横向滚动。
3. 检查轮播单篇和多篇，验证切换、暂停及打开文章。检查桌面目录定位、手机折叠目录、代码复制和图片预览，确认长行只在代码或表格内滚动。
4. 分别检查公开和受限文章。未解锁时不展示正文或目录。核对消息中心仍可进入、旧聊天链接回首页、文章没有打赏入口。

设计参考包括 [GitHub Blog](https://github.blog/) 的主推文章和列表层次，以及 [Vite 指南](https://vite.dev/guide/) 的分组导航与阅读目录。

## 文本处理工具

从桌面导航或移动端侧栏的「工具」进入 `/tools`。可以粘贴文本，也可以点击「读取文本文件」导入 UTF-8 编码的 `.txt`、`.json`、`.py`、`.md`、`.csv`、`.log`、`.tsv` 等纯文本文件。导入后，文件内容会替换输入框里的文本，仍可编辑。勾选处理方式后，点击「处理文本」即可查看或复制结果。文件读取和转换都在浏览器内完成。

- **替换换行**将字面量 `\n` 转成实际换行。与 JSON 操作组合时仅替换引号外的 `\n`，保留字符串中的转义。
- **Python 字典转 JSON**支持字符串键、单双引号字符串、十进制数字、嵌套字典、列表、`True`、`False`、`None` 和尾随逗号。示例 `{'启用': True, '列表': [1, None,],}`。元组、集合、非字符串键及任意 Python 表达式会报错。
- **JSON 美化**使用 2 个空格缩进，保留原始数字精度。勾选多项时依次执行替换换行、Python 字典转 JSON、JSON 美化。
