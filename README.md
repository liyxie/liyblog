# Liy Blog

Liy Blog 包含一个 Vue 3 博客前台、一个 TypeScript 管理后台和一个 Spring Boot 服务。前台提供文章、分类、标签、评论和个人日历，支持[黑灰夜和白蓝主题](blog-web/README.md#主题和布局)。聊天室和打赏入口已隐藏，旧的 `/chat` 地址会跳转到首页。导航栏的[文本处理工具](blog-web/README.md#文本处理工具)支持换行符替换、Python 字典转 JSON 和 JSON 美化。后台负责内容审核、站点配置、资源、缓存监控和定时任务。

## 本地运行

后端需要 JDK 17 或更高版本、Maven、现有 MySQL 业务库和 Redis。仓库当前没有可从零初始化业务数据的 SQL 脚本。首次联调请使用自己的开发库副本，确认其中已有用户、角色菜单、网站和文件存储配置。后端会从现有任务表装载 Quartz 任务。

在仓库根目录执行下列命令。PowerShell 示例中的环境变量请替换为本机值，凭据可以通过 IDE 的运行环境设置。

```powershell
cd blog
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:SPRING_DATASOURCE_URL = "jdbc:mysql://127.0.0.1:3306/liy?serverTimezone=Asia/Shanghai"
$env:SPRING_DATASOURCE_USERNAME = "你的开发库用户"
$env:SPRING_DATASOURCE_PASSWORD = "你的开发库密码"
$env:SPRING_DATA_REDIS_HOST = "127.0.0.1"
$env:SPRING_DATA_REDIS_PORT = "6379"
mvn clean package
java -jar liy-server/target/liy-blog.jar
```

Redis 设置了密码时，同时设置 `SPRING_DATA_REDIS_PASSWORD`。开发环境配置见 `blog/liy-common/src/main/resources/application-dev.yml`。HTTP 默认监听 8800，应用路径为 `/liy`，聊天服务单独监听 8801。日志写入启动目录下的 `logs/`。接口文档在 `/liy/doc.html`；使用开发配置访问时可设置 `KNIFE4J_USERNAME`、`KNIFE4J_PASSWORD`。Druid 监控对应 `/liy/druid/` 及 `DRUID_LOGIN_USERNAME`、`DRUID_LOGIN_PASSWORD`。

两个前端分别在各自目录创建 `.env.development.local`。下面的 HTTP 配置让 Vite 把本地 `/api` 请求转发到后端 `/liy`，避免误连历史部署。如需单独联调保留的聊天模块，再设置 WebSocket 地址。

```dotenv
VITE_APP_BASE_API=/api
VITE_APP_API_URL=http://127.0.0.1:8800/liy
# 仅联调聊天模块时使用
VITE_APP_WEBSOCKET_API=ws://127.0.0.1:8801/webSocket
```

| 应用 | 工作目录 | 安装 | 启动 | 默认地址 |
| --- | --- | --- | --- | --- |
| 管理后台 | `blog-admin` | `pnpm install --frozen-lockfile` | `pnpm dev` | http://localhost:3000 |
| 用户前台 | `blog-web` | `npm ci` | `npm run dev` | http://localhost:8000 |

本轮验证环境为 Node.js 22、pnpm 10.20、npm 10、Maven 3.8.1 和 JDK 21；Java 编译目标为 17。管理后台登录使用现有库中的账号和图形验证码。OAuth 登录需在相应平台登记回调地址，并配置对应的 `GITEE_*`、`GITHUB_*`、`QQ_*` 或 `WEIBO_*` 环境变量。

## 构建与验证

| 工作目录 | 命令 | 结果 |
| --- | --- | --- |
| `blog` | `mvn clean package "-DskipTests=false"` | 运行回归测试，并生成 `liy-server/target/liy-blog.jar` |
| `blog-admin` | `pnpm typecheck`、`pnpm test`、`pnpm build` | TypeScript 检查、交互逻辑测试和静态产物 `dist/` |
| `blog-web` | `npm test`、`npm run build` | 主题、文章分页、会话和文本处理回归测试及静态产物 `dist/` |

Maven 普通打包默认跳过测试。父 POM 负责 Java 版本、测试依赖和资源复制，只有 `liy-server` 生成可直接启动的 Spring Boot JAR。前端生产构建使用各自的 `.env.production` 和本地覆盖文件。用户前台使用 History 路由，部署时将页面请求回退到前台的 `index.html`。管理后台使用 Hash 路由。HTTP API 与静态文件使用独立转发规则。聊天服务保留支持 Upgrade 的反向代理，连接 `wss://` 聊天地址。

**升级已有生产部署时**，将自己的 `application-prod.yml` 放在 Java 进程工作目录下的 `config/` 中，并设置 `SPRING_PROFILES_ACTIVE=prod`。Spring Boot 启动时从该目录读取配置。生产配置文件已从 Maven 资源复制中排除，替换旧 JAR 前请先准备好外部配置。

## 模块与接口

| 路径 | 职责 |
| --- | --- |
| `blog/liy-server` | Spring Boot 启动入口 `com.liy.Application`，启动 Netty 与心跳 |
| `blog/liy-common` | 实体与 DTO、共享服务、MyBatis Mapper、认证、存储策略和 DataEvent 事件 |
| `blog/liy-web` | 门户 API、文章与用户业务、聊天和 WebSocket 握手 |
| `blog/liy-admin` | 管理 API、系统配置和生成器使用的 Beetl 模板 |
| `blog/liy-generate` | 读取当前业务库表元数据，预览并下载源码 ZIP |
| `blog/liy-quartz` | Quartz 任务管理、调度与执行日志 |
| `blog-admin/src` | TypeScript API、Pinia、动态路由、管理页面 |
| `blog-web/src` | JavaScript API、会话、按需加载的页面与共享分页逻辑 |

HTTP 接口通常返回 `ResponseResult`，业务成功码为 `200`。生成器下载成功时返回 ZIP 字节流。管理端从 localStorage 的 `accessToken` 读取凭据，用户端从 `token` Cookie 读取，两端都通过 `Authorization` 请求头调用后端。保留的聊天模块在已登录的 HTTP 会话中申请 30 秒、单次使用的票据，再建立 WebSocket 连接。聊天消息的发送和撤回走 HTTP，提交成功后才推送。

当前仓库实现了 MySQL 文章搜索。本地、七牛、阿里云和腾讯云存储通过策略选择。本地上传优先使用后台配置的目录，缺省读取 `file.upload-folder`。媒体域名、对象存储桶和对应凭据需与选定策略一致。

文件上传接口 `POST /system/file/upload` 的成功响应中，`data.url` 用于预览或插入编辑器，`data.path` 是存储相对路径。两个前端与此接口应一起升级。读取历史数据时仍支持完整 URL，存量文件路径迁移由管理员另行发起。

## 当前门户部署

2026-12-16 已部署用户端门户提交 `aecbaa2`。生产网关镜像为 `liy-blog/gateway:aecbaa2-icu`，服务通过现有 Nginx Proxy Manager 路由提供网站和后台。后端继续使用 `liy-blog/backend:7d122f6-icu`，未更动 Redis、MySQL、上传目录、日志或生产配置。上一门户镜像 `liy-blog/gateway:3d8d900-icu` 保留回滚用途。发布记录和验收结果见[维护记录](note/maintenance.md#2026-12-16-门户发布)。

本轮改动的兼容性说明与联调步骤见[维护记录](note/maintenance.md)。
