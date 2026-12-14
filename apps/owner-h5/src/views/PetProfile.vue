<template>
  <div class="pet-page">
    <div class="header">
      <div>
        <h1>🐾 宠物档案管理</h1>
        <p class="sub-title">建立标准化健康档案，为精准诊疗提供依据</p>
      </div>
      <el-button type="primary" size="large" @click="showAddDialog = true">+ 新增宠物建档</el-button>
    </div>

    <!-- 宠物卡片列表 -->
    <div class="pet-grid">
      <el-card v-for="pet in petList" :key="pet.id" class="pet-card" shadow="hover">
        <div class="pet-header" @click="goDetail(pet.id)">
          <div class="pet-avatar">
            <img v-if="pet.avatarUrl" :src="pet.avatarUrl" class="avatar-img" alt="头像" />
            <span v-else>{{ pet.petName.charAt(0) }}</span>
          </div>
          <div class="pet-basic">
            <h2>{{ pet.petName }}</h2>
            <p>{{ pet.species }} · {{ pet.breed }}</p>
          </div>
        </div>
        
        <div class="pet-info" @click="goDetail(pet.id)">
          <div class="info-item"><span>性别：</span>{{ pet.gender === 'M' ? '公' : pet.gender === 'F' ? '母' : pet.gender }}</div>
          <div class="info-item"><span>年龄：</span>{{ calculateAge(pet.birthDate) }}</div>
          <div class="info-item"><span>体重：</span>{{ pet.weight ? pet.weight + ' kg' : '未记录' }}</div>
          <div class="info-item"><span>主人：</span>{{ pet.ownerName }}</div>
        </div>

        <div class="pet-actions">
          <el-button size="small" type="primary" plain @click="goDetail(pet.id)">查看详情</el-button>
          <el-button size="small" type="danger" plain @click="handleDelete(pet)">删除</el-button>
        </div>
      </el-card>
      
      <el-empty v-if="petList.length === 0" description="暂无宠物档案，快去建档吧" />
    </div>

    <!-- 新增建档弹窗 -->
    <el-dialog v-model="showAddDialog" title="新建宠物健康档案" width="600px" :close-on-click-modal="false">
      <el-form :model="petForm" label-width="100px" label-position="top" class="custom-form">
        <div class="section-title">🐶 宠物基础信息</div>
        <div class="avatar-edit-row">
          <div class="avatar-preview" @click="triggerUpload">
            <img v-if="petForm.avatarUrl" :src="petForm.avatarUrl" alt="头像" />
            <span v-else class="avatar-text">{{ petForm.petName ? petForm.petName.charAt(0) : '宠' }}</span>
          </div>
          <div class="avatar-edit-actions">
            <el-button size="small" @click="triggerUpload">上传照片</el-button>
            <div class="avatar-tip">选图后自动裁成正方形头像</div>
          </div>
          <input ref="fileInput" type="file" accept="image/*" style="display: none" @change="onFileChange" />
        </div>
        <div class="form-row two-cols">
          <el-form-item label="宠物昵称" required>
            <el-input v-model="petForm.petName" placeholder="如：旺财" />
          </el-form-item>
          <el-form-item label="物种" required>
            <el-select v-model="petForm.species" placeholder="请选择物种">
              <el-option label="犬" value="犬" />
              <el-option label="猫" value="猫" />
              <el-option label="其他" value="其他" />
            </el-select>
          </el-form-item>
        </div>

        <div class="form-row two-cols">
          <el-form-item label="品种" required>
            <el-input v-model="petForm.breed" placeholder="如：金毛、英短" />
          </el-form-item>
          <el-form-item label="性别" required>
            <el-select v-model="petForm.gender" placeholder="请选择">
              <el-option label="公" value="公" />
              <el-option label="母" value="母" />
            </el-select>
          </el-form-item>
        </div>

        <div class="form-row two-cols">
          <el-form-item label="出生日期" required>
            <el-date-picker v-model="petForm.birthDate" type="date" placeholder="选择日期" value-format="YYYY-MM-DD" style="width: 100%;" />
          </el-form-item>
          <el-form-item label="体重 (kg)">
            <el-input-number v-model="petForm.weight" :precision="2" :step="0.1" :min="0" style="width: 100%;" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" @click="handleAddPet">确认建档</el-button>
      </template>
    </el-dialog>

    <!-- 图片裁剪框 -->
    <ImageCropper v-model="showCropper" :src="cropSrc" @confirm="onCropConfirm" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '@petclinic/shared'
import ImageCropper from '../components/ImageCropper.vue'

const router = useRouter()
const showAddDialog = ref(false)
const petList = ref<any[]>([])
const fileInput = ref<HTMLInputElement | null>(null)
const showCropper = ref(false)
const cropSrc = ref('')

const petForm = ref({
  petName: '', species: '犬', breed: '', 
  gender: '公', birthDate: '', weight: 0, avatarUrl: ''
})

// 自动计算年龄
const calculateAge = (birthDate: string) => {
  if (!birthDate) return '未知'
  const age = new Date().getFullYear() - new Date(birthDate).getFullYear()
  return age > 0 ? `${age} 岁` : '不到 1 岁'
}

// 从后端加载当前用户的宠物列表
const fetchPets = async () => {
  try {
    // 响应拦截器已返回 res.data，即 { code, message, data }
    const res: any = await http.get('/pet/pets', { params: { pageNum: 1, pageSize: 50 } })
    if (res.code !== 0) {
      ElMessage.error(res.message || '加载宠物列表失败')
      petList.value = []
      return
    }
    // 后端返回 IPage 结构，记录在 data.records；字段映射到本页展示字段
    petList.value = (res.data?.records || []).map((p: any) => ({
      id: p.id,
      petName: p.name,
      species: p.species,
      breed: p.breed,
      gender: p.gender === 'M' ? '公' : p.gender === 'F' ? '母' : p.gender,
      birthDate: p.birthDate,
      weight: p.weightKg ?? null,
      avatarUrl: p.avatarUrl || '',
      ownerName: p.ownerName || (p.ownerId != null ? `用户 #${p.ownerId}` : '')
    }))
  } catch (err) {
    ElMessage.error('后端服务未启动或网络错误')
    petList.value = []
  }
}

// 触发文件选择
const triggerUpload = () => {
  fileInput.value?.click()
}

// 选择文件 → 读取为 data URL → 打开裁剪框
const onFileChange = (e: Event) => {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return

  const reader = new FileReader()
  reader.onload = () => {
    cropSrc.value = reader.result as string
    showCropper.value = true
  }
  reader.readAsDataURL(file)
  input.value = ''
}

// 裁剪确认后回填头像
const onCropConfirm = (dataUrl: string) => {
  petForm.value.avatarUrl = dataUrl
  ElMessage.success('照片已裁剪，建档后生效')
}

// 建档逻辑（提交到后端）
const handleAddPet = async () => {
  if (!petForm.value.petName || !petForm.value.breed || !petForm.value.birthDate) {
    return ElMessage.warning('请填写宠物昵称、品种和出生日期')
  }

  try {
    // 后端字段：name/species/breed/gender(M|F)/birthDate/weightKg，ownerId 由后端从登录态取
    const res: any = await http.post('/pet/pets', {
      name: petForm.value.petName,
      species: petForm.value.species,
      breed: petForm.value.breed,
      gender: petForm.value.gender === '母' ? 'F' : petForm.value.gender === '公' ? 'M' : '',
      birthDate: petForm.value.birthDate,
      weightKg: petForm.value.weight || null,
      avatarUrl: petForm.value.avatarUrl || null
    })

    if (res.code !== 0) {
      return ElMessage.error(res.message || '建档失败')
    }

    ElMessage.success('建档成功！')
    showAddDialog.value = false
    petForm.value = { petName: '', species: '犬', breed: '', gender: '公', birthDate: '', weight: 0, avatarUrl: '' }
    // 重新拉取列表
    fetchPets()
  } catch (err) {
    ElMessage.error('建档失败，后端连不上')
  }
}

onMounted(() => {
  fetchPets()
})

// 跳转宠物详情
const goDetail = (id: number) => {
  router.push(`/home/pet/${id}`)
}

// 删除宠物（逻辑删除）
const handleDelete = async (pet: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除宠物「${pet.petName}」的档案吗？删除后不可恢复。`,
      '删除确认',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return // 用户取消
  }

  try {
    const res: any = await http.delete(`/pet/pets/${pet.id}`)
    if (res.code === 0) {
      ElMessage.success('已删除')
      fetchPets()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (err) {
    ElMessage.error('删除失败，后端服务未启动')
  }
}
</script>

<style scoped>
.pet-page { padding: 30px 40px; max-width: 1000px; margin: 0 auto; }
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 30px; }
.header h1 { font-size: 26px; color: #303133; margin: 0 0 5px 0; }
.sub-title { color: #909399; font-size: 14px; margin: 0; }
.pet-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(320px, 1fr)); gap: 20px; }
.pet-card { border-radius: 12px; transition: all 0.3s; border-top: 4px solid #2b7cff; }
.pet-card:hover { transform: translateY(-5px); }
.pet-header { display: flex; align-items: center; gap: 15px; margin-bottom: 20px; border-bottom: 1px dashed #ebeef5; padding-bottom: 15px; }
.pet-avatar { width: 60px; height: 60px; background: #eef5ff; color: #2b7cff; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 28px; font-weight: bold; overflow: hidden; }
.avatar-img { width: 100%; height: 100%; object-fit: cover; }
.pet-basic h2 { margin: 0 0 5px 0; font-size: 20px; color: #303133; }
.pet-basic p { margin: 0; color: #909399; font-size: 13px; }
.pet-info { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; font-size: 14px; color: #606266; margin-bottom: 15px; }
.info-item span { color: #909399; }
.pet-header { cursor: pointer; }
.pet-info { cursor: pointer; }
.pet-actions { display: flex; gap: 8px; justify-content: flex-end; }
.alert-box { background: #fef0f0; color: #f56c6c; font-size: 13px; padding: 8px 12px; border-radius: 6px; border-left: 3px solid #f56c6c; }
.section-title { font-size: 15px; font-weight: bold; color: #2b7cff; margin: 10px 0 15px 0; padding-left: 10px; border-left: 3px solid #2b7cff; }
.avatar-edit-row { display: flex; align-items: center; gap: 16px; margin-bottom: 18px; }
.avatar-preview {
  width: 70px; height: 70px; border-radius: 50%;
  background: #eef5ff; color: #2b7cff;
  display: flex; justify-content: center; align-items: center;
  font-size: 30px; font-weight: bold; overflow: hidden; cursor: pointer; flex-shrink: 0;
}
.avatar-preview img { width: 100%; height: 100%; object-fit: cover; }
.avatar-edit-actions { display: flex; flex-direction: column; gap: 6px; }
.avatar-tip { font-size: 12px; color: #c0c4cc; }
.form-row { margin-bottom: 5px; }
.form-row.two-cols { display: flex; gap: 20px; }
.form-row.two-cols .el-form-item { flex: 1; }
:deep(.el-form-item__label) { font-weight: 500; color: #606266; padding-bottom: 5px; }
</style>