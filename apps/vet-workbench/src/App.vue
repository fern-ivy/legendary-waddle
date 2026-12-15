<template>
  <div class="layout">
    <aside class="sidebar">
      <h2>医院管理端</h2>
      <div class="vet-info" v-if="hospitalName">
        🏥 {{ hospitalName }}
      </div>
      <nav>
        <router-link to="/home">🏠 首页概览</router-link>
        <router-link to="/analytics">📊 运营总览</router-link>
        <router-link to="/patients">🩺 待接诊</router-link>
        <router-link to="/pets">🐾 宠物管理</router-link>
        <router-link to="/users">👥 用户管理</router-link>
        <router-link to="/doctors">👨‍⚕️ 医生管理</router-link>
        <router-link to="/records">📁 电子病历</router-link>
        <router-link to="/drugs">💊 药品登记</router-link>
        <router-link to="/stock">📦 库存管理</router-link>
      </nav>
    </aside>
    <main class="content">
      <router-view></router-view>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'

// 单医院模式：医院名从 localStorage 读取（由自动登录写入）
const hospitalName = ref<string>('')
onMounted(() => {
  hospitalName.value = localStorage.getItem('hospital_name') || ''
})
</script>

<style>
* { box-sizing: border-box; margin: 0; padding: 0; }
body, html, #app { height: 100%; }
.layout { display: flex; height: 100vh; font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', sans-serif; }
.sidebar { width: 220px; background: #304156; color: white; padding: 20px; flex-shrink: 0; display: flex; flex-direction: column; }
.sidebar h2 { font-size: 18px; margin-bottom: 20px; color: #ffffff; font-weight: 600; letter-spacing: 1px; }
.vet-info { background: #263445; border-radius: 6px; padding: 10px 12px; margin-bottom: 16px; font-size: 14px; color: #E8F8F2; }
.sidebar nav { display: flex; flex-direction: column; gap: 10px; flex: 1; }
.sidebar a { color: #bfcbd9; text-decoration: none; padding: 12px 15px; border-radius: 6px; transition: all 0.3s; }
.sidebar a:hover { background: #263445; }
.sidebar a.router-link-active { background: #2E86C1; color: white; font-weight: bold; }
.content { flex: 1; min-height: 0; overflow-y: auto; background: #E8F8F2; padding: 20px; display: flex; flex-direction: column; }
.content > * { flex: 1; min-height: 0; }
</style>
