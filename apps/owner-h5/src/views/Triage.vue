<template>
  <div class="triage-page">
    <div class="triage-card">
      <div class="header">
        <h1>🤖 AI 问诊助手</h1>
        <p>描述宠物症状智能分诊推荐科室，也可随时咨询宠物医疗知识</p>
      </div>

      <el-tabs v-model="activeTab" class="tabs">
        <!-- ============ 智能分诊 ============ -->
        <el-tab-pane label="🩺 智能分诊" name="triage">
          <div class="chat-area" ref="triageAreaRef">
            <div class="chat-message ai">
              <div class="avatar">🤖</div>
              <div class="bubble">您好，我是 AI 导诊助手。请选择宠物物种并描述症状（例如：拉肚子、皮肤痒、一直咳嗽），我来为您推荐科室和医生。</div>
            </div>

            <template v-for="(m, i) in triageMsgs" :key="i">
              <div class="chat-message user">
                <div class="bubble">{{ m.question }}</div>
                <div class="avatar">👤</div>
              </div>

              <!-- 思考中 -->
              <div class="chat-message ai" v-if="m.loading">
                <div class="avatar">🤖</div>
                <div class="bubble thinking">正在检索医疗知识库<span class="dot">.</span><span class="dot">.</span><span class="dot">.</span></div>
              </div>

              <!-- 结果 -->
              <div class="chat-message ai" v-else-if="m.result">
                <div class="avatar">🤖</div>
                <div class="bubble result">
                  <div class="result-head">
                    建议挂号：<el-tag type="success" size="large" effect="dark" class="dept-tag">{{ m.result.dept }}</el-tag>
                    <el-tag :type="emergencyType(m.result.emergency)" effect="dark" class="emer-tag">
                      {{ m.result.emergencyLabel }}
                    </el-tag>
                    <el-tag v-if="m.result.degraded" type="info" effect="plain" size="small">规则模式</el-tag>
                    <span class="confidence">置信度 {{ Math.round((m.result.confidence || 0) * 100) }}%</span>
                  </div>

                  <div class="diseases" v-if="m.result.diseases && m.result.diseases.length">
                    <div class="sec-title">疑似疾病（仅供参考）：</div>
                    <el-tag v-for="d in m.result.diseases" :key="d.name" type="warning" effect="plain" class="disease-tag">
                      {{ d.name }} · {{ Math.round((d.score || 0)) }}%
                    </el-tag>
                  </div>

                  <div class="advice" v-if="m.result.advice">💡 {{ m.result.advice }}</div>

                  <div class="doc-line" v-if="m.doctor">
                    👨‍⚕️ 推荐专家：<b>{{ m.doctor }}</b>
                  </div>
                  <div class="doc-line muted" v-else-if="m.insufficient">信息不足，请补充症状描述后再看推荐专家</div>
                  <div class="doc-line muted" v-else>未匹配到专科医生，可前往挂号大厅自选</div>

                  <div class="action">
                    <el-button type="primary" @click="goBooking(m)">去预约挂号</el-button>
                  </div>
                </div>
              </div>

              <!-- 失败 -->
              <div class="chat-message ai" v-else-if="m.error">
                <div class="avatar">🤖</div>
                <div class="bubble error-bubble">⚠️ {{ m.error }}</div>
              </div>
            </template>
          </div>

          <div class="input-area">
            <div class="species-row">
              <span class="species-label">宠物物种：</span>
              <el-radio-group v-model="species" size="small">
                <el-radio-button value="犬">🐕 犬</el-radio-button>
                <el-radio-button value="猫">🐈 猫</el-radio-button>
                <el-radio-button value="其他">🐾 其他</el-radio-button>
              </el-radio-group>
            </div>
            <el-input v-model="symptomInput" placeholder="请描述症状，如：狗狗今天呕吐了三次，还拉血..." size="large"
              @keyup.enter="handleTriage">
              <template #append>
                <el-button type="primary" @click="handleTriage" :disabled="!symptomInput || triageLoading">发送</el-button>
              </template>
            </el-input>
          </div>
        </el-tab-pane>

        <!-- ============ 知识问答 ============ -->
        <el-tab-pane label="💬 知识问答" name="chat">
          <div class="chat-area" ref="chatAreaRef">
            <div class="chat-message ai">
              <div class="avatar">🤖</div>
              <div class="bubble">欢迎咨询宠物医疗知识，比如「狗狗拉番茄酱样血便怎么办」「猫多久打一次疫苗」。回答仅供科普参考，急症请立即就医。</div>
            </div>

            <template v-for="(m, i) in chatMsgs" :key="i">
              <div class="chat-message user">
                <div class="bubble">{{ m.question }}</div>
                <div class="avatar">👤</div>
              </div>
              <div class="chat-message ai">
                <div class="avatar">🤖</div>
                <div class="bubble answer-bubble">
                  <span v-if="m.answer">{{ m.answer }}</span>
                  <span v-else class="thinking">正在思考<span class="dot">.</span><span class="dot">.</span><span class="dot">.</span></span>
                  <span class="cursor" v-if="m.streaming">▍</span>
                </div>
              </div>
            </template>
          </div>

          <div class="input-area">
            <el-input v-model="chatInput" placeholder="输入您的宠物医疗问题..." size="large"
              @keyup.enter="handleChat">
              <template #append>
                <el-button type="primary" @click="handleChat" :disabled="!chatInput || chatLoading">发送</el-button>
              </template>
            </el-input>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { http } from '@petclinic/shared'

const router = useRouter()

const activeTab = ref('triage')

/* ---------------- 智能分诊 ---------------- */
interface DiseaseHint { name: string; dept?: string; score: number }
interface TriageResult {
  dept: string
  confidence: number
  emergency: number
  emergencyLabel: string
  diseases: DiseaseHint[]
  advice: string
  degraded: boolean
}
interface TriageMsg {
  question: string
  loading?: boolean
  error?: string
  result?: TriageResult
  doctor?: string
  vetId?: number | null
  insufficient?: boolean
}

/** 信息不足：置信度低（<60%）或疑似疾病全部 0%，此时不推荐医生 */
const isInsufficient = (r: TriageResult) => {
  const scores = (r.diseases || []).map((d) => d.score || 0)
  const noSignal = scores.length === 0 || scores.every((s) => s <= 0)
  return (r.confidence || 0) < 0.6 || noSignal
}

const species = ref('犬')
const symptomInput = ref('')
const triageLoading = ref(false)
const triageMsgs = ref<TriageMsg[]>([])
const triageAreaRef = ref<HTMLElement | null>(null)

// 医生列表（真实数据，按专长匹配推荐）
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

const findVetBySpecialty = (keyword: string) => {
  const hit = vets.value.find((v) =>
    (v.specialties || []).some((s: string) => s.includes(keyword))
  )
  if (hit) {
    return { id: hit.id as number, name: `${hit.realName}（${hit.title}）` }
  }
  return null
}

const matchVetForDept = (dept: string): { doctor: string; vetId: number | null } => {
  const keyword = dept === '内科' ? '内' : dept.replace('科', '')
  const hit = findVetBySpecialty(keyword)
  if (hit) return { doctor: hit.name, vetId: hit.id }
  const fallback = findVetBySpecialty('内')
    || (vets.value.length > 0 ? {
      id: vets.value[0].id as number,
      name: `${vets.value[0].realName}（${vets.value[0].title}）`,
    } : null)
  if (fallback) return { doctor: fallback.name, vetId: fallback.id }
  return { doctor: '', vetId: null }
}

/** 紧急程度 → 标签颜色：1 红 / 2 橙 / 3 黄 / 4 绿 */
const emergencyType = (level: number) => {
  return ({ 1: 'danger', 2: 'warning', 3: 'warning', 4: 'success' } as Record<number, string>)[level] || 'info'
}

const scrollBottom = (el: HTMLElement | null) => {
  nextTick(() => { if (el) el.scrollTop = el.scrollHeight })
}

const handleTriage = async () => {
  const text = symptomInput.value.trim()
  if (!text || triageLoading.value) return

  triageMsgs.value.push({ question: `${species.value === '其他' ? '' : species.value + '：'}${text}`, loading: true })
  symptomInput.value = ''
  triageLoading.value = true
  scrollBottom(triageAreaRef.value)

  const msg = triageMsgs.value[triageMsgs.value.length - 1]
  try {
    const res = await fetch('/ai/triage', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Tenant-ID': 't001' },
      body: JSON.stringify({ symptom: text, species: species.value }),
    })
    const body = await res.json()
    if (body.code === 0 && body.data) {
      msg.result = body.data
      msg.insufficient = isInsufficient(body.data)
      if (!msg.insufficient) {
        const m = matchVetForDept(body.data.dept || '内科')
        msg.doctor = m.doctor
        msg.vetId = m.vetId
      } else {
        msg.doctor = ''
        msg.vetId = null
      }
    } else {
      msg.error = body.message || '分诊服务暂不可用，请稍后再试'
    }
  } catch (e) {
    msg.error = 'AI 问诊服务未启动或网络错误，请联系管理员'
  } finally {
    msg.loading = false
    triageLoading.value = false
    scrollBottom(triageAreaRef.value)
  }
}

const goBooking = (m: TriageMsg) => {
  if (m.vetId) {
    sessionStorage.setItem('triage_recommend_vet', String(m.vetId))
  }
  router.push('/home/booking')
}

/* ---------------- 知识问答（SSE 流式） ---------------- */
interface ChatMsg { question: string; answer: string; streaming?: boolean }

const chatInput = ref('')
const chatLoading = ref(false)
const chatMsgs = ref<ChatMsg[]>([])
const chatAreaRef = ref<HTMLElement | null>(null)

const handleChat = async () => {
  const text = chatInput.value.trim()
  if (!text || chatLoading.value) return

  chatMsgs.value.push({ question: text, answer: '', streaming: true })
  chatInput.value = ''
  chatLoading.value = true
  const msg = chatMsgs.value[chatMsgs.value.length - 1]
  scrollBottom(chatAreaRef.value)

  try {
    const res = await fetch('/ai/chat', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Tenant-ID': 't001' },
      body: JSON.stringify({ question: text, species: species.value === '其他' ? undefined : species.value }),
    })
    if (!res.ok || !res.body) throw new Error('stream error')

    // 解析 SSE 流：event: delta / done / error + data: ...
    const reader = res.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    for (;;) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      const blocks = buffer.split('\n\n')
      buffer = blocks.pop() || ''
      for (const block of blocks) {
        const evLine = block.split('\n').find((l) => l.startsWith('event:'))
        const dataLine = block.split('\n').find((l) => l.startsWith('data:'))
        if (!evLine || !dataLine) continue
        const ev = evLine.slice(6).trim()
        const data = dataLine.slice(5)
        if (ev === 'delta') {
          msg.answer += data === '[DONE]' ? '' : data
          scrollBottom(chatAreaRef.value)
        } else if (ev === 'error') {
          msg.answer += '\n⚠️ 回答中断，请稍后重试'
        }
      }
    }
  } catch (e) {
    if (!msg.answer) msg.answer = '⚠️ AI 问诊服务未启动或网络错误，请联系管理员'
  } finally {
    msg.streaming = false
    chatLoading.value = false
    scrollBottom(chatAreaRef.value)
  }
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
  padding: 25px 25px 5px;
  border-bottom: 1px solid #ebeef5;
  text-align: center;
}
.header h1 { font-size: 22px; color: #303133; margin-bottom: 8px; }
.header p { color: #909399; font-size: 14px; }

.tabs { flex: 1; display: flex; flex-direction: column; overflow: hidden; }
.tabs :deep(.el-tabs__content) { flex: 1; overflow: hidden; display: flex; flex-direction: column; }
.tabs :deep(.el-tab-pane) { flex: 1; display: flex; flex-direction: column; overflow: hidden; }

.chat-area {
  flex: 1;
  padding: 25px;
  overflow-y: auto;
  background: #f9fbfc;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.chat-message { display: flex; align-items: flex-start; gap: 12px; }
.chat-message.user { justify-content: flex-end; }

.avatar {
  width: 40px; height: 40px; background: #eef5ff; border-radius: 50%;
  display: flex; justify-content: center; align-items: center;
  font-size: 20px; flex-shrink: 0;
}

.bubble {
  max-width: 75%;
  padding: 12px 18px;
  border-radius: 12px;
  font-size: 15px;
  line-height: 1.6;
}
.chat-message.ai .bubble {
  background: #fff; border: 1px solid #ebeef5; border-top-left-radius: 4px;
  color: #303133; box-shadow: 0 2px 8px rgba(0,0,0,0.02);
}
.chat-message.user .bubble {
  background: #2b7cff; color: #fff; border-top-right-radius: 4px;
}

.thinking { color: #909399; display: flex; align-items: center; }
.dot { animation: blink 1.4s infinite both; font-weight: bold; font-size: 18px; line-height: 1; }
.dot:nth-child(2) { animation-delay: 0.2s; }
.dot:nth-child(3) { animation-delay: 0.4s; }
@keyframes blink { 0% { opacity: 0.2; } 20% { opacity: 1; } 100% { opacity: 0.2; } }

.cursor { display: inline-block; color: #409eff; animation: blink 0.8s infinite both; }

.result { background: #f0f9eb !important; border-color: #c2e7b0 !important; }
.error-bubble { background: #fef0f0 !important; border-color: #fbc4c4 !important; color: #c45656 !important; }
.result-head { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; }
.dept-tag { font-weight: bold; font-size: 16px; }
.emer-tag { font-weight: bold; }
.confidence { color: #909399; font-size: 13px; }

.diseases { margin-top: 10px; }
.sec-title { color: #909399; font-size: 13px; margin-bottom: 6px; }
.disease-tag { margin: 0 6px 4px 0; }

.advice { margin-top: 10px; color: #606266; font-size: 14px; }
.doc-line { margin-top: 10px; font-size: 14px; color: #303133; }
.doc-line.muted { color: #c0c4cc; }
.action { margin-top: 15px; text-align: right; }

.answer-bubble { white-space: pre-wrap; }

.input-area {
  padding: 15px 20px 20px;
  border-top: 1px solid #ebeef5;
  background: #fff;
  border-bottom-left-radius: 16px;
  border-bottom-right-radius: 16px;
}
.species-row { display: flex; align-items: center; margin-bottom: 10px; }
.species-label { color: #909399; font-size: 13px; margin-right: 8px; }
</style>
