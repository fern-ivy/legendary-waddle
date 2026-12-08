import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useAuthStore = defineStore('auth', () => {
    const token = ref<string>(localStorage.getItem('access_token') || '')
    const tenantId = ref<string>(localStorage.getItem('tenant_id') || '')
    const account = ref<string>(localStorage.getItem('user_account') || '')
    const realName = ref<string>(localStorage.getItem('user_name') || '')

    const setLoginInfo = (newToken: string, newTenantId: string, newAccount?: string, newName?: string) => {
        token.value = newToken
        tenantId.value = newTenantId
        if (newAccount) {
            account.value = newAccount
            localStorage.setItem('user_account', newAccount)
        }
        if (newName) {
            realName.value = newName
            localStorage.setItem('user_name', newName)
        }
        localStorage.setItem('access_token', newToken)
        localStorage.setItem('tenant_id', newTenantId)
    }

    const logout = () => {
        token.value = ''
        tenantId.value = ''
        account.value = ''
        realName.value = ''
        localStorage.removeItem('access_token')
        localStorage.removeItem('tenant_id')
        localStorage.removeItem('user_account')
        localStorage.removeItem('user_name')
    }

    return { token, tenantId, account, realName, setLoginInfo, logout }
})
