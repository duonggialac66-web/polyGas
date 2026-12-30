<template>
  <div>
    <div class="flex items-center justify-between mb-1.5">
      <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500">
        {{ label }} <span v-if="required" class="text-rose-500">*</span>
      </label>
      <span v-if="uploading" class="text-[10px] text-slate-400">Đang tải ảnh...</span>
    </div>

    <!-- Đã có ảnh: hiển thị xem trước -->
    <div v-if="modelValue" class="flex items-center gap-3 rounded-lg border border-slate-200 bg-white p-2">
      <img
        :src="resolveImageUrl(modelValue)"
        alt="Biên lai"
        class="w-16 h-16 object-cover rounded border border-slate-200 shrink-0"
      />
      <div class="min-w-0 flex-1">
        <a
          :href="resolveImageUrl(modelValue)"
          target="_blank"
          rel="noopener"
          class="text-xs font-semibold text-blue-600 hover:underline"
        >
          Xem biên lai
        </a>
        <div class="text-[10px] text-slate-400 truncate mt-0.5">{{ modelValue }}</div>
      </div>
      <button
        type="button"
        @click="clear"
        class="shrink-0 px-2 py-1 text-[11px] font-semibold text-rose-700 hover:bg-rose-50 border border-rose-200 rounded transition-colors"
      >
        Xoá
      </button>
    </div>

    <!-- Chưa có ảnh: chọn file hoặc chụp webcam -->
    <div v-else class="flex flex-wrap gap-2">
      <button
        type="button"
        @click="openFilePicker"
        :disabled="uploading"
        class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
      >
        <ShopIcon name="package" size="sm" class="text-slate-400" />
        Chọn ảnh
      </button>
      <button
        type="button"
        @click="openCamera"
        :disabled="uploading"
        class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
      >
        Chụp ảnh
      </button>
    </div>

    <input
      ref="fileInputRef"
      type="file"
      accept="image/jpeg,image/png,image/webp"
      class="hidden"
      @change="onFileSelected"
    />

    <p v-if="error" class="text-rose-600 text-[11px] mt-1 font-medium">{{ error }}</p>

    <!-- Modal webcam -->
    <div
      v-if="camera.open"
      class="fixed inset-0 z-[60] flex items-center justify-center bg-black/60 p-4"
      @click.self="closeCamera"
    >
      <div class="bg-white rounded-xl shadow-2xl w-full max-w-md overflow-hidden">
        <div class="px-4 py-3 border-b border-slate-200 flex items-center justify-between">
          <h4 class="text-sm font-bold text-slate-900">Chụp ảnh biên lai</h4>
          <button type="button" @click="closeCamera" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>
        <div class="bg-black flex items-center justify-center min-h-[220px]">
          <video ref="videoRef" playsinline muted class="w-full max-h-[60vh] object-contain"></video>
        </div>
        <div class="p-3 flex items-center justify-end gap-2">
          <button
            type="button"
            @click="closeCamera"
            class="px-3 py-1.5 bg-white hover:bg-slate-100 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
          >
            Hủy
          </button>
          <button
            type="button"
            @click="capture"
            :disabled="uploading || camera.starting"
            class="px-3.5 py-1.5 bg-emerald-600 hover:bg-emerald-700 disabled:opacity-50 text-white text-xs font-semibold rounded-lg transition-colors"
          >
            {{ uploading ? 'Đang tải...' : 'Chụp & tải lên' }}
          </button>
        </div>
      </div>
    </div>

    <canvas ref="canvasRef" class="hidden"></canvas>
  </div>
</template>

<script setup>
import { onBeforeUnmount, reactive, ref } from 'vue'
import ShopIcon from './shop/ShopIcon.vue'
import fileService from '../services/fileService.js'
import { resolveImageUrl } from '../utils/shop.js'

const props = defineProps({
  modelValue: { type: String, default: '' },
  label: { type: String, default: 'Biên lai chuyển khoản' },
  folder: { type: String, default: 'receipts' },
  required: { type: Boolean, default: true }
})

const emit = defineEmits(['update:modelValue'])

const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp']
const MAX_SIZE_BYTES = 2 * 1024 * 1024

const fileInputRef = ref(null)
const videoRef = ref(null)
const canvasRef = ref(null)

const uploading = ref(false)
const error = ref('')
const camera = reactive({ open: false, starting: false })

let stream = null

function openFilePicker() {
  error.value = ''
  fileInputRef.value?.click()
}

function onFileSelected(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (file) upload(file)
}

async function openCamera() {
  error.value = ''
  camera.open = true
  camera.starting = true
  try {
    stream = await navigator.mediaDevices.getUserMedia({
      video: { facingMode: 'environment' },
      audio: false
    })
    if (videoRef.value) {
      videoRef.value.srcObject = stream
      await videoRef.value.play()
    }
  } catch (err) {
    console.warn('Không truy cập được camera:', err?.message || err)
    error.value = 'Không truy cập được camera trên thiết bị này'
    closeCamera()
  } finally {
    camera.starting = false
  }
}

function closeCamera() {
  if (stream) {
    stream.getTracks().forEach(track => track.stop())
    stream = null
  }
  camera.open = false
}

async function capture() {
  const video = videoRef.value
  const canvas = canvasRef.value
  if (!video || !canvas || !video.videoWidth) {
    error.value = 'Camera chưa sẵn sàng, vui lòng thử lại'
    return
  }
  canvas.width = video.videoWidth
  canvas.height = video.videoHeight
  canvas.getContext('2d').drawImage(video, 0, 0, canvas.width, canvas.height)
  const blob = await new Promise(resolve => canvas.toBlob(resolve, 'image/jpeg', 0.9))
  if (!blob) {
    error.value = 'Không chụp được ảnh'
    return
  }
  const file = new File([blob], `receipt-${Date.now()}.jpg`, { type: 'image/jpeg' })
  await upload(file)
  closeCamera()
}

function validate(file) {
  if (!ALLOWED_TYPES.includes(file.type)) {
    error.value = 'Chỉ hỗ trợ ảnh JPG, PNG hoặc WEBP'
    return false
  }
  if (file.size > MAX_SIZE_BYTES) {
    error.value = 'Ảnh không được vượt quá 2MB'
    return false
  }
  return true
}

async function upload(file) {
  if (!validate(file)) return
  uploading.value = true
  error.value = ''
  try {
    const data = await fileService.uploadImage(file, props.folder)
    emit('update:modelValue', data.url)
  } catch (err) {
    error.value = err.message || 'Tải ảnh biên lai thất bại'
  } finally {
    uploading.value = false
  }
}

function clear() {
  error.value = ''
  emit('update:modelValue', '')
}

onBeforeUnmount(closeCamera)
</script>
