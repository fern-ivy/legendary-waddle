<template>
  <div class="pet-detail-page">
    <!-- 返回 -->
    <div class="back-bar">
      <el-button text @click="router.back()">← 返回档案列表</el-button>
    </div>

    <div v-loading="loading">
      <template v-if="pet">
        <!-- 头部卡片 -->
        <div class="pet-hero">
          <div class="avatar" @click="triggerAvatarUpload">
            <img v-if="pet.avatarUrl" :src="pet.avatarUrl" class="avatar-img" alt="头像" />
            <span v-else class="avatar-text">{{ (pet.name || '宠').charAt(0) }}</span>
            <div class="avatar-hint">点击换头像</div>
          </div>
          <input ref="avatarInput" type="file" accept="image/*" style="display: none" @change="onAvatarFileChange" />
          <div class="hero-info">
            <h1>{{ pet.name }}</h1>
            <p class="meta">{{ speciesText }} · {{ pet.breed || '未知品种' }}</p>
            <div class="tags">
              <el-tag size="small" type="primary" effect="plain">{{ genderText }}</el-tag>
              <el-tag size="small" type="success" effect="plain">{{ ageText }}</el-tag>
            </div>
          </div>
          <div class="hero-actions">
            <el-button type="primary" @click="openEdit">编辑档案</el-button>
          </div>
        </div>

        <!-- 详细信息 -->
        <div class="detail-grid">
          <el-card shadow="never" class="info-card">
            <template #header><span class="card-title">📋 基础信息</span></template>
            <div class="info-list">
              <div class="info-row"><span class="label">昵称</span><span class="value">{{ pet.name }}</span></div>
              <div class="info-row"><span class="label">物种</span><span class="value">{{ speciesText }}</span></div>
              <div class="info-row"><span class="label">品种</span><span class="value">{{ pet.breed || '—' }}</span></div>
              <div class="info-row"><span class="label">性别</span><span class="value">{{ genderText }}</span></div>
              <div class="info-row"><span class="label">出生日期</span><span class="value">{{ pet.birthDate || '—' }}</span></div>
              <div class="info-row"><span class="label">年龄</span><span class="value">{{ ageText }}</span></div>
            </div>
          </el-card>

          <el-card shadow="never" class="info-card">
            <template #header><span class="card-title">⚖️ 健康数据</span></template>
            <div class="info-list">
              <div class="info-row"><span class="label">体重</span><span class="value">{{ pet.weightKg != null ? pet.weightKg + ' kg' : '未记录' }}</span></div>
              <div class="info-row"><span class="label">档案编号</span><span class="value">#{{ pet.id }}</span></div>
              <div class="info-row"><span class="label">建档时间</span><span class="value">{{ fmtTime(pet.createdAt) }}</span></div>
            </div>
          </el-card>
        </div>

        <!-- 快捷入口 -->
        <div class="quick-links">
          <el-card shadow="hover" class="quick-card" @click="goRecords">
            <div class="quick-icon">📁</div>
            <div class="quick-text">查看病历</div>
          </el-card>
          <el-card shadow="hover" class="quick-card" @click="goBooking">
            <div class="quick-icon">🏥</div>
            <div class="quick-text">预约挂号</div>
          </el-card>
        </div>
      </template>

      <el-empty v-if="!loading && !pet" description="宠物不存在或已被删除" />
    </div>

    <!-- 编辑弹窗 -->
    <el-dialog v-model="showEdit" title="编辑宠物档案" width="600px" :close-on-click-modal="false">
      <el-form label-width="90px" label-position="top">
        <div class="avatar-edit-row">
          <div class="avatar-preview" @click="triggerUpload">
            <img v-if="editForm.avatarUrl" :src="editForm.avatarUrl" alt="头像" />
            <span v-else class="avatar-text">{{ (editForm.name || '宠').charAt(0) }}</span>
          </div>
          <el-button size="small" @click="triggerUpload">上传照片</el-button>
          <input ref="fileInput" type="file" accept="image/*" style="display: none" @change="onFileChange" />
        </div>

        <div class="form-row two-cols">
          <el-form-item label="宠物昵称">
            <el-input v-model="editForm.name" placeholder="宠物昵称" />
          </el-form-item>
          <el-form-item label="品种">
            <el-input v-model="editForm.breed" placeholder="如：金毛、英短" />
          </el-form-item>
        </div>

        <div class="form-row two-cols">
          <el-form-item label="性别">
            <el-select v-model="editForm.gender" placeholder="请选择">
              <el-option label="公" value="M" />
              <el-option label="母" value="F" />
            </el-select>
          </el-form-item>
          <el-form-item label="出生日期">
            <el-date-picker v-model="editForm.birthDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%;" />
          </el-form-item>
        </div>

        <el-form-item label="体重 (kg)">
          <el-input-number v-model="editForm.weightKg" :precision="2" :step="0.1" :min="0" style="width: 100%;" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showEdit = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存修改</el-button>
      </template>
    </el-dialog>

    <!-- 图片裁剪框 -->
    <ImageCropper v-model="showCropper" :src="cropSrc" @confirm="onCropConfirm" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'
import ImageCropper from '../components/ImageCropper.vue'

const route = useRoute()
const router = useRouter()
const pet = ref<any>(null)
const loading = ref(false)

const showEdit = ref(false)
const saving = ref(false)
const fileInput = ref<HTMLInputElement | null>(null)
const avatarInput = ref<HTMLInputElement | null>(null)
const showCropper = ref(false)
const cropSrc = ref('')
// 标记裁剪来源：'avatar' 顶部头像直接保存，'edit' 编辑弹窗回填表单
const cropMode = ref<'avatar' | 'edit'>('edit')
const editForm = ref<any>({ name: '', breed: '', gender: 'M', birthDate: '', weightKg: null, avatarUrl: '' })

const petId = route.params.id

const speciesText = computed(() => {
  const s = pet.value?.species
  return s === '犬' ? '🐶 犬' : s === '猫' ? '🐱 猫' : s || '未知'
})

const genderText = computed(() => {
  const g = pet.value?.gender
  return g === 'M' ? '公' : g === 'F' ? '母' : g || '—'
})

const ageText = computed(() => {
  const b = pet.value?.birthDate
  if (!b) return '未知'
  const age = new Date().getFullYear() - new Date(b).getFullYear()
  return age > 0 ? `${age} 岁` : '不到 1 岁'
})

const fetchDetail = async () => {
  loading.value = true
  try {
    const res: any = await http.get(`/pet/pets/${petId}`)
    if (res.code === 0) {
      pet.value = res.data
    } else {
      ElMessage.error(res.message || '宠物不存在')
      pet.value = null
    }
  } catch (e) {
    ElMessage.error('详情加载失败，后端服务未启动')
    pet.value = null
  } finally {
    loading.value = false
  }
}

// 打开编辑弹窗，填充表单
const openEdit = () => {
  if (!pet.value) return
  editForm.value = {
    name: pet.value.name,
    breed: pet.value.breed,
    gender: pet.value.gender,
    birthDate: pet.value.birthDate,
    weightKg: pet.value.weightKg,
    avatarUrl: pet.value.avatarUrl || '',
  }
  showEdit.value = true
}

const triggerUpload = () => {
  fileInput.value?.click()
}

// 顶部头像：点击换头像（独立 input，不依赖编辑弹窗）
const triggerAvatarUpload = () => {
  avatarInput.value?.click()
}

const onAvatarFileChange = (e: Event) => {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  const reader = new FileReader()
  reader.onload = () => {
    cropSrc.value = reader.result as string
    cropMode.value = 'avatar'
    showCropper.value = true
  }
  reader.readAsDataURL(file)
  input.value = ''
}

// 选择文件 → 读取为 data URL → 打开裁剪框
const onFileChange = (e: Event) => {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return

  const reader = new FileReader()
  reader.onload = () => {
    cropSrc.value = reader.result as string
    cropMode.value = 'edit'
    showCropper.value = true
  }
  reader.readAsDataURL(file)
  input.value = ''
}

// 裁剪确认后回填头像
const onCropConfirm = async (dataUrl: string) => {
  if (cropMode.value === 'avatar') {
    // 顶部头像：立即保存
    saving.value = true
    try {
      const res: any = await http.put(`/pet/pets/${petId}`, {
        name: pet.value?.name,
        breed: pet.value?.breed,
        gender: pet.value?.gender,
        birthDate: pet.value?.birthDate,
        weightKg: pet.value?.weightKg,
        avatarUrl: dataUrl,
      })
      if (res.code === 0) {
        ElMessage.success('头像已更新')
        await fetchDetail()
      } else {
        ElMessage.error(res.message || '头像更新失败')
      }
    } catch (e) {
      ElMessage.error('头像更新失败，后端服务未启动')
    } finally {
      saving.value = false
    }
  } else {
    editForm.value.avatarUrl = dataUrl
    ElMessage.success('照片已裁剪，保存后生效')
  }
}

const handleSave = async () => {
  if (!editForm.value.name) {
    return ElMessage.warning('请填写宠物昵称')
  }
  saving.value = true
  try {
    const res: any = await http.put(`/pet/pets/${petId}`, {
      name: editForm.value.name,
      breed: editForm.value.breed,
      gender: editForm.value.gender,
      birthDate: editForm.value.birthDate,
      weightKg: editForm.value.weightKg,
      avatarUrl: editForm.value.avatarUrl || null,
    })
    if (res.code === 0) {
      ElMessage.success('修改成功')
      showEdit.value = false
      await fetchDetail()
    } else {
      ElMessage.error(res.message || '修改失败')
    }
  } catch (e) {
    ElMessage.error('修改失败，后端服务未启动')
  } finally {
    saving.value = false
  }
}

const fmtTime = (t: string) => {
  if (!t) return '—'
  const d = new Date(t)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

const goBooking = () => router.push('/home/booking')
const goRecords = () => router.push({ path: '/home/records', query: { petId: String(petId) } })

onMounted(fetchDetail)
</script>

<style scoped>
.pet-detail-page { padding: 30px 40px; max-width: 900px; margin: 0 auto; }
.back-bar { margin-bottom: 16px; }

.pet-hero {
  display: flex; align-items: center; gap: 24px;
  background: linear-gradient(135deg, #ffffff 0%, #f0f7ff 100%);
  border: 1px solid #e6f0ff; border-radius: 16px;
  padding: 30px; margin-bottom: 24px;
}
.avatar {
  width: 100px; height: 100px; border-radius: 50%;
  background: #eef5ff; color: #2b7cff;
  display: flex; justify-content: center; align-items: center;
  font-size: 42px; font-weight: bold; flex-shrink: 0;
  cursor: pointer; position: relative; overflow: hidden;
}
.avatar-img { width: 100%; height: 100%; object-fit: cover; }
.avatar-text { display: flex; }
.avatar-hint {
  position: absolute; bottom: 0; left: 0; right: 0;
  background: rgba(0,0,0,0.55); color: #fff;
  font-size: 11px; text-align: center; padding: 3px 0;
  opacity: 0; transition: opacity 0.2s;
}
.avatar:hover .avatar-hint { opacity: 1; }

.hero-info { flex: 1; }
.hero-info h1 { margin: 0 0 6px 0; font-size: 28px; color: #303133; }
.meta { margin: 0 0 12px 0; color: #909399; font-size: 15px; }
.tags { display: flex; gap: 8px; }
.hero-actions { flex-shrink: 0; }

.detail-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; margin-bottom: 24px; }
.info-card { border-radius: 12px; }
.card-title { font-size: 15px; font-weight: 600; color: #303133; }

.info-list .info-row { display: flex; justify-content: space-between; padding: 10px 0; border-bottom: 1px dashed #f0f0f0; font-size: 14px; }
.info-list .info-row:last-child { border-bottom: none; }
.info-row .label { color: #909399; }
.info-row .value { color: #303133; font-weight: 500; }

.quick-links { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
.quick-card { cursor: pointer; border-radius: 12px; text-align: center; padding: 10px; transition: all 0.3s; }
.quick-card:hover { transform: translateY(-4px); border-color: #b3d4ff; }
.quick-icon { font-size: 36px; margin-bottom: 8px; }
.quick-text { color: #606266; font-size: 14px; }

.avatar-edit-row { display: flex; align-items: center; gap: 16px; margin-bottom: 20px; }
.avatar-preview {
  width: 70px; height: 70px; border-radius: 50%;
  background: #eef5ff; color: #2b7cff;
  display: flex; justify-content: center; align-items: center;
  font-size: 30px; font-weight: bold; overflow: hidden; cursor: pointer;
}
.avatar-preview img { width: 100%; height: 100%; object-fit: cover; }
.form-row.two-cols { display: flex; gap: 16px; }
.form-row.two-cols .el-form-item { flex: 1; }
</style>
