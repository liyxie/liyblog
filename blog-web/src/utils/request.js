import axios from 'axios'
import { getToken } from '@/utils/cookie'
import { useUserStore } from '@/store/moudel/user.js'

const service = axios.create({
    baseURL: import.meta.env.VITE_APP_BASE_API,
    timeout: 36000,
})

service.interceptors.request.use(config => {
    const token = getToken()
    if (token) config.headers.Authorization = token
    return config
})

function expireSession(config) {
    // 晚到的旧请求不能清除刚登录的新账号。
    if (config?.headers?.Authorization === getToken()) {
        useUserStore().clearSession(true)
    }
}

service.interceptors.response.use(response => {
    const result = response.data
    if (result.code === 200) return result
    if (result.code === 401) expireSession(response.config)
    if (response.config.url !== '/oauth/wechat/is_login') {
        ElMessage.error(result.message || '请求失败')
    }
    return Promise.reject(new Error(result.message || '请求失败'))
}, error => {
    if (error.response?.status === 401) expireSession(error.config)
    return Promise.reject(error)
})

export default service
