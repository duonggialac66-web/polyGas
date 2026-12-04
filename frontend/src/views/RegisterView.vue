<template>
  <div class="min-h-screen bg-slate-100 flex items-center justify-center p-4 font-sans text-slate-800">
    <div class="w-full max-w-md my-8">
      <!-- Enterprise Brand Header -->
      <div class="text-center mb-6">
        <div class="inline-flex items-center justify-center w-12 h-12 bg-slate-900 text-white rounded-xl mb-3 shadow-sm font-black text-lg tracking-wider">
          PG
        </div>
        <h1 class="text-xl font-bold tracking-tight text-slate-900">POLYGAS ENTERPRISE</h1>
        <p class="text-xs text-slate-500 mt-1 font-medium">Đăng Ký Tài Khoản Khách Hàng Đặt Gas Trực Tuyến</p>
      </div>

      <!-- Registration Card -->
      <div class="bg-white border border-slate-200 rounded-xl p-6 sm:p-7 shadow-sm">
        <div class="border-b border-slate-100 pb-4 mb-4">
          <h2 class="text-sm font-bold text-slate-900 uppercase tracking-wider">Đăng Ký Khách Hàng Mới</h2>
          <p class="text-xs text-slate-500 mt-0.5">
            Chỉ dành cho khách hàng đặt gas. Tài khoản nhân viên &amp; quản lý do Quản trị viên cấp nội bộ.
          </p>
        </div>

        <!-- Success Message -->
        <div v-if="successMsg" class="mb-4 p-3 bg-emerald-50 border border-emerald-200 rounded-lg flex items-start gap-2.5">
          <span class="text-emerald-700 font-bold text-xs mt-0.5">✓</span>
          <p class="text-xs text-emerald-800 leading-normal">{{ successMsg }}</p>
        </div>

        <!-- General Error Banner -->
        <div v-if="generalError" class="mb-4 p-3 bg-rose-50 border border-rose-200 rounded-lg flex items-start gap-2.5">
          <span class="text-rose-600 font-bold text-xs mt-0.5">⚠️</span>
          <p class="text-xs text-rose-700 leading-normal">{{ generalError }}</p>
        </div>

        <form @submit.prevent="handleRegister" class="space-y-3.5">
          <!-- Full Name / Shop Name -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1.5">
              Họ và tên / Tên quán ăn, cửa hàng <span class="text-rose-500">*</span>
            </label>
            <input
              v-model="form.name"
              type="text"
              placeholder="VD: Chị Lan hoặc Quán Phở Hùng"
              :class="[
                'w-full px-3.5 py-2 text-xs text-slate-900 bg-white border rounded-lg outline-none transition-colors font-medium',
                errors.name
                  ? 'border-rose-500 focus:border-rose-600 bg-rose-50/20'
                  : 'border-slate-300 focus:border-slate-800'
              ]"
              @input="delete errors.name; generalError = ''"
            />
            <p v-if="errors.name" class="mt-1 text-xs text-rose-600 flex items-center gap-1 font-medium">
              <span>✕</span> {{ errors.name }}
            </p>
          </div>

          <!-- Username & Phone in 2 cols -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1.5">
                Tên đăng nhập <span class="text-rose-500">*</span>
              </label>
              <input
                v-model="form.username"
                type="text"
                placeholder="VD: khachhang01"
                autocomplete="username"
                :class="[
                  'w-full px-3.5 py-2 text-xs text-slate-900 bg-white border rounded-lg outline-none transition-colors font-medium',
                  errors.username
                    ? 'border-rose-500 focus:border-rose-600 bg-rose-50/20'
                    : 'border-slate-300 focus:border-slate-800'
                ]"
                @input="delete errors.username; generalError = ''"
              />
              <p v-if="errors.username" class="mt-1 text-xs text-rose-600 flex items-center gap-1 font-medium">
                <span>✕</span> {{ errors.username }}
              </p>
            </div>

            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1.5">
                Số điện thoại <span class="text-rose-500">*</span>
              </label>
              <input
                v-model="form.phone"
                type="tel"
                placeholder="VD: 0901234567"
                :class="[
                  'w-full px-3.5 py-2 text-xs text-slate-900 bg-white border rounded-lg outline-none transition-colors font-medium',
                  errors.phone
                    ? 'border-rose-500 focus:border-rose-600 bg-rose-50/20'
                    : 'border-slate-300 focus:border-slate-800'
                ]"
                @input="delete errors.phone; generalError = ''"
              />
              <p v-if="errors.phone" class="mt-1 text-xs text-rose-600 flex items-center gap-1 font-medium">
                <span>✕</span> {{ errors.phone }}
              </p>
            </div>
          </div>

          <!-- Delivery Address -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1.5">
              Địa chỉ giao gas mặc định <span class="text-rose-500">*</span>
            </label>
            <input
              v-model="form.address"
              type="text"
              placeholder="VD: 123 Lê Lợi, Phường Bến Thành, Quận 1, TP.HCM"
              :class="[
                'w-full px-3.5 py-2 text-xs text-slate-900 bg-white border rounded-lg outline-none transition-colors font-medium',
                errors.address
                  ? 'border-rose-500 focus:border-rose-600 bg-rose-50/20'
                  : 'border-slate-300 focus:border-slate-800'
              ]"
              @input="delete errors.address; generalError = ''"
            />
            <p v-if="errors.address" class="mt-1 text-xs text-rose-600 flex items-center gap-1 font-medium">
              <span>✕</span> {{ errors.address }}
            </p>
          </div>

          <!-- Customer Tier -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1.5">Nhóm khách hàng</label>
            <div class="grid grid-cols-2 gap-2">
              <button
                type="button"
                @click="form.customerTier = 'LE'"
                class="py-2 px-3 rounded-lg border text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors"
                :class="form.customerTier === 'LE'
                  ? 'border-slate-900 bg-slate-900 text-white'
                  : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-50'"
              >
                <span>Hộ Gia Đình (Lẻ)</span>
              </button>
              <button
                type="button"
                @click="form.customerTier = 'SI'"
                class="py-2 px-3 rounded-lg border text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors"
                :class="form.customerTier === 'SI'
                  ? 'border-slate-900 bg-slate-900 text-white'
                  : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-50'"
              >
                <span>Quán Ăn / Đại Lý (Sỉ)</span>
              </button>
            </div>
          </div>

          <!-- Password & Confirm Password in 2 cols -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1.5">
                Mật khẩu <span class="text-rose-500">*</span>
              </label>
              <input
                v-model="form.password"
                type="password"
                placeholder="Ít nhất 6 ký tự..."
                autocomplete="new-password"
                :class="[
                  'w-full px-3.5 py-2 text-xs text-slate-900 bg-white border rounded-lg outline-none transition-colors font-medium',
                  errors.password
                    ? 'border-rose-500 focus:border-rose-600 bg-rose-50/20'
                    : 'border-slate-300 focus:border-slate-800'
                ]"
                @input="delete errors.password; generalError = ''"
              />
              <p v-if="errors.password" class="mt-1 text-xs text-rose-600 flex items-center gap-1 font-medium">
                <span>✕</span> {{ errors.password }}
              </p>
            </div>

            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1.5">
                Xác nhận mật khẩu <span class="text-rose-500">*</span>
              </label>
              <input
                v-model="form.confirmPassword"
                type="password"
                placeholder="Nhập lại mật khẩu..."
                autocomplete="new-password"
                :class="[
                  'w-full px-3.5 py-2 text-xs text-slate-900 bg-white border rounded-lg outline-none transition-colors font-medium',
                  errors.confirmPassword
                    ? 'border-rose-500 focus:border-rose-600 bg-rose-50/20'
                    : 'border-slate-300 focus:border-slate-800'
                ]"
                @input="delete errors.confirmPassword; generalError = ''"
              />
              <p v-if="errors.confirmPassword" class="mt-1 text-xs text-rose-600 flex items-center gap-1 font-medium">
                <span>✕</span> {{ errors.confirmPassword }}
              </p>
            </div>
          </div>

          <!-- Submit Button -->
          <button
            type="submit"
            :disabled="loading"
            class="w-full mt-3 py-2.5 px-4 bg-slate-900 hover:bg-slate-800 disabled:bg-slate-400 text-white text-xs font-semibold rounded-lg shadow-xs transition-colors flex items-center justify-center gap-2 cursor-pointer"
          >
            <div v-if="loading" class="w-3.5 h-3.5 border-2 border-white/30 border-t-white rounded-full animate-spin"></div>
            <span>{{ loading ? 'Đang tạo tài khoản...' : 'Đăng Ký Tài Khoản Khách Hàng' }}</span>
          </button>
        </form>

        <!-- Back to Login -->
        <div class="mt-5 pt-4 border-t border-slate-100 text-center">
          <p class="text-slate-500 text-xs">
            Đã có tài khoản?
            <router-link to="/login" class="text-slate-800 hover:underline font-semibold ml-1">
              Quay lại đăng nhập
            </router-link>
          </p>
        </div>
      </div>

      <!-- Footer Info -->
      <p class="text-center text-slate-400 text-[11px] mt-6 font-mono">
        © 2026 PolyGas Enterprise System. All rights reserved.
      </p>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import apiClient from '../services/api.js'

const router = useRouter()

const form = reactive({
  name: '',
  username: '',
  phone: '',
  address: '',
  customerTier: 'LE',
  password: '',
  confirmPassword: ''
})

const errors = ref({})
const generalError = ref('')
const successMsg = ref('')
const loading = ref(false)

const phoneRegex = /^0[35789][0-9]{8}$/
const usernameRegex = /^[a-zA-Z0-9._-]+$/

function validateForm() {
  const e = {}
  if (!form.name.trim() || form.name.trim().length < 2) {
    e.name = 'Họ tên phải có ít nhất 2 ký tự'
  }
  if (!form.username.trim() || form.username.trim().length < 3) {
    e.username = 'Tên đăng nhập phải có ít nhất 3 ký tự'
  } else if (!usernameRegex.test(form.username.trim())) {
    e.username = 'Tên đăng nhập chỉ được chứa chữ cái, số và . _ -'
  }
  if (!form.phone || !phoneRegex.test(form.phone.trim())) {
    e.phone = 'Số điện thoại phải gồm 10 chữ số hợp lệ (VD: 0901234567)'
  }
  if (!form.address.trim() || form.address.trim().length < 5) {
    e.address = 'Vui lòng nhập đầy đủ địa chỉ giao gas'
  }
  if (!form.password || form.password.length < 6) {
    e.password = 'Mật khẩu phải có ít nhất 6 ký tự'
  }
  if (form.password !== form.confirmPassword) {
    e.confirmPassword = 'Mật khẩu xác nhận không khớp'
  }
  errors.value = e
  return Object.keys(e).length === 0
}

async function handleRegister() {
  generalError.value = ''
  successMsg.value = ''
  if (!validateForm()) return

  loading.value = true
  try {
    await apiClient.post('/auth/register-customer', {
      name: form.name.trim(),
      username: form.username.trim(),
      phone: form.phone.trim(),
      address: form.address.trim(),
      customerTier: form.customerTier,
      password: form.password
    })

    successMsg.value = 'Đăng ký tài khoản khách hàng thành công! Đang chuyển hướng đến trang đăng nhập...'
    setTimeout(() => router.push('/login'), 1200)
  } catch (err) {
    if (err.fieldErrors && Object.keys(err.fieldErrors).length > 0) {
      errors.value = err.fieldErrors
    } else {
      generalError.value = err.message || 'Đăng ký tài khoản thất bại. Vui lòng kiểm tra lại thông tin.'
    }
  } finally {
    loading.value = false
  }
}
</script>
