<template>
  <EmployeeLayout :wide="true">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-orange-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Cấu Hình Cổng Cửa Hàng</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">Storefront 3D</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Chọn bình gas trưng bày trên vòng xoay 3D, ảnh &amp; nội dung trang /shop — đồng bộ trực tiếp với kho sản phẩm</p>
      </div>

      <div class="flex items-center gap-2 self-start sm:self-auto">
        <RouterLink
          to="/shop"
          target="_blank"
          class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-white border border-slate-300 hover:border-slate-800 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
        >
          <ShopIcon name="road" size="sm" />
          <span>Mở cửa hàng (/shop)</span>
        </RouterLink>
        <button
          v-if="canManage"
          type="button"
          :disabled="!dirty || saving"
          class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:bg-slate-300 disabled:cursor-not-allowed text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
          @click="save"
        >
          <ShopIcon name="check" size="sm" />
          <span>{{ saving ? 'Đang lưu…' : dirty ? 'Lưu thay đổi' : 'Đã lưu' }}</span>
        </button>
      </div>
    </div>

    <!-- Toast -->
    <div
      v-if="toast.message"
      class="mb-4 flex items-start justify-between gap-3 rounded-lg border px-4 py-2.5 text-xs"
      :class="toast.type === 'error' ? 'border-rose-200 bg-rose-50 text-rose-700' : 'border-emerald-200 bg-emerald-50 text-emerald-700'"
    >
      <span>{{ toast.message }}</span>
      <button class="font-bold" @click="toast.message = ''">Đóng</button>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải cấu hình &amp; danh sách sản phẩm trong kho…</p>
    </div>

    <div v-else class="grid grid-cols-1 xl:grid-cols-[320px_minmax(0,1fr)] gap-5 items-start">
      <!-- Cột trái: xem nhanh + thao tác -->
      <aside class="space-y-3 xl:sticky xl:top-20">
        <div class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
          <img :src="previewImage(heroImageKey)" alt="Ảnh mặt tiền cửa hàng" class="h-36 w-full object-cover" />
          <div class="p-4">
            <p class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Xem nhanh đoạn 1</p>
            <p class="mt-1 text-sm font-bold text-slate-900">{{ form['hero.titleTop'] }} {{ form['hero.titleBottom'] }}</p>
            <p class="mt-1 text-[11px] leading-5 text-slate-500">{{ form['hero.note'] }}</p>
            <div class="mt-3 border-t border-slate-100 pt-3 text-[11px] text-slate-600">
              <p class="font-semibold text-slate-800">{{ form['brand.name'] }}</p>
              <p>{{ form['contact.address'] }}</p>
              <p class="font-mono">{{ form['contact.hotline'] }} · {{ form['contact.hours'] }}</p>
            </div>
          </div>
        </div>

        <!-- Xem nhanh danh sách bình đang chọn cho 3D Showcase -->
        <div class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs">
          <div class="flex items-center justify-between mb-2">
            <p class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Vòng xoay 3D /shop</p>
            <span class="px-1.5 py-0.5 rounded bg-orange-50 text-orange-700 font-mono text-[10px] font-bold">
              {{ effectiveShowcasePreview.length }} SP
            </span>
          </div>
          <ol v-if="effectiveShowcasePreview.length" class="space-y-1.5 text-xs">
            <li
              v-for="(item, idx) in effectiveShowcasePreview"
              :key="item.id"
              class="flex items-center justify-between gap-2 rounded-md bg-slate-50 px-2.5 py-1.5 border border-slate-100"
            >
              <span class="truncate font-semibold text-slate-800">
                <span class="font-mono text-orange-600 mr-1">0{{ idx + 1 }}.</span>{{ item.containerType }}
              </span>
              <span class="font-mono text-[11px] text-slate-600 shrink-0">{{ formatCurrency(item.defaultMinPrice) }}</span>
            </li>
          </ol>
          <p v-else class="text-[11px] text-slate-400">Chưa có sản phẩm nào trong kho.</p>
          <p class="mt-2 text-[10px] leading-4 text-slate-400">
            {{ selectedIds.length ? 'Đang dùng thứ tự sản phẩm Admin chọn.' : 'Chưa chọn riêng → Tự động trưng bày toàn bộ sản phẩm trong kho.' }}
          </p>
        </div>

        <div class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs">
          <p class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-2">Thao tác nhanh</p>
          <button
            type="button"
            class="w-full inline-flex items-center justify-center gap-1.5 px-3 py-1.5 bg-slate-50 border border-slate-300 hover:border-slate-800 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
            @click="restoreDefaults"
          >
            Khôi phục nội dung mặc định
          </button>
        </div>
      </aside>

      <!-- Cột phải: form theo 4 đoạn -->
      <div class="space-y-4">
        <section
          v-for="group in STOREFRONT_GROUPS"
          :key="group.id"
          class="bg-white border border-slate-200 rounded-xl shadow-2xs overflow-hidden"
        >
          <header class="flex flex-wrap items-center justify-between gap-2 px-4 py-3 bg-slate-50 border-b border-slate-200">
            <div>
              <h3 class="text-sm font-bold text-slate-900">{{ group.label }}</h3>
              <p class="text-[11px] text-slate-500">{{ group.hint }}</p>
            </div>
            <RouterLink
              v-if="group.id === 'products'"
              to="/inventory"
              class="px-2.5 py-1 rounded-md bg-white border border-slate-300 hover:border-slate-800 text-[11px] font-semibold text-slate-700 transition-colors"
            >
              + Quản lý sản phẩm trong Kho
            </RouterLink>
          </header>

          <div class="p-4 grid grid-cols-1 md:grid-cols-2 gap-3.5">
            <template v-for="field in group.fields" :key="field.key">
              <!-- Chọn & chỉnh sản phẩm trưng bày 3D từ Kho thật -->
              <div v-if="field.type === 'featured-products'" class="md:col-span-2 space-y-3">
                <div class="flex flex-wrap items-center justify-between gap-2">
                  <div class="flex items-center gap-2">
                    <label class="block text-[11px] font-semibold text-slate-700">
                      {{ field.label }}
                    </label>
                    <span
                      v-if="savingFeatured"
                      class="rounded bg-orange-100 px-1.5 py-0.5 font-mono text-[10px] font-bold text-orange-700"
                    >
                      Đang lưu 3D…
                    </span>
                  </div>
                  <div class="flex items-center gap-2">
                    <button
                      type="button"
                      :disabled="savingFeatured || !inventoryList.length"
                      class="px-2.5 py-1 rounded border border-slate-300 bg-white hover:border-slate-800 disabled:opacity-50 text-[11px] font-semibold text-slate-700"
                      @click="selectAllInventory"
                    >
                      Chọn tất cả ({{ inventoryList.length }})
                    </button>
                    <button
                      type="button"
                      :disabled="savingFeatured"
                      class="px-2.5 py-1 rounded border border-slate-200 bg-slate-50 hover:border-slate-500 disabled:opacity-50 text-[11px] font-semibold text-slate-600"
                      @click="clearSelectedIds"
                    >
                      Tự động theo kho
                    </button>
                  </div>
                </div>

                <!-- Danh sách sản phẩm trong kho cho phép Admin chọn, sắp xếp và sửa nhanh -->
                <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div
                    v-for="inv in orderedInventoryCards"
                    :key="inv.id"
                    class="rounded-xl border p-3 transition-all"
                    :class="isFeatured(inv.id)
                      ? 'border-orange-500 bg-orange-50/35 shadow-2xs'
                      : 'border-slate-200 bg-white'"
                  >
                    <div class="flex items-start gap-3">
                      <span class="grid h-14 w-14 shrink-0 place-items-center overflow-hidden rounded-lg border border-slate-200 bg-slate-50">
                        <img
                          :src="resolveImageUrl(inv.imageUrl)"
                          :alt="inv.containerType"
                          class="h-full w-full object-contain p-1"
                          @error="(e) => (e.target.src = FALLBACK_IMAGE)"
                        />
                      </span>
                      <div class="min-w-0 flex-1">
                        <div class="flex items-center justify-between gap-2">
                          <p class="truncate text-xs font-bold text-slate-900">{{ inv.containerType }}</p>
                          <span
                            v-if="isFeatured(inv.id)"
                            class="shrink-0 rounded bg-orange-600 px-1.5 py-0.5 font-mono text-[10px] font-bold text-white"
                          >
                            #{{ featuredOrderOf(inv.id) + 1 }}
                          </span>
                        </div>
                        <p class="mt-0.5 font-mono text-xs font-bold text-orange-700">
                          {{ formatCurrency(inv.defaultMinPrice) }}
                          <span class="font-sans font-normal text-slate-500">· Tồn {{ inv.fullQuantity }} bình</span>
                        </p>
                        <p class="mt-0.5 line-clamp-1 text-[11px] text-slate-500">
                          {{ inv.description || 'Chưa có mô tả chi tiết' }}
                        </p>
                      </div>
                    </div>

                    <div class="mt-3 flex flex-wrap items-center justify-between gap-2 border-t border-slate-200/70 pt-2.5">
                      <div class="flex items-center gap-1.5">
                        <button
                          type="button"
                          class="rounded-md px-2.5 py-1 text-[11px] font-bold transition-colors"
                          :class="isFeatured(inv.id)
                            ? 'bg-slate-900 text-white hover:bg-slate-800'
                            : 'border border-slate-300 bg-white text-slate-700 hover:border-orange-600 hover:text-orange-700'"
                          @click="toggleFeatured(inv.id)"
                        >
                          {{ isFeatured(inv.id) ? '✓ Đang trưng bày' : '+ Đưa lên 3D' }}
                        </button>
                        <button
                          v-if="isFeatured(inv.id) && featuredOrderOf(inv.id) > 0"
                          type="button"
                          title="Đưa lên trước"
                          class="rounded border border-slate-300 bg-white px-2 py-1 text-[11px] font-bold text-slate-700 hover:bg-slate-100"
                          @click="moveFeatured(inv.id, -1)"
                        >↑</button>
                        <button
                          v-if="isFeatured(inv.id) && featuredOrderOf(inv.id) < selectedIds.length - 1"
                          type="button"
                          title="Đưa xuống sau"
                          class="rounded border border-slate-300 bg-white px-2 py-1 text-[11px] font-bold text-slate-700 hover:bg-slate-100"
                          @click="moveFeatured(inv.id, 1)"
                        >↓</button>
                      </div>

                      <button
                        v-if="canUpdateProduct"
                        type="button"
                        class="text-[11px] font-semibold text-sky-700 hover:underline"
                        @click="openQuickEdit(inv)"
                      >
                        Sửa sản phẩm
                      </button>
                    </div>
                  </div>
                </div>

                <!-- Form sửa nhanh giá / mô tả / ảnh sản phẩm đang chọn -->
                <div v-if="editingProduct" class="rounded-xl border-2 border-slate-900 bg-slate-50 p-4 space-y-3">
                  <div class="flex items-center justify-between">
                    <p class="text-xs font-bold text-slate-900">
                      Chỉnh thông tin sản phẩm trưng bày: {{ editingProduct.containerType }}
                    </p>
                    <button type="button" class="text-xs font-semibold text-slate-500 hover:text-slate-900" @click="editingProduct = null">
                      Đóng
                    </button>
                  </div>
                  <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    <div>
                      <label class="block text-[11px] font-semibold text-slate-600 mb-1">Tên hiển thị loại bình</label>
                      <input
                        v-model="editingProduct.containerType"
                        type="text"
                        class="w-full px-3 py-1.5 text-xs bg-white border border-slate-300 rounded-lg"
                      />
                    </div>
                    <div>
                      <label class="block text-[11px] font-semibold text-slate-600 mb-1">Giá bán tham khảo (VNĐ)</label>
                      <input
                        v-model.number="editingProduct.defaultMinPrice"
                        type="number"
                        min="0"
                        class="w-full px-3 py-1.5 text-xs bg-white border border-slate-300 rounded-lg font-mono"
                      />
                    </div>
                    <div class="sm:col-span-2">
                      <label class="block text-[11px] font-semibold text-slate-600 mb-1">Mô tả sản phẩm</label>
                      <textarea
                        v-model="editingProduct.description"
                        rows="2"
                        class="w-full px-3 py-1.5 text-xs bg-white border border-slate-300 rounded-lg"
                      ></textarea>
                    </div>
                    <div class="sm:col-span-2 flex flex-wrap items-center gap-2">
                      <input
                        v-model="editingProduct.imageUrl"
                        type="text"
                        placeholder="/products/binh-12kg-xam.jpg hoặc /uploads/..."
                        class="flex-1 min-w-[200px] px-3 py-1.5 text-xs bg-white border border-slate-300 rounded-lg font-mono"
                      />
                      <button
                        v-if="canUploadFile"
                        type="button"
                        class="px-3 py-1.5 rounded-lg border border-slate-300 bg-white text-xs font-semibold text-slate-700 hover:border-slate-800"
                        @click="pickProductImage"
                      >
                        Tải ảnh SP
                      </button>
                      <button
                        v-if="canUpdateProduct"
                        type="button"
                        :disabled="savingProduct"
                        class="px-4 py-1.5 rounded-lg bg-orange-600 hover:bg-orange-700 disabled:opacity-50 text-white text-xs font-bold"
                        @click="saveQuickProduct"
                      >
                        {{ savingProduct ? 'Đang cập nhật…' : 'Cập nhật sản phẩm vào Kho' }}
                      </button>
                    </div>
                  </div>
                </div>
              </div>

              <!-- Trường ảnh -->
              <div v-else-if="field.type === 'image'" class="md:col-span-2">
                <label class="block text-[11px] font-semibold text-slate-600 mb-1.5">{{ field.label }}</label>
                <div class="flex flex-col sm:flex-row gap-3">
                  <div class="relative w-full sm:w-56 shrink-0 overflow-hidden rounded-lg border border-slate-200 bg-slate-50">
                    <img :src="previewImage(field.key)" :alt="field.label" class="h-32 w-full object-cover" />
                    <span
                      v-if="uploadingKey === field.key"
                      class="absolute inset-0 grid place-items-center bg-slate-900/60 text-[11px] font-semibold text-white"
                    >
                      Đang tải ảnh…
                    </span>
                  </div>

                  <div class="flex-1 min-w-0">
                    <div class="flex flex-wrap items-center gap-2">
                      <button
                        v-if="canUploadFile"
                        type="button"
                        class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg transition-colors"
                        :disabled="uploadingKey === field.key"
                        @click="pickFile(field.key)"
                      >
                        <ShopIcon name="plus" size="sm" />
                        Tải ảnh lên
                      </button>
                      <span class="text-[10px] text-slate-400">PNG · JPG · WEBP, tối đa 2MB</span>
                    </div>

                    <input
                      v-model="form[field.key]"
                      type="text"
                      class="mt-2 w-full px-3 py-1.5 text-xs text-slate-900 bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white transition-colors font-mono"
                      placeholder="/storefront/hero.png hoặc /uploads/..."
                    />

                    <div class="mt-2 flex flex-wrap gap-1.5">
                      <button
                        v-for="preset in STOREFRONT_PRESET_IMAGES"
                        :key="preset.value"
                        type="button"
                        class="px-2 py-0.5 rounded border text-[10px] font-semibold transition-colors"
                        :class="form[field.key] === preset.value
                          ? 'border-slate-900 bg-slate-900 text-white'
                          : 'border-slate-200 bg-white text-slate-600 hover:border-slate-800'"
                        @click="form[field.key] = preset.value"
                      >
                        {{ preset.label }}
                      </button>
                    </div>
                  </div>
                </div>
              </div>

              <!-- Trường chữ nhiều dòng -->
              <div v-else-if="field.type === 'textarea'" class="md:col-span-2">
                <label class="block text-[11px] font-semibold text-slate-600 mb-1.5">{{ field.label }}</label>
                <textarea
                  v-model="form[field.key]"
                  rows="2"
                  class="w-full px-3 py-1.5 text-xs text-slate-900 bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white transition-colors resize-y"
                ></textarea>
              </div>

              <!-- Trường chữ một dòng -->
              <div v-else>
                <label class="block text-[11px] font-semibold text-slate-600 mb-1.5">{{ field.label }}</label>
                <input
                  v-model="form[field.key]"
                  type="text"
                  class="w-full px-3 py-1.5 text-xs text-slate-900 bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white transition-colors"
                />
              </div>
            </template>
          </div>
        </section>

        <!-- Lưu ở cuối form -->
        <div class="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-2xs">
          <p class="text-[11px] text-slate-500">
            {{ dirty ? 'Có thay đổi chưa lưu.' : 'Mọi thay đổi đã được lưu.' }}
            <span class="text-slate-400">Các thay đổi áp dụng ngay lên trang /shop.</span>
          </p>
          <button
            v-if="canManage"
            type="button"
            :disabled="!dirty || saving"
            class="inline-flex items-center gap-1.5 px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:bg-slate-300 disabled:cursor-not-allowed text-white text-xs font-semibold rounded-lg transition-colors"
            @click="save"
          >
            <ShopIcon name="check" size="sm" />
            <span>{{ saving ? 'Đang lưu…' : 'Lưu thay đổi' }}</span>
          </button>
        </div>
      </div>
    </div>

    <input
      ref="fileInput"
      type="file"
      accept="image/png,image/jpeg,image/webp"
      class="hidden"
      @change="onFilePicked"
    />
    <input
      ref="productFileInput"
      type="file"
      accept="image/png,image/jpeg,image/webp"
      class="hidden"
      @change="onProductFilePicked"
    />
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ShopIcon from '../components/shop/ShopIcon.vue'
import inventoryService from '../services/inventoryService.js'
import storefrontService, { loadStorefrontContent } from '../services/storefrontService.js'
import { FALLBACK_IMAGE, formatCurrency, resolveImageUrl } from '../utils/shop.js'
import { STOREFRONT_FALLBACK, STOREFRONT_GROUPS, STOREFRONT_PRESET_IMAGES } from '../utils/storefront.js'
import { usePermissions } from '../composables/usePermissions.js'

const { hasPermission } = usePermissions()
const canManage = computed(() => hasPermission('STOREFRONT_SETTING_MANAGE'))
const canViewInventory = computed(() => hasPermission('INVENTORY_VIEW'))
const canUploadFile = computed(() => hasPermission('FILE_UPLOAD'))
const canUpdateProduct = computed(() => hasPermission('PRODUCT_UPDATE'))

const MAX_IMAGE_SIZE = 2 * 1024 * 1024

const form = reactive({ ...STOREFRONT_FALLBACK })
const original = ref({ ...STOREFRONT_FALLBACK })
const inventoryList = ref([])
const loading = ref(true)
const saving = ref(false)
const savingFeatured = ref(false)
const savingProduct = ref(false)
const editingProduct = ref(null)
const uploadingKey = ref('')
const uploadKey = ref('')
const fileInput = ref(null)
const productFileInput = ref(null)
const toast = reactive({ message: '', type: 'success' })

const heroImageKey = 'hero.image'

const selectedIds = computed(() =>
  String(form['products.featuredIds'] || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
)

const orderedInventoryCards = computed(() => {
  const rank = new Map(selectedIds.value.map((id, i) => [id, i]))
  return [...inventoryList.value].sort((a, b) => {
    const ra = rank.has(a.id) ? rank.get(a.id) : 999
    const rb = rank.has(b.id) ? rank.get(b.id) : 999
    if (ra !== rb) return ra - rb
    return (a.containerType || '').localeCompare(b.containerType || '')
  })
})

const effectiveShowcasePreview = computed(() => {
  if (!selectedIds.value.length) return inventoryList.value
  const map = new Map(inventoryList.value.map((item) => [item.id, item]))
  const chosen = selectedIds.value.map((id) => map.get(id)).filter(Boolean)
  return chosen.length ? chosen : inventoryList.value
})

function isFeatured(id) {
  return selectedIds.value.includes(id)
}

function featuredOrderOf(id) {
  return selectedIds.value.indexOf(id)
}

async function persistFeaturedIds(nextIds, message) {
  if (!canManage.value) return
  if (savingFeatured.value) return
  const prevSerialized = form['products.featuredIds'] || ''
  const nextSerialized = nextIds.join(',')
  form['products.featuredIds'] = nextSerialized
  savingFeatured.value = true
  try {
    const content = await storefrontService.updateContent({ 'products.featuredIds': nextSerialized })
    const savedValue = content['products.featuredIds'] ?? nextSerialized
    form['products.featuredIds'] = savedValue
    original.value['products.featuredIds'] = savedValue
    notify(message || 'Đã cập nhật vòng xoay 3D lên trang chủ (/shop)')
  } catch (err) {
    form['products.featuredIds'] = prevSerialized
    notify(err?.message || 'Không lưu được cấu hình vòng xoay 3D', 'error')
  } finally {
    savingFeatured.value = false
  }
}

function toggleFeatured(id) {
  const list = [...selectedIds.value]
  const idx = list.indexOf(id)
  const itemName = inventoryList.value.find((i) => i.id === id)?.containerType || 'sản phẩm'
  let msg = ''
  if (idx >= 0) {
    list.splice(idx, 1)
    msg = `Đã gỡ "${itemName}" khỏi danh sách ghim 3D trên /shop`
  } else {
    list.push(id)
    msg = `Đã đưa "${itemName}" lên vòng xoay 3D trang chủ (/shop)`
  }
  persistFeaturedIds(list, msg)
}

function moveFeatured(id, delta) {
  const list = [...selectedIds.value]
  const idx = list.indexOf(id)
  const targetIdx = idx + delta
  if (idx < 0 || targetIdx < 0 || targetIdx >= list.length) return
  ;[list[idx], list[targetIdx]] = [list[targetIdx], list[idx]]
  persistFeaturedIds(list, 'Đã cập nhật thứ tự trưng bày 3D trên /shop')
}

function selectAllInventory() {
  persistFeaturedIds(
    inventoryList.value.map((i) => i.id),
    `Đã đưa toàn bộ ${inventoryList.value.length} sản phẩm lên vòng xoay 3D (/shop)`
  )
}

function clearSelectedIds() {
  persistFeaturedIds([], 'Đã chuyển về chế độ tự động lấy toàn bộ sản phẩm từ Kho')
}

function openQuickEdit(inv) {
  if (!canUpdateProduct.value) return
  editingProduct.value = { ...inv }
}

function pickProductImage() {
  if (!canUploadFile.value) return
  productFileInput.value?.click()
}

async function onProductFilePicked(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!canUploadFile.value) return
  if (!file || !editingProduct.value) return
  try {
    const data = await inventoryService.uploadImage(file, 'products')
    editingProduct.value.imageUrl = data.url
    notify('Đã tải ảnh sản phẩm, bấm "Cập nhật sản phẩm vào Kho" để lưu')
  } catch (err) {
    notify(err?.message || 'Không tải được ảnh sản phẩm', 'error')
  }
}

async function saveQuickProduct() {
  if (!canUpdateProduct.value) return
  if (!editingProduct.value || savingProduct.value) return
  savingProduct.value = true
  try {
    const { data: updated } = await inventoryService.updateInventory(editingProduct.value.id, editingProduct.value)
    inventoryList.value = inventoryList.value.map((i) => (i.id === updated.id ? { ...updated } : i))
    editingProduct.value = null
    notify(`Đã cập nhật sản phẩm "${updated.containerType}" trong Kho`)
  } catch (err) {
    notify(err?.message || 'Không cập nhật được sản phẩm', 'error')
  } finally {
    savingProduct.value = false
  }
}

const dirty = computed(() => {
  const source = original.value
  return Object.keys(STOREFRONT_FALLBACK).some((key) => (form[key] || '') !== (source[key] || ''))
})

function fillForm(content) {
  Object.keys(STOREFRONT_FALLBACK).forEach((key) => {
    form[key] = content[key] ?? STOREFRONT_FALLBACK[key]
  })
  original.value = { ...form }
}

function previewImage(key) {
  return resolveImageUrl(form[key] || STOREFRONT_FALLBACK[key])
}

function notify(message, type = 'success') {
  toast.message = message
  toast.type = type
}

function pickFile(key) {
  if (!canUploadFile.value) return
  uploadKey.value = key
  fileInput.value?.click()
}

async function onFilePicked(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!canUploadFile.value) return
  if (!file) return

  if (!file.type.startsWith('image/')) {
    notify('Chỉ nhận tệp ảnh PNG, JPG hoặc WEBP', 'error')
    return
  }
  if (file.size > MAX_IMAGE_SIZE) {
    notify('Ảnh vượt quá 2MB, vui lòng nén lại trước khi tải lên', 'error')
    return
  }

  const key = uploadKey.value
  uploadingKey.value = key
  try {
    const data = await storefrontService.uploadImage(file)
    form[key] = data.url
    notify('Đã tải ảnh lên, bấm “Lưu thay đổi” để áp dụng')
  } catch (err) {
    notify(err?.message || 'Không tải được ảnh lên máy chủ', 'error')
  } finally {
    uploadingKey.value = ''
  }
}

function restoreDefaults() {
  fillForm(STOREFRONT_FALLBACK)
  notify('Đã khôi phục nội dung mặc định trên form')
}

async function save() {
  if (!canManage.value) return
  if (!dirty.value || saving.value) return
  saving.value = true
  try {
    const payload = {}
    Object.keys(STOREFRONT_FALLBACK).forEach((key) => {
      if ((form[key] || '') !== (original.value[key] || '')) {
        payload[key] = form[key] || ''
      }
    })
    const content = await storefrontService.updateContent(payload)
    fillForm(content)
    notify(`Đã lưu ${Object.keys(payload).length} mục, cổng khách hàng /shop đã cập nhật`)
  } catch (err) {
    notify(err?.message || 'Không lưu được cấu hình cổng khách hàng', 'error')
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  try {
    const [content, invRes] = await Promise.all([
      loadStorefrontContent(true),
      canViewInventory.value
        ? inventoryService.getInventories().catch(() => ({ data: [] }))
        : Promise.resolve({ data: [] })
    ])
    fillForm(content)
    inventoryList.value = invRes?.data || []
  } finally {
    loading.value = false
  }
})
</script>
