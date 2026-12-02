import router from "@/router";
import { useUserStore, usePermissionStore } from "@/store";
import NProgress from "@/utils/nprogress";

export function setupPermission() {
  let pending: { token: string; load: Promise<void> } | undefined;

  router.beforeEach(async (to) => {
    NProgress.start();
    const token = localStorage.getItem("accessToken");
    const login = { path: "/login", query: { redirect: to.fullPath }, replace: true };
    if (!token) return to.path === "/login" || login;
    if (to.path === "/login") return "/";

    const permissions = usePermissionStore();
    if (!pending && permissions.loadedToken === token) return to.matched.length > 0 || "/404";

    const user = useUserStore();
    if (pending?.token !== token) {
      const load = user.getUserInfo(token).then(() => permissions.loadRoutes(token));
      pending = { token, load };
    }
    try {
      await pending.load;
    } catch {
      if (localStorage.getItem("accessToken") === token) user.resetToken();
      return localStorage.getItem("accessToken") ? to.fullPath : login;
    } finally {
      if (pending?.token === token) pending = undefined;
    }
    return { path: to.path, query: to.query, hash: to.hash, replace: true };
  });
  router.afterEach(() => NProgress.done());
  router.onError(() => NProgress.done());
}
