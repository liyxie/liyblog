import request from "@/utils/request";
import { AxiosPromise } from "axios";
import { CaptchaResult, LoginData } from "./types";

/**
 * 登录API
 *
 * @param data {LoginData}
 * @returns
 */
export function loginApi(data: LoginData): AxiosPromise<string> {
  return request({
    url: "/login",
    method: "post",
    data,
  });
}

/**
 * 注销API
 */
export function logoutApi() {
  return request({
    url: "/logout",
    method: "get",
  });
}

/**
 * 获取验证码
 */
export function getCaptchaApi(): AxiosPromise<CaptchaResult> {
  return request({
    url: "/verify",
    method: "get",
  });
}
