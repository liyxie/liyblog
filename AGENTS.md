# AGENTS.md

在本仓库协作时使用中文。首次启动、部署和兼容性验收见 [README.md](README.md) 与 [维护记录](note/maintenance.md)。

## 开发规范
1. 代码开发修改需留痕，维护项目 AGENTS.md 和 README.md ;
2. AGENTS.md 可创建在各个功能模块的目录下，针对该功能模块说明;

## 线上部署

- 生产环境在东京腾讯云，通过 SSH 登录 `aiagent@43.163.241.223`，使用 Windows 密钥 `"$env:USERPROFILE\.ssh\id_ed25519_win"`。当前网站域名是 `www.liy1900.icu`，管理后台使用 `admin.liy1900.icu`。HTTP API 由门户按 `/liy` 转发，WebSocket 使用门户上的 `/webSocket`。
- 后端镜像为 `liy-blog/backend:<版本>`，前端网关镜像为 `liy-blog/gateway:<版本>`。发布时以源码版本与生产环境标识组成新镜像标签，使用独立 `/opt/liy-blog/<版本>/` 目录保存对应源码及 Docker 构建文件。使用现有 `docker/.env` 的域名、反向代理和资源限制配置，构建新标签后再更新 `blog` 与 `gateway` 服务。
- Docker Compose 项目 `liy-blog` 的 `liy-blog_default` 网络连接后端、网关和现有 Redis。MySQL 由单独的 Compose 项目管理，网络为 `mysql_default`，服务别名为 `mysql`。后端加入博客和 MySQL 网络。Nginx Proxy Manager 使用 `nginxpm_default` 网络，门户网关加入该网络并使用 `liy-blog-gateway` 别名。Redis 是需保留的现有容器，博客 Compose 更新不应删除它。
- 复用现有生产 `application-prod.yml`、上传文件目录和日志目录。服务器上的 Compose `.env`、生产配置、上传文件与日志保存在 `/opt/liy-blog/06019c7/docker/`。更新和回滚时继续挂载这些目录。回滚需选用上一版本镜像标签与其 Compose 配置。使用 `docker compose up -d --wait` 核对后端、网关健康，不要重建数据库或清除持久化数据。
- 上线前核对域名的 DNS、TLS 和 Nginx Proxy Manager 路由是否一致。当前生产网站 `www.liy1900.icu` 与后台 `admin.liy1900.icu` 均已配置代理和 TLS。
- 系统文件存储配置 `b_system_file_config` 的 Qiniu URL 使用 `www.img.liy1900.icu`。该名称需要在 DNS 中指向 Qiniu 控制台显示的 CNAME，并启用 HTTPS 证书。当前 DNS 将其解析到博客服务器，Qiniu 图片 URL 尚未公网验收。不要把 Qiniu 上传 URL 改成指向博客服务器的本地 `/img/`。
- 当前网关源码为 `aecbaa2`，镜像标签为 `aecbaa2-icu`，发布目录为 `/opt/liy-blog/aecbaa2-icu/`。本次上线门户双主题、导航和阅读页重构，隐藏聊天室和打赏入口。后端运行 `7d122f6-icu`。回滚网关使用 `/opt/liy-blog/3d8d900-icu/docker/compose.yaml` 和 `liy-blog/gateway:3d8d900-icu`，该版本已包含工具页。
- 当前 Compose 单独使用 `BLOG_GATEWAY_IMAGE_TAG` 指定网关版本，默认值为 `aecbaa2-icu`，后端读取 `BLOG_IMAGE_TAG`。发布前用 `docker compose config --images` 核对两个标签。仅更新或回滚网关时使用 `docker compose up -d --wait --no-deps gateway`，继续指定项目 `liy-blog` 和上述生产 `.env`。发布后更新当前版本和回滚目标。
- 首次连接检查命令为 `ssh -i "$env:USERPROFILE\.ssh\id_ed25519_win" aiagent@43.163.241.223 "whoami; id"`。

## 项目结构

| 路径 | 职责 |
| --- | --- |
| `blog/liy-server` | Spring Boot 启动器，入口为 `com.liy.Application`，负责启动 Netty 和心跳 |
| `blog/liy-common` | 共享业务、实体、DTO、VO、MyBatis Mapper、权限配置、策略和 `DataEvent` |
| `blog/liy-web` | 门户 API、文章和用户业务、聊天室与 WebSocket 握手 |
| `blog/liy-admin` | 后台管理 API、系统配置及生成器使用的 Beetl 模板 |
| `blog/liy-generate` | 从现有 MySQL 业务库读取表结构，预览和下载生成代码 |
| `blog/liy-quartz` | Quartz 任务管理、调度和执行日志 |
| `blog-admin` | Vue 3、Vite、Element Plus、Pinia 和 TypeScript 管理后台 |
| `blog-web` | Vue 3、Vite、Element Plus、Pinia 和 JavaScript 用户前台 |

本地若有 `uniapp-blog/`，它是由根 `.gitignore` 排除的 uni-app 项目。页面和平台配置分别见该目录的 `pages.json` 与 `manifest.json`。

## 开发与验证

| 工作目录 | 安装或构建 | 本地运行 | 测试与检查 |
| --- | --- | --- | --- |
| `blog/` | `mvn clean package` | `java -jar liy-server/target/liy-blog.jar` | `mvn clean package "-DskipTests=false"` |
| `blog-admin/` | `pnpm install --frozen-lockfile`，`pnpm build` 或 `pnpm build:prod` | `pnpm dev` | `pnpm typecheck`、`pnpm test` |
| `blog-web/` | `npm ci`，`npm run build` | `npm run dev`，构建后可用 `npm run preview` | `npm test` |

- 后端以 Java 17 为编译目标，使用 Spring Boot 3.3.3。普通打包默认跳过测试。`mvn clean install` 会安装到本地 Maven 仓库，`-pl liy-web -am` 可在 `blog/` 内选中门户 API 模块及其依赖一起构建。
- 管理后台的 `preinstall` 强制使用 pnpm。`package.json` 声明 `pnpm@10.20.0` 和 Node.js `>=18.12.0`，当前 README 记录的验证环境为 Node.js 22。`pnpm lint:eslint`、`pnpm lint:prettier` 和 `pnpm lint:stylelint` 会修改文件。Husky 在提交前运行 `lint-staged`，并用 Commitlint 校验提交消息。`pnpm commit` 调用 Commitizen。
- 本地联调先启动后端，再访问两个前端。门户会请求站点配置，管理后台会在登录后加载用户资料和权限菜单。两个前端都输出到各自的 `dist/`。

## 后端配置与开发入口

- `blog/liy-common/src/main/resources/application.yml` 默认启用 `dev`，数据库、Redis、Sa-Token 和端口配置在同目录的 `application-dev.yml`。联调使用现有 MySQL 开发库副本和 Redis，业务库应已有用户、角色菜单、站点、文件存储和 Quartz 任务表。当前工作区没有业务库初始化 SQL。生产启动使用工作目录下的 `config/application-prod.yml` 与 `SPRING_PROFILES_ACTIVE=prod`，父 POM 排除了打包时的 `application-prod.yml`。
- HTTP 默认端口为 `8800`，上下文路径为 `/liy`。Knife4j 在 `/liy/doc.html`，Druid 在 `/liy/druid/`。开发环境分别通过 `KNIFE4J_USERNAME`、`KNIFE4J_PASSWORD` 和 `DRUID_LOGIN_USERNAME`、`DRUID_LOGIN_PASSWORD` 配置访问凭据。管理登录使用业务库账号和图形验证码，第三方登录配置见 `application-dev.yml` 中的 `QQ_*`、`WEIBO_*`、`GITHUB_*` 和 `GITEE_*`。
- 按现有 Controller、Service、Mapper 分层修改。共享 Mapper 接口在 `liy-common` 的 `com.liy.mapper`，XML 在 `src/main/resources/mapper/`，由 MyBatis-Plus 加载。调整资源布局时检查 `blog/pom.xml` 的 Maven 资源复制配置。列表分页沿用 `MybatisPlusConfig` 中的分页拦截器。
- HTTP 业务响应通常使用 `ResponseResult`，包含 `code`、`message` 和 `data`，业务成功码为 `200`。代码生成由 `liy-generate` 的 `GenerateController` 处理，模板位于 `blog/liy-admin/src/main/resources/beetl-back-end/`，下载成功时返回 ZIP。
- 认证与角色权限沿用 Sa-Token，开发配置的 token 默认有效期为 `7200` 秒。限流使用 `@AccessLimit` 和 Redis，业务或操作日志沿用已有 AOP 注解。跨域配置见 `MyCorsFilter`，已有事件流程通过 `DataEventPublisherService` 发布 `DataEvent`，由 `DataListener` 处理。
- 文章搜索沿用 `SearchStrategyContext`，当前实现为 MySQL。文件上传和删除沿用 `FileUploadStrategyContext`，支持本地、七牛、阿里云 OSS 和腾讯云 COS，存储方式由后台配置选择。本地目录优先读取存储配置，缺省读取 `file.upload-folder`，开发配置的单文件和请求体上传上限均为 `50MB`。
- `POST /system/file/upload` 返回的 `data.url` 用于预览或插入编辑器，`data.path` 用于保存存储相对路径。修改这类接口时同时检查两个前端的调用，并保留读取历史完整 URL 的兼容行为。
- 聊天的 Netty 服务独立监听 `8801`，本地前台联调使用 `/webSocket`。客户端通过已登录的 HTTP 会话调用 `POST /v1/im/socketTicket`，再用 30 秒内单次有效的票据握手。发送和撤回走 HTTP，服务端在提交成功后推送。心跳和读空闲清理由 `liy-server` 启动器及 `liy-web` 的 `com.liy.im` 处理。
- `logback-spring.xml` 位于 `liy-common` 的资源目录，日志写入 Java 进程工作目录下的 `logs/info.log` 和 `logs/error.log`，按日期轮转。

## 前端配置与开发入口

- 门户双主题、组件分工和回归清单见 [blog-web/README.md](blog-web/README.md#主题和布局)。沿用 Pinia 的 `site.theme`，由 `App.vue` 同步根节点和 Element Plus 的深色模式。首页与分类、标签页共用 `ArticleList.vue`，首页筛选由 `views/home/FeedNav.vue` 在桌面和抽屉中复用。
- 当前门户隐藏聊天室与打赏，旧 `/chat` 地址跳回首页。消息通知仍依赖 `api/im.js`，文章扫码验证仍使用公众号图片。验收时分开检查这些入口。
- 门户的 `/tools` 文本处理页位于 `blog-web/src/views/tools/`，桌面入口在 `Header.vue`，移动入口在 `SideNavBar.vue`。首页侧栏的「工具」也链接到 `/tools`，另从 `/v1/tool/` 加载分组外链。发布前检查两个导航入口和 `/tools` 直达，运行 `blog-web/tests/text-transform.test.js` 覆盖换行、Python 字典转换与 JSON 美化。

- 两个前端各自用 `VITE_APP_PORT` 设置开发端口，管理后台默认 `3000`，门户默认 `8000`。本地联调可在各自的 `.env.development.local` 设置 `VITE_APP_BASE_API=/api` 与 `VITE_APP_API_URL=http://127.0.0.1:8800/liy`。Vite 代理会去掉本地 API 前缀再转发。单独联调聊天模块时另设 `VITE_APP_WEBSOCKET_API=ws://127.0.0.1:8801/webSocket`。管理后台可通过 `VITE_MOCK_DEV_SERVER` 启用 Mock。
- 两端使用 `src/api/` 与各自的 `src/utils/request.*` 封装请求。管理后台从 localStorage 的 `accessToken` 读取 token，用户前台从 `token` Cookie 读取，两端均发送 `Authorization` 请求头。业务或 HTTP `401` 只影响对应请求使用的会话，管理后台跳转登录，门户清理会话。
- 两端的 Vite 配置包含 Vue API、Element Plus 和组件自动导入。管理后台的动态菜单与路由权限见 `src/plugins/permission.ts` 和 `src/store/modules/permission.ts`，样式还使用 UnoCSS。门户用户资料在 Pinia 中按会话维护，页面刷新后通过后端恢复。
- 门户路由见 `blog-web/src/router/index.js`。首页、分类和标签的列表分页沿用 `src/composables/useArticleList.js`，用户内容的 HTML 展示使用现有 `v-safe-html` 指令。日历组件使用 `vue-cal` v5。
- 生产构建读取各自的 `.env.production`。用户前台使用 History 路由，部署时将页面请求回退到它的 `index.html`。管理后台使用 Hash 路由。HTTP API、静态文件和 WebSocket 按各自的路由转发，HTTPS 页面使用带 Upgrade 转发的 `wss://` 聊天地址。
