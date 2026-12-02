import type { Component } from "vue";
import type { RouteMeta, RouteRecordRaw } from "vue-router";
import router, { constantRoutes, Layout } from "@/router";
import { listRoutes } from "@/api/menu";

interface ServerRoute {
  name?: string;
  path: string;
  component?: string;
  redirect?: string;
  meta?: RouteMeta;
  children?: ServerRoute[];
}

const views = import.meta.glob<{ default: Component }>("../../views/**/*.vue");

function resolveRoutes(records: ServerRoute[]): RouteRecordRaw[] {
  const result: RouteRecordRaw[] = [];
  for (const record of records) {
    const component = record.component === "Layout" ? Layout : views[`../../views${record.component}.vue`];
    if (!component) continue;
    result.push({
      path: record.path,
      name: record.name,
      meta: record.meta,
      ...(record.redirect ? { redirect: record.redirect } : {}),
      component,
      children: resolveRoutes(record.children ?? []),
    });
  }
  return result;
}

export const usePermissionStore = defineStore("permission", () => {
  const routes = shallowRef<RouteRecordRaw[]>(constantRoutes);
  const loadedToken = ref<string>();
  const mixLeftMenus = shallowRef<RouteRecordRaw[]>([]);
  const removeRoutes: (() => void)[] = [];

  function clearRoutes() {
    for (const remove of removeRoutes.splice(0)) remove();
    routes.value = constantRoutes;
    mixLeftMenus.value = [];
    loadedToken.value = undefined;
  }

  async function loadRoutes(token: string) {
    const { data } = await listRoutes();
    if (token !== localStorage.getItem("accessToken")) return;
    const accessible = resolveRoutes(data);
    clearRoutes();
    for (const route of accessible) removeRoutes.push(router.addRoute(route));
    routes.value = [...constantRoutes, ...accessible];
    loadedToken.value = token;
  }

  function setMixLeftMenus(topMenuPath: string) {
    mixLeftMenus.value = routes.value.find((item) => item.path === topMenuPath)?.children ?? [];
  }

  return { routes, loadedToken, loadRoutes, clearRoutes, mixLeftMenus, setMixLeftMenus };
});
