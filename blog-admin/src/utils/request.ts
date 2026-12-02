import axios, { InternalAxiosRequestConfig } from "axios";
import { useUserStoreHook } from "@/store/modules/user";
import router from "@/router";

function sessionExpired(sentToken: unknown) {
  const currentToken = localStorage.getItem("accessToken");
  if (currentToken && currentToken === sentToken) {
    const route = router.currentRoute.value;
    useUserStoreHook().resetToken();
    if (route.path !== "/login") {
      void router.replace({ path: "/login", query: { redirect: route.fullPath } });
    }
    ElMessage.warning("当前会话已过期，请重新登录");
  }
  return Promise.reject(new Error("当前会话已过期"));
}

// 创建 axios 实例
const service = axios.create({
  baseURL: import.meta.env.VITE_APP_BASE_API,
  timeout: 50000,
  headers: { "Content-Type": "application/json;charset=utf-8" },
});

// 请求拦截器
service.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    const accessToken = localStorage.getItem("accessToken");
    if (accessToken) {
      config.headers.Authorization = accessToken;
    }
    return config;
  },
  (error: any) => {
    return Promise.reject(error);
  }
);

// 响应拦截器
service.interceptors.response.use(
  async (response) => {
    let payload = response.data;
    if (payload instanceof Blob) {
      if (payload.type.includes("json")) {
        payload = JSON.parse(await payload.text());
      } else if (payload.type === "application/zip" || payload.type === "application/octet-stream") {
        return response;
      } else {
        ElMessage.error("下载失败，接口返回了非压缩文件");
        throw new Error("下载响应格式错误");
      }
    }
    const { code, message } = payload ?? {};
    if (code == 200) {
      return payload;
    }
    // 响应数据为二进制流处理(Excel导出)
    if (response.data instanceof ArrayBuffer) {
      return response;
    }
    // token 过期,重新登录
    if (code === 401) return sessionExpired(response.config.headers.Authorization);

    ElMessage.error(message || "系统出错");
    return Promise.reject(new Error(message || "Error"));
  },
  (error: any) => {
    if (error.response?.status === 401) return sessionExpired(error.config?.headers.Authorization);
    let { message } = error;
    if (message === "Network Error") {
      message = "后端接口连接异常";
    } else if (message.includes("timeout")) {
      message = "系统接口请求超时";
    } else if (message.includes("Request failed with status code")) {
      message = "系统接口" + message.substr(message.length - 3) + "异常";
    }
    ElMessage.error(message || "系统出错");
    return Promise.reject(error);
  }
);

// 导出 axios 实例
export default service;
