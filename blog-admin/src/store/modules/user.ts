import { loginApi, logoutApi } from "@/api/auth";
import type { LoginData } from "@/api/auth/types";
import { getUserInfoApi } from "@/api/user";
import type { UserInfo } from "@/api/user/types";
import { store } from "@/store";
import { usePermissionStore } from "./permission";
import { useTagsViewStore } from "./tagsView";

function emptyUser(): UserInfo {
  return { roles: [], perms: [], roleId: null, intro: null };
}

export const useUserStore = defineStore("user", () => {
  const user = ref<UserInfo>(emptyUser());

  async function login(credentials: LoginData) {
    const { data: token } = await loginApi(credentials);
    resetToken();
    localStorage.setItem("accessToken", token);
  }

  async function getUserInfo(token: string) {
    const { data } = await getUserInfoApi();
    if (!data || data.roleId == null) throw new Error("无法读取用户角色");
    if (localStorage.getItem("accessToken") === token) {
      user.value = { ...emptyUser(), ...data };
    }
  }

  async function logout() {
    const token = localStorage.getItem("accessToken");
    await logoutApi();
    if (localStorage.getItem("accessToken") === token) resetToken();
  }

  function resetToken() {
    localStorage.removeItem("accessToken");
    user.value = emptyUser();
    usePermissionStore().clearRoutes();
    useTagsViewStore().delAllViews();
  }

  return { user, login, getUserInfo, logout, resetToken };
});

export function useUserStoreHook() {
  return useUserStore(store);
}
