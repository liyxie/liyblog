import { takeCallbackToken } from '@/utils/session.js'
import { setToken } from '@/utils/cookie.js'

import { createRouter, createWebHistory } from "vue-router";
import { useSiteStore } from "@/store/moudel/site.js";
import layout from '@/components/layout/index.vue'

const callbackToken = takeCallbackToken(window.location, window.history)
if (callbackToken) setToken(callbackToken)

const routes = [
    {
        path: "/",
        component: layout,
        meta: {
            title: "liy-技术分享的平台"
        },
        children: [
            {
                path: "/",
                component: () => import("@/views/home/index.vue"),
                meta: {
                    title: "liy-技术分享的平台"
                }
            },
            {
                path: "/article/:articleId",
                component: () => import("@/views/article/index.vue"),
            },
            {
                path: "newposts",
                component: () => import("@/views/article/Add.vue"),
            },
            {
                path: "/archive",
                component: () => import("@/views/archive/index.vue"),
                meta: {
                    title: "文章归档"
                }
            },
            {
                path: "/category",
                component: () => import("@/views/article/ByFilter.vue"),
                props: { kind: "category" },
                meta: {
                    title: "文章分类"
                }
            },
            {
                path: "/tags",
                component: () => import("@/views/article/ByFilter.vue"),
                props: { kind: "tag" },
                meta: {
                    title: "文章标签"
                }
            },
            {
                path: "/hot",
                component: () => import("@/views/search/Hot.vue"),
            },
            {
                path: "/say",
                component: () => import("@/views/say/index.vue"),
            },
            {
                path: "/message",
                component: () => import("@/views/message/index.vue"),
                meta: {
                    title: "留言墙"
                }
            },
            {
                path: "/about",
                component: () => import("@/views/about/index.vue"),
                meta: {
                    title: "关于本站"
                }
            },
            {
                path: "/link",
                component: () => import("@/views/link/index.vue"),
                meta: {
                    title: "友情链接"
                }
            },
            {
                path: "/software",
                component: () => import("@/views/software/index.vue"),
                meta: {
                    title: "开源软件"
                }
            },
            {
                path: "/tools",
                component: () => import("@/views/tools/index.vue"),
                meta: {
                    title: "工具 · 文本处理"
                }
            },
            {
                path: "/chat",
                redirect: "/",
            },
            {
                path: "/msg",
                component: () => import("@/views/notice/index.vue"),
                meta: {
                    title: "消息"
                }
            },
            {
                path: "/user",
                component: () => import("@/views/user/index.vue"),
                meta: {
                    title: "个人中心"
                }
            },
            {
                path: "/calendar",
                component: () => import("@/views/calendar/index.vue"),
                meta: {
                    title: "事件日历"
                }
            },
        ],
    },
    {
        path: "/:catchAll(.*)",
        name: "NotFound",
        component: () => import("@/views/404/index.vue"),
    }
];

const router = createRouter({
    routes,
    history: createWebHistory(),
    scrollBehavior: (to, from, savedPosition) => savedPosition || { top: 0 },

});

router.beforeEach((to, from, next) => {
    if (to.meta.title) {
        document.title = to.meta.title
    }
    const siteStore = useSiteStore()
    siteStore.setSearchDialogVisible(false)
    siteStore.setNavBarDialogVisible(false)
    next()
})
export default router;
