import { defineStore } from "pinia";

import { removeToken } from '@/utils/cookie.js'

export const useUserStore = defineStore('user', {
    state: () => ({
        loginFlag: false,
        userInfo: null
    }),
    getters: {
        getLoginFlag() {
            return this.loginFlag
        },
        getUserInfo() {
            return this.userInfo
        },
    },
    actions: {
        clearSession(promptLogin = false) {
            removeToken()
            this.userInfo = null
            this.loginFlag = promptLogin
        },
        setLoginFlag(value) {
            this.loginFlag = value
        },
        setUserInfo(value) {
            this.userInfo = value
        },
    },
})
