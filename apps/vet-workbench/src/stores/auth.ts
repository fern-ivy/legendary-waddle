import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useAuthStore = defineStore('auth', () => {
    const token = ref<string>(localStorage.getItem('access_token') || '')
    const tenantId = ref<string>(localStorage.getItem('tenant_id') || '')
    const account = ref<string>(localStorage.getItem('user_account') || '')
    const vetId = ref<number | null>(localStorage.getItem('vet_id') ? Number(localStorage.getItem('vet_id')) : null)
    const vetName = ref<string>(localStorage.getItem('vet_name') || '')
    const hospitalName = ref<string>(localStorage.getItem('hospital_name') || '')

    const setLoginInfo = (newToken: string, newTenantId: string, newAccount?: string) => {
        token.value = newToken
        tenantId.value = newTenantId
        if (newAccount) {
            account.value = newAccount
            localStorage.setItem('user_account', newAccount)
        }
        localStorage.setItem('access_token', newToken)
        localStorage.setItem('tenant_id', newTenantId)
    }

    // 登录后定位当前医生的 vetId / 姓名（通过 userId 反查）
    const setVetInfo = (id: number | null, name: string) => {
        vetId.value = id
        vetName.value = name
        if (id != null) localStorage.setItem('vet_id', String(id))
        if (name) localStorage.setItem('vet_name', name)
    }

    // 医院账号登录后记录医院名称
    const setHospitalInfo = (name: string) => {
        hospitalName.value = name
        localStorage.setItem('hospital_name', name)
    }

    const logout = () => {
        token.value = ''
        tenantId.value = ''
        account.value = ''
        vetId.value = null
        vetName.value = ''
        hospitalName.value = ''
        localStorage.removeItem('access_token')
        localStorage.removeItem('tenant_id')
        localStorage.removeItem('user_account')
        localStorage.removeItem('vet_id')
        localStorage.removeItem('vet_name')
        localStorage.removeItem('hospital_name')
    }

    return { token, tenantId, account, vetId, vetName, hospitalName, setLoginInfo, setVetInfo, setHospitalInfo, logout }
})
