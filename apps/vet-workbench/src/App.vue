<template>
  <div class="layout">
    <aside class="sidebar">
      <h2>医生工作台</h2>
      <div class="vet-info" v-if="authStore.vetName">
        👨‍⚕️ {{ authStore.vetName }}
      </div>
      <nav>
        <router-link to="/home">🏠 首页概览</router-link>
        <router-link to="/patients">📋 待接诊患者</router-link>
        <router-link to="/workbench">🩺 接诊台</router-link>
        <router-link to="/records">📁 电子病历</router-link>
      </nav>
      <div class="logout" @click="handleLogout">退出登录</div>
    </aside>
    <main class="content">
      <router-view></router-view>
    </main>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useAuthStore } from './stores/auth'

const authStore = useAuthStore()
const router = useRouter()

const handleLogout = () => {
  authStore.logout()
  router.push('/login')
}
</script>

<style>
* { box-sizing: border-box; margin: 0; padding: 0; }
body, html, #app { height: 100%; }
.layout { display: flex; height: 100vh; font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', sans-serif; }
.sidebar { width: 220px; background: #304156; color: white; padding: 20px; flex-shrink: 0; display: flex; flex-direction: column; }
.sidebar h2 { font-size: 18px; margin-bottom: 20px; }
.vet-info { background: #263445; border-radius: 6px; padding: 10px 12px; margin-bottom: 16px; font-size: 14px; color: #e6f4ff; }
.sidebar nav { display: flex; flex-direction: column; gap: 10px; flex: 1; }
.sidebar a { color: #bfcbd9; text-decoration: none; padding: 12px 15px; border-radius: 6px; transition: all 0.3s; }
.sidebar a:hover { background: #263445; }
.sidebar a.router-link-active { background: #409eff; color: white; font-weight: bold; }
.logout { margin-top: 20px; padding: 12px 15px; color: #f56c6c; cursor: pointer; border-radius: 6px; text-align: center; }
.logout:hover { background: #263445; }
.content { flex: 1; overflow-y: auto; background: #f0f2f5; padding: 20px; }
</style>
