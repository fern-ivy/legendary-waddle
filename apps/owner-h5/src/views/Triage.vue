<template>
  <div class="triage-page">
    <div class="triage-card">
      <div class="header">
        <h1>🤖 AI 智能分诊助手</h1>
        <p>请详细描述宠物的症状，AI 将为您推荐最合适的科室</p>
      </div>

      <!-- 聊天展示区 -->
      <div class="chat-area">
        <div class="chat-message ai">
          <div class="avatar">🤖</div>
          <div class="bubble">您好，我是 AI 导诊助手。请问您的宠物哪里不舒服？（例如：拉肚子、皮肤痒、一直咳嗽）</div>
        </div>

        <div class="chat-message user" v-if="userSymptom">
          <div class="bubble">{{ userSymptom }}</div>
          <div class="avatar">👤</div>
        </div>

        <!-- AI 思考中动画 -->
        <div class="chat-message ai" v-if="isThinking">
          <div class="avatar">🤖</div>
          <div class="bubble thinking">
            正在检索医疗知识库<span class="dot">.</span><span class="dot">.</span><span class="dot">.</span>
          </div>
        </div>

        <!-- AI 诊断结果 -->
                <div class="chat-message ai" v-if="resultDept">
          <div class="avatar">🤖</div>
          <div class="bubble result">
            根据您的描述，建议挂号：
            <el-tag type="success" size="large" effect="dark" class="dept-tag">{{ resultDept }}</el-tag>
            <div style="margin-top: 10px; color: #606266; font-size: 14px;">
              👨‍⚕️ 推荐专家：<b>{{ resultDoctor }}</b>
            </div>
            <div class="action">
              <!-- 跳转到挂号页时，带上推荐医生参数 -->
              <el-button type="primary" @click="goBooking">去预约挂号</el-button>
            </div>
          </div>
        </div>
      </div>

      <!-- 输入区 -->
      <div class="input-area">
        <el-input 
          v-model="symptomInput" 
          placeholder="请输入宠物症状，如：狗狗今天呕吐了三次，没有食欲..."
          size="large"
          @keyup.enter="handleTriage"
        >
          <template #append>
            <el-button type="primary" @click="handleTriage" :disabled="!symptomInput || isThinking">发送</el-button>
          </template>
        </el-input>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { http } from '@petclinic/shared'

const router = useRouter()

const symptomInput = ref('')
const userSymptom = ref('')
const isThinking = ref(false)
const resultDept = ref('')
const resultDoctor = ref('')
const resultVetId = ref<number | null>(null)

// 医生列表（真实数据，用于按专长匹配推荐）
const vets = ref<any[]>([])

const fetchVets = async () => {
  try {
    const res: any = await http.get('/vet/vets', { params: { pageNum: 1, pageSize: 50 } })
    if (res.code === 0) {
      vets.value = res.data?.records || []
    }
  } catch (e) {
    // 医生列表失败时走兜底
  }
}

// 按专长匹配医生
const findVetBySpecialty = (keyword: string) => {
  const hit = vets.value.find((v) =>
    (v.specialties || []).some((s: string) => s.includes(keyword))
  )
  if (hit) {
    return { id: hit.id, name: `${hit.realName}（${hit.title}）`, dept: (hit.specialties || []).join('/') }
  }
  return null
}

// 按症状关键词匹配科室（皮肤科/内科/外科/影像科）
const matchDeptBySymptom = (text: string): string => {
  // 皮肤科：皮肤、瘙痒、掉毛、红疹、脱毛、皮屑、真菌、耳螨
  if (/(皮肤|痒|掉毛|脱毛|红疹|皮疹|皮屑|真菌|癣|耳螨|湿疹)/.test(text)) return '皮肤科'
  // 外科：骨折、外伤、伤口、手术、腿、外伤、扭伤、脱臼、肿瘤切除
  if (/(骨折|外伤|伤口|手术|扭伤|脱臼|摔|撞|夹伤|缝针)/.test(text)) return '外科'
  // 影像科：拍片、B超、X光、CT、检查（影像相关）
  if (/(拍片|b超|x光|ct|影像|检查|dr|超声)/.test(text)) return '影像科'
  // 内科（含呼吸道、消化道等全身性疾病）：咳嗽、喷嚏、流鼻涕、发烧、呼吸、呕吐、腹泻、食欲、精神差、抽搐等
  if (/(咳嗽|咳|喷嚏|流鼻涕|鼻涕|发烧|发热|呼吸|喘|呕吐|吐|腹泻|拉稀|拉肚子|食欲|不吃|精神|抽搐|癫痫|尿血|便血|黄疸|贫血)/.test(text)) return '内科'
  // 默认归内科（全身性、未明确症状先看内科）
  return '内科'
}

const handleTriage = () => {
  if (!symptomInput.value) return

  userSymptom.value = symptomInput.value
  symptomInput.value = ''
  resultDept.value = ''
  resultDoctor.value = ''
  resultVetId.value = null
  isThinking.value = true

  // 模拟 AI 思考时间
  setTimeout(() => {
    isThinking.value = false
    const text = userSymptom.value.toLowerCase()
    let match: { id: number; name: string; dept: string } | null = null

    const dept = matchDeptBySymptom(text)
    // 用科室关键词去匹配医生专长（"内科"直接匹配，避免 replace 误删）
    const keyword = dept === '内科' ? '内' : dept.replace('科', '')
    match = findVetBySpecialty(keyword)

    if (match) {
      resultDept.value = match.dept
      resultDoctor.value = match.name
      resultVetId.value = match.id
    } else {
      // 没有对应专长医生时，兜底给内科医生；再没有则提示去挂号大厅
      const fallback = findVetBySpecialty('内') || (vets.value.length > 0 ? {
        id: vets.value[0].id,
        name: `${vets.value[0].realName}（${vets.value[0].title}）`,
        dept: (vets.value[0].specialties || []).join('/') || '全科',
      } : null)
      if (fallback) {
        resultDept.value = fallback.dept
        resultDoctor.value = fallback.name
        resultVetId.value = fallback.id
      } else {
        resultDept.value = '全科'
        resultDoctor.value = '请前往挂号大厅选择医生'
      }
    }
  }, 1200)
}

const goBooking = () => {
  // 跳转挂号页，带上推荐医生 id（如有）
  if (resultVetId.value) {
    sessionStorage.setItem('triage_recommend_vet', String(resultVetId.value))
  }
  router.push('/home/booking')
}

onMounted(fetchVets)
</script>

<style scoped>
.triage-page {
  padding: 40px;
  display: flex;
  justify-content: center;
}

.triage-card {
  width: 100%;
  max-width: 800px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.05);
  display: flex;
  flex-direction: column;
  height: calc(100vh - 120px); /* 撑满可视区域 */
}

.header {
  padding: 25px;
  border-bottom: 1px solid #ebeef5;
  text-align: center;
}
.header h1 { font-size: 22px; color: #303133; margin-bottom: 8px; }
.header p { color: #909399; font-size: 14px; }

.chat-area {
  flex: 1;
  padding: 25px;
  overflow-y: auto;
  background: #f9fbfc;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.chat-message {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.chat-message.user {
  justify-content: flex-end;
}

.avatar {
  width: 40px;
  height: 40px;
  background: #eef5ff;
  border-radius: 50%;
  display: flex;
  justify-content: center;
  align-items: center;
  font-size: 20px;
  flex-shrink: 0;
}

.bubble {
  max-width: 70%;
  padding: 12px 18px;
  border-radius: 12px;
  font-size: 15px;
  line-height: 1.6;
}

.chat-message.ai .bubble {
  background: #fff;
  border: 1px solid #ebeef5;
  border-top-left-radius: 4px;
  color: #303133;
  box-shadow: 0 2px 8px rgba(0,0,0,0.02);
}

.chat-message.user .bubble {
  background: #2b7cff;
  color: #fff;
  border-top-right-radius: 4px;
}

.thinking { color: #909399; display: flex; align-items: center; }
.dot { animation: blink 1.4s infinite both; font-weight: bold; font-size: 18px; line-height: 1; }
.dot:nth-child(2) { animation-delay: 0.2s; }
.dot:nth-child(3) { animation-delay: 0.4s; }
@keyframes blink { 0% { opacity: 0.2; } 20% { opacity: 1; } 100% { opacity: 0.2; } }

.result { background: #f0f9eb !important; border-color: #c2e7b0 !important; }
.dept-tag { margin: 0 5px; font-weight: bold; font-size: 16px; }
.action { margin-top: 15px; text-align: right; }

.input-area {
  padding: 20px;
  border-top: 1px solid #ebeef5;
  background: #fff;
  border-bottom-left-radius: 16px;
  border-bottom-right-radius: 16px;
}
</style>