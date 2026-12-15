<template>
  <el-dialog
    v-model="visible"
    title="选择图片范围"
    width="520px"
    :close-on-click-modal="false"
    append-to-body
    @closed="onClosed"
  >
    <div class="cropper-body">
      <div
        ref="stageRef"
        class="cropper-stage"
        @mousedown="onStageMouseDown"
        @mousemove="onStageMouseMove"
        @mouseup="onStageMouseUp"
        @mouseleave="onStageMouseUp"
        @wheel.prevent="onWheel"
      >
        <img :src="src" class="cropper-img" :style="imgStyle" draggable="false" alt="" />
        <div class="cropper-mask mask-top" :style="maskTop"></div>
        <div class="cropper-mask mask-bottom" :style="maskBottom"></div>
        <div class="cropper-mask mask-left" :style="maskLeft"></div>
        <div class="cropper-mask mask-right" :style="maskRight"></div>
        <div class="crop-box" :style="boxStyle">
          <div class="grid-line gl-h1"></div>
          <div class="grid-line gl-h2"></div>
          <div class="grid-line gl-v1"></div>
          <div class="grid-line gl-v2"></div>
        </div>
      </div>
      <div class="cropper-tips">
        <span>🖱️ 滚轮缩放图片 · 拖动虚线框选择范围</span>
      </div>
    </div>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="confirm">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch, nextTick } from 'vue'
import { ElMessage } from 'element-plus'

const props = defineProps<{ modelValue: boolean; src: string }>()
const emit = defineEmits<{ (e: 'update:modelValue', v: boolean): void; (e: 'confirm', dataUrl: string): void }>()

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v),
})

const stageRef = ref<HTMLDivElement | null>(null)

// 图片缩放比例（显示尺寸 / 原始尺寸）
const scale = ref(1)
const minScale = ref(0.1)

// 选区框（相对 stage 的坐标与尺寸）
const box = reactive({ x: 0, y: 0, w: 0, h: 0 })

// 拖动状态
let dragging = false
let dragStart = { x: 0, y: 0, boxX: 0, boxY: 0 }

// 加载图片，初始化尺寸
const natural = reactive({ w: 0, h: 0 })

const init = async () => {
  if (!props.src) return
  const img = new Image()
  img.onload = () => {
    natural.w = img.width
    natural.h = img.height
    // 初始缩放：让图片填满 stage 宽度，但限制最小缩放
    const stage = stageRef.value
    if (stage) {
      const fit = stage.clientWidth / img.width
      scale.value = Math.max(fit, minScale.value)
      initBox()
    }
  }
  img.src = props.src
}

const initBox = () => {
  const stage = stageRef.value
  if (!stage) return
  const w = stage.clientWidth
  const h = stage.clientHeight
  const side = Math.min(w, h)
  box.w = side
  box.h = side
  box.x = (w - side) / 2
  box.y = (h - side) / 2
}

const imgStyle = computed(() => ({
  width: natural.w * scale.value + 'px',
  height: natural.h * scale.value + 'px',
}))

const maskTop = computed(() => ({ top: '0', left: '0', right: '0', height: box.y + 'px' }))
const maskBottom = computed(() => ({ bottom: '0', left: '0', right: '0', height: `calc(100% - ${box.y + box.h}px)` }))
const maskLeft = computed(() => ({ top: box.y + 'px', bottom: `calc(100% - ${box.y + box.h}px)`, left: '0', width: box.x + 'px' }))
const maskRight = computed(() => ({ top: box.y + 'px', bottom: `calc(100% - ${box.y + box.h}px)`, right: '0', width: `calc(100% - ${box.x + box.w}px)` }))

const boxStyle = computed(() => ({
  left: box.x + 'px',
  top: box.y + 'px',
  width: box.w + 'px',
  height: box.h + 'px',
}))

const onWheel = (e: WheelEvent) => {
  const stage = stageRef.value
  if (!stage) return
  const rect = stage.getBoundingClientRect()
  const mx = e.clientX - rect.left
  const my = e.clientY - rect.top
  const factor = e.deltaY < 0 ? 1.1 : 1 / 1.1
  const newScale = Math.min(Math.max(scale.value * factor, minScale.value), 5)
  // 以鼠标位置为中心缩放
  const ratio = newScale / scale.value
  box.x = mx - (mx - box.x) * ratio
  box.y = my - (my - box.y) * ratio
  box.w = box.w * ratio
  box.h = box.h * ratio
  scale.value = newScale
  clampBox()
}

const clampBox = () => {
  const stage = stageRef.value
  if (!stage) return
  const w = stage.clientWidth
  const h = stage.clientHeight
  // 让选区始终在 stage 内
  if (box.x < 0) box.x = 0
  if (box.y < 0) box.y = 0
  if (box.x + box.w > w) box.x = w - box.w
  if (box.y + box.h > h) box.y = h - box.h
}

const onStageMouseDown = (e: MouseEvent) => {
  const stage = stageRef.value
  if (!stage) return
  const rect = stage.getBoundingClientRect()
  const mx = e.clientX - rect.left
  const my = e.clientY - rect.top
  // 判断是否点在选区框内
  if (mx >= box.x && mx <= box.x + box.w && my >= box.y && my <= box.y + box.h) {
    dragging = true
    dragStart = { x: mx, y: my, boxX: box.x, boxY: box.y }
  }
}

const onStageMouseMove = (e: MouseEvent) => {
  if (!dragging || !stageRef.value) return
  const rect = stageRef.value.getBoundingClientRect()
  const mx = e.clientX - rect.left
  const my = e.clientY - rect.top
  box.x = dragStart.boxX + (mx - dragStart.x)
  box.y = dragStart.boxY + (my - dragStart.y)
  clampBox()
}

const onStageMouseUp = () => {
  dragging = false
}

const confirm = () => {
  if (!props.src || !natural.w) return
  // 计算选区对应原始图片上的区域
  const sx = box.x / scale.value
  const sy = box.y / scale.value
  const sw = box.w / scale.value
  const sh = box.h / scale.value

  const canvas = document.createElement('canvas')
  const size = 256
  canvas.width = size
  canvas.height = size
  const ctx = canvas.getContext('2d')!
  const img = new Image()
  img.onload = () => {
    ctx.drawImage(img, sx, sy, sw, sh, 0, 0, size, size)
    const dataUrl = canvas.toDataURL('image/jpeg', 0.85)
    emit('confirm', dataUrl)
    visible.value = false
  }
  img.onerror = () => ElMessage.error('图片处理失败，请重试')
  img.src = props.src
}

const onClosed = () => {
  natural.w = 0
  natural.h = 0
  scale.value = 1
}

watch(
  () => props.src,
  (v) => {
    if (v) nextTick(init)
  },
)
</script>

<style scoped>
.cropper-body { display: flex; flex-direction: column; gap: 10px; }
.cropper-stage {
  position: relative;
  width: 100%;
  height: 360px;
  background: #1f2937;
  border-radius: 8px;
  overflow: hidden;
  cursor: move;
  user-select: none;
}
.cropper-img {
  position: absolute;
  top: 0;
  left: 0;
  pointer-events: none;
  max-width: none;
}
.cropper-mask {
  position: absolute;
  background: rgba(0, 0, 0, 0.5);
  pointer-events: none;
}
.crop-box {
  position: absolute;
  border: 2px solid #fff;
  box-shadow: 0 0 0 9999px rgba(0, 0, 0, 0.4);
  pointer-events: none;
}
.grid-line { position: absolute; background: rgba(255, 255, 255, 0.6); }
.gl-h1 { left: 0; right: 0; top: 33.33%; height: 1px; }
.gl-h2 { left: 0; right: 0; top: 66.66%; height: 1px; }
.gl-v1 { top: 0; bottom: 0; left: 33.33%; width: 1px; }
.gl-v2 { top: 0; bottom: 0; left: 66.66%; width: 1px; }
.cropper-tips { text-align: center; font-size: 12px; color: #909399; }
</style>
