<template>
  <div
    ref="rootEl"
    class="relative overflow-hidden border-2 border-shop-ink bg-[#0b0f17] text-white shadow-[var(--shop-shade)]"
    @pointerenter="hovering = true"
    @pointerleave="hovering = false"
    @focusin="focusedInside = true"
    @focusout="focusedInside = false"
  >
    <!-- Lưới kỹ thuật phía sau + viền vát Cam FPT -->
    <div
      aria-hidden="true"
      class="pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_50%_42%,rgba(243,112,33,0.24),transparent_58%),linear-gradient(to_right,rgba(248,250,252,0.04)_1px,transparent_1px),linear-gradient(to_bottom,rgba(248,250,252,0.04)_1px,transparent_1px)] bg-[length:auto,44px_44px,44px_44px]"
    ></div>

    <!-- Ký hiệu ngắm góc kỹ thuật (Hard-edged Corner Crosshairs) -->
    <span aria-hidden="true" class="pointer-events-none absolute left-3 top-3 h-4 w-4 border-l-2 border-t-2 border-[#f37021]"></span>
    <span aria-hidden="true" class="pointer-events-none absolute right-3 top-3 h-4 w-4 border-r-2 border-t-2 border-[#f37021]"></span>

    <!-- Header Telemetry HUD -->
    <div class="relative z-10 flex flex-wrap items-center justify-between gap-3 border-b border-white/10 px-4 py-3 sm:px-6">
      <div class="flex items-center gap-3">
        <span class="inline-flex items-center gap-2 bg-[#f37021] px-2.5 py-1 font-studio text-[11px] font-bold uppercase tracking-wider text-[#0b0f17]">
          <span class="h-1.5 w-1.5 bg-[#0b0f17]"></span>
          {{ singleMode ? '3D INSPECTOR' : '3D ORBITAL CAROUSEL' }}
        </span>
        <span class="font-studio text-[11px] uppercase tracking-widest text-slate-300">
          Kéo ngang để xoay 360° {{ singleMode ? '' : '• Click bình bất kỳ để chọn' }}
        </span>
      </div>

      <div class="flex items-center gap-2">
        <button
          type="button"
          class="inline-flex h-8 items-center gap-1.5 rounded-[3px] border border-white/25 bg-white/5 px-2.5 font-studio text-[11px] font-bold uppercase tracking-wider text-white transition hover:border-[#f37021] hover:text-[#f37021]"
          :aria-pressed="autoRotate"
          @click="toggleAutoRotate"
        >
          {{ autoRotate ? 'Tạm dừng xoay' : 'Tự động xoay' }}
        </button>
      </div>
    </div>

    <!-- Sân khấu 3D chính + bảng thông số bên cạnh -->
    <div class="relative z-10 grid lg:grid-cols-[1.35fr_0.95fr]">
      <!-- Cột Trái: WebGL Canvas -->
      <div
        ref="canvasWrapEl"
        class="relative h-[380px] touch-pan-y select-none sm:h-[460px] lg:h-[520px]"
        :class="dragging ? 'cursor-grabbing' : 'cursor-grab'"
      >
        <div
          v-if="webglError && activeProduct"
          class="absolute inset-0 flex flex-col items-center justify-center gap-3 p-6 text-center"
        >
          <img
            :src="resolveImageUrl(activeProduct.imageUrl)"
            :alt="activeProduct.containerType"
            class="max-h-[240px] w-auto object-contain drop-shadow-[0_14px_24px_rgba(243,112,33,0.28)]"
            @error="(e) => (e.target.src = FALLBACK_IMAGE)"
          />
          <span class="rounded-[3px] border border-white/20 bg-white/5 px-2.5 py-1 font-studio text-[10px] uppercase tracking-wider text-slate-300">
            Hiển thị ảnh sản phẩm (Trình duyệt chưa bật WebGL)
          </span>
        </div>

        <div
          v-else-if="!webglReady || (loading && !displayProducts.length)"
          class="absolute inset-0 flex flex-col items-center justify-center gap-2 text-center text-slate-300"
        >
          <span class="h-8 w-8 animate-spin rounded-sm border-2 border-[#f37021] border-t-transparent"></span>
          <span class="font-studio text-xs uppercase tracking-widest">Đang tải dữ liệu sản phẩm 3D…</span>
        </div>

        <div
          v-else-if="!displayProducts.length"
          class="absolute inset-0 flex flex-col items-center justify-center gap-2 px-6 text-center text-slate-300"
        >
          <span class="font-studio text-xs uppercase tracking-widest text-[#ff8a3d]">Chưa có sản phẩm trưng bày</span>
          <p class="max-w-xs text-xs text-slate-400">Vui lòng kiểm tra kết nối máy chủ hoặc cấu hình sản phẩm trong kho.</p>
        </div>

        <!-- Nút điều hướng Carousel Trái / Phải (ẩn ở singleMode) -->
        <template v-if="!singleMode && displayProducts.length > 1">
          <button
            type="button"
            aria-label="Sản phẩm trước trong vòng xoay 3D"
            class="absolute left-3 top-1/2 z-20 flex h-11 w-11 -translate-y-1/2 items-center justify-center rounded-[3px] border-2 border-[#f37021] bg-[#0b0f17]/90 text-white shadow-[3px_3px_0_#f37021] transition hover:bg-[#f37021] hover:text-[#0b0f17]"
            @click="stepCarousel(-1)"
          >
            <ShopIcon name="arrowRight" size="md" class="rotate-180" />
          </button>
          <button
            type="button"
            aria-label="Sản phẩm tiếp theo trong vòng xoay 3D"
            class="absolute right-3 top-1/2 z-20 flex h-11 w-11 -translate-y-1/2 items-center justify-center rounded-[3px] border-2 border-[#f37021] bg-[#0b0f17]/90 text-white shadow-[3px_3px_0_#f37021] transition hover:bg-[#f37021] hover:text-[#0b0f17]"
            @click="stepCarousel(1)"
          >
            <ShopIcon name="arrowRight" size="md" />
          </button>
        </template>

        <!-- HUD góc dưới canvas -->
        <div class="pointer-events-none absolute inset-x-4 bottom-3 z-10 flex items-center justify-between font-studio text-[11px] uppercase tracking-widest text-slate-400">
          <span>MODEL {{ String(activeIndex + 1).padStart(2, '0') }}/{{ String(displayProducts.length).padStart(2, '0') }}</span>
          <span class="text-[#ff8a3d]">{{ activeProduct?.containerType }}</span>
        </div>
      </div>

      <!-- Cột Phải: HUD Thông số Kỹ thuật & Đặt Nhanh -->
      <div class="flex flex-col justify-between border-t border-white/10 bg-[#111827]/95 p-5 sm:p-7 lg:border-l lg:border-t-0">
        <div v-if="loading && !activeProduct" class="space-y-4">
          <div class="h-5 w-32 animate-pulse rounded bg-white/10"></div>
          <div class="h-8 w-48 animate-pulse rounded bg-white/15"></div>
          <div class="h-20 animate-pulse rounded bg-white/10"></div>
        </div>
        <div v-else-if="activeProduct" class="space-y-5">
          <div class="flex flex-wrap items-center justify-between gap-2">
            <span
              class="inline-flex items-center gap-2 rounded-[2px] px-2.5 py-1 font-studio text-[11px] font-bold uppercase tracking-wider"
              :class="activeProduct.inStock ? 'bg-emerald-950 text-emerald-300 ring-1 ring-emerald-500/40' : 'bg-red-950 text-red-300 ring-1 ring-red-500/40'"
            >
              <span class="h-1.5 w-1.5 bg-current"></span>
              {{ activeProduct.inStock ? `Sẵn kho (${activeProduct.availableFullQuantity} bình)` : 'Tạm hết hàng' }}
            </span>

            <span
              v-if="hasCustomerPrice"
              class="rounded-[2px] bg-[#0056a8] px-2.5 py-1 font-studio text-[11px] font-bold uppercase tracking-wider text-white"
            >
              Áp dụng giá riêng
            </span>
          </div>

          <div>
            <p class="font-studio text-[11px] font-bold uppercase tracking-[0.18em] text-[#ff8a3d]">
              Thông số sản phẩm đang chọn
            </p>
            <h3 class="shop-display mt-1.5 text-2xl text-white sm:text-3xl">
              {{ activeProduct.containerType }}
            </h3>
            <p class="mt-2.5 text-sm leading-relaxed text-slate-300">
              {{ activeProduct.description || 'Bình gas công nghiệp/dân dụng chính hãng, kiểm định van & màng co QR đầy đủ.' }}
            </p>
          </div>

          <div class="grid grid-cols-2 gap-3 border-y border-white/10 py-4 text-xs">
            <div>
              <span class="block font-studio uppercase text-slate-400">Quy chuẩn</span>
              <strong class="mt-1 block text-sm text-white">{{ activeSpecs.weight }}</strong>
            </div>
            <div>
              <span class="block font-studio uppercase text-slate-400">Đầu van</span>
              <strong class="mt-1 block text-sm text-white">{{ activeSpecs.valve }}</strong>
            </div>
            <div>
              <span class="block font-studio uppercase text-slate-400">Kiểm định</span>
              <strong class="mt-1 block text-sm text-emerald-300">Soap Test + Cân điện tử</strong>
            </div>
            <div>
              <span class="block font-studio uppercase text-slate-400">Thanh toán</span>
              <strong class="mt-1 block text-sm text-[#ff8a3d]">Cash / VietQR tại bếp</strong>
            </div>
          </div>

          <div>
            <p class="font-studio text-[11px] uppercase tracking-wider text-slate-400">
              {{ hasCustomerPrice ? 'Giá tài khoản của bạn' : 'Giá tham khảo niêm yết' }}
            </p>
            <div class="mt-1 flex flex-wrap items-baseline gap-3">
              <span class="font-studio text-3xl font-bold tabular-nums text-[#f37021]">
                {{ formatCurrency(activeProduct.effectivePrice) }}
              </span>
              <span v-if="hasCustomerPrice" class="font-studio text-sm text-slate-400 line-through">
                {{ formatCurrency(activeProduct.defaultMinPrice) }}
              </span>
            </div>
          </div>
        </div>

        <div class="mt-6 space-y-4">
          <div class="flex flex-wrap gap-3">
            <button
              type="button"
              class="shop-pill shop-pill--orange flex-1 text-xs"
              :disabled="!activeProduct?.inStock || activeProduct?.isFallback"
              @click="emit('add', activeProduct)"
            >
              <span>{{ activeProduct?.inStock ? 'Thêm vào giỏ' : 'Tạm hết hàng' }}</span>
              <span class="shop-pill-chip"><ShopIcon name="plus" size="sm" /></span>
            </button>
            <RouterLink
              v-if="activeProduct && !activeProduct.isFallback && !singleMode"
              :to="`/shop/product/${activeProduct.inventoryId}`"
              class="inline-flex min-h-[3rem] items-center justify-center rounded-[4px] border border-white/25 bg-white/5 px-4 font-studio text-xs font-bold uppercase tracking-wider text-white transition hover:border-[#f37021] hover:text-[#f37021]"
            >
              Chi tiết
            </RouterLink>
          </div>

          <!-- Bộ chuyển nhanh giữa các Model 3D trong vòng xoay -->
          <div v-if="!singleMode && displayProducts.length > 1" class="pt-1">
            <p class="mb-2 font-studio text-[10px] uppercase tracking-[0.16em] text-slate-400">
              Xoay nhanh tới sản phẩm:
            </p>
            <div class="grid grid-cols-2 gap-2">
              <button
                v-for="(item, idx) in displayProducts"
                :key="item.inventoryId || idx"
                type="button"
                class="flex items-center justify-between gap-2 rounded-[3px] border px-3 py-2 text-left text-xs font-bold transition"
                :class="idx === activeIndex
                  ? 'border-[#f37021] bg-[#f37021] text-[#0b0f17]'
                  : 'border-white/15 bg-white/5 text-slate-200 hover:border-white/40'"
                @click="selectIndex(idx)"
              >
                <span class="truncate">{{ item.containerType }}</span>
                <span class="font-studio text-[10px] opacity-80">0{{ idx + 1 }}</span>
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as THREE from 'three'
import gsap from 'gsap'
import ShopIcon from './ShopIcon.vue'
import { buildGasCylinderModel, detectCylinderArchetype, disposeObject3D } from '../../utils/gasModels3D.js'
import { formatCurrency, FALLBACK_IMAGE, resolveImageUrl } from '../../utils/shop.js'

const props = defineProps({
  products: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  singleMode: { type: Boolean, default: false },
  scrollProgress: { type: Number, default: 0 }
})

const emit = defineEmits(['add', 'select'])

const rootEl = ref(null)
const canvasWrapEl = ref(null)
const webglReady = ref(false)
const webglError = ref(false)
const activeIndex = ref(0)
const autoRotate = ref(true)
const dragging = ref(false)
const hovering = ref(false)
const focusedInside = ref(false)

const displayProducts = computed(() => {
  const list = Array.isArray(props.products) ? props.products : []
  return props.singleMode ? list.slice(0, 1) : list
})

const activeProduct = computed(() => displayProducts.value[activeIndex.value] || displayProducts.value[0])

const hasCustomerPrice = computed(() => {
  const p = activeProduct.value
  return p && Number(p.customerPrice || 0) > 0 && Number(p.customerPrice) !== Number(p.defaultMinPrice)
})

const activeSpecs = computed(() => {
  const type = detectCylinderArchetype(activeProduct.value?.containerType)
  if (type === '45kg') return { weight: '45 kg ruột + vỏ thép dày', valve: 'Van ren công nghiệp 2 chiều' }
  if (type === 'mini') return { weight: '250 g chuẩn áp suất', valve: 'Đầu gài chống nổ RVR' }
  if (type === '12kg-do') return { weight: '12 kg gas + tem kiểm định', valve: 'Van ngang cao cấp' }
  return { weight: '12 kg gas tinh khiết', valve: 'Van chụp / ngang chuẩn TCVN' }
})

// Three.js runtime references (ngoài reactivity Vue để đạt 60fps không overhead)
let renderer = null
let scene = null
let camera = null
let carouselGroup = null
let pedestalGroup = null
let modelGroups = []
let clock = null
let raycaster = null
let pointerNdc = new THREE.Vector2(-99, -99)
let resizeObserver = null
let intersectionObserver = null
let mediaQuery = null
let reducedMotion = false
let isOnscreen = true
let autoTimer = null

const orbitState = {
  ringAngle: 0,
  targetRingAngle: 0,
  inspectSpin: 0,
  inspectTilt: 0
}
let dragStartX = 0
let dragStartY = 0
let dragMoved = false
let orbitTween = null

function updateAriaLabel() {
  if (!renderer?.domElement) return
  const name = activeProduct.value?.containerType || 'Bình gas'
  renderer.domElement.setAttribute(
    'aria-label',
    `Trình xem mô hình 3D xoay vòng sản phẩm PolyGas. Đang hiển thị ${name}. Kéo để xoay 360 độ hoặc nhấn nút chuyển sản phẩm.`
  )
}

function getOrbitRadius(count) {
  if (props.singleMode || count <= 1) return 0
  if (count === 2) return 1.35
  if (count === 3) return 1.85
  return Math.min(2.45, 1.55 + count * 0.2)
}

function rebuildModels() {
  if (!carouselGroup) return
  for (const g of modelGroups) {
    carouselGroup.remove(g)
    disposeObject3D(g)
  }
  modelGroups = []

  const items = displayProducts.value
  const count = items.length
  const radius = getOrbitRadius(count)

  items.forEach((item, idx) => {
    const model = buildGasCylinderModel(item, idx)
    model.userData.baseScale = model.scale.x || 1
    if (props.singleMode || count <= 1) {
      model.position.set(0, -0.78, 0)
    } else {
      const theta = (idx / count) * Math.PI * 2
      model.position.set(Math.sin(theta) * radius, -0.78, Math.cos(theta) * radius)
    }
    carouselGroup.add(model)
    modelGroups.push(model)
  })

  if (activeIndex.value >= count) {
    activeIndex.value = 0
  }
  syncTargetAngle(true)
  updateAriaLabel()
}

function syncTargetAngle(immediate = false) {
  const count = displayProducts.value.length
  if (props.singleMode || count <= 1) {
    orbitState.ringAngle = 0
    orbitState.targetRingAngle = 0
    return
  }
  const step = (Math.PI * 2) / count
  const desired = -activeIndex.value * step
  // Tìm đường quay ngắn nhất quanh vòng tròn
  let delta = (desired - orbitState.ringAngle) % (Math.PI * 2)
  if (delta > Math.PI) delta -= Math.PI * 2
  if (delta < -Math.PI) delta += Math.PI * 2
  const finalAngle = orbitState.ringAngle + delta

  if (orbitTween) orbitTween.kill()

  if (immediate || reducedMotion) {
    orbitState.ringAngle = finalAngle
    orbitState.targetRingAngle = finalAngle
    if (carouselGroup) carouselGroup.rotation.y = finalAngle
  } else {
    orbitTween = gsap.to(orbitState, {
      ringAngle: finalAngle,
      duration: 0.78,
      ease: 'power3.out'
    })
  }
}

function selectIndex(idx) {
  const count = displayProducts.value.length
  if (!count) return
  activeIndex.value = ((idx % count) + count) % count
  emit('select', activeProduct.value)
  syncTargetAngle(false)
  updateAriaLabel()
}

function stepCarousel(dir) {
  selectIndex(activeIndex.value + dir)
}

function toggleAutoRotate() {
  autoRotate.value = !autoRotate.value
}

function restartAutoAdvance() {
  clearInterval(autoTimer)
  autoTimer = null
  if (props.singleMode || displayProducts.value.length <= 1) return
  autoTimer = setInterval(() => {
    if (
      autoRotate.value &&
      !reducedMotion &&
      isOnscreen &&
      !document.hidden &&
      !dragging.value &&
      !hovering.value &&
      !focusedInside.value
    ) {
      stepCarousel(1)
    }
  }, 4600)
}

function setupScene() {
  const container = canvasWrapEl.value
  if (!container) return

  const width = container.clientWidth || 640
  const height = container.clientHeight || 460

  try {
    scene = new THREE.Scene()

    camera = new THREE.PerspectiveCamera(46, width / height, 0.1, 100)
    camera.position.set(0, 1.45, props.singleMode ? 3.9 : 6.4)
    camera.lookAt(0, 0.25, 0)

    renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true })
  } catch (err) {
    console.warn('[ProductCarousel3D] WebGL initialization failed:', err)
    webglError.value = true
    webglReady.value = true
    return
  }
  renderer.setClearColor(0x000000, 0)
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
  renderer.setSize(width, height)
  renderer.outputColorSpace = THREE.SRGBColorSpace
  renderer.toneMapping = THREE.ACESFilmicToneMapping
  renderer.toneMappingExposure = 1.08
  renderer.shadowMap.enabled = true
  renderer.shadowMap.type = THREE.PCFSoftShadowMap

  renderer.domElement.className = 'block h-full w-full'
  renderer.domElement.setAttribute('role', 'img')
  updateAriaLabel()
  container.appendChild(renderer.domElement)

  // Hệ thống ánh sáng công nghiệp 3 điểm + viền Cam FPT
  const ambient = new THREE.AmbientLight(0xf8fafc, 0.72)
  scene.add(ambient)

  const keyLight = new THREE.DirectionalLight(0xffffff, 2.2)
  keyLight.position.set(3.5, 6.5, 4.8)
  keyLight.castShadow = true
  keyLight.shadow.mapSize.width = 1024
  keyLight.shadow.mapSize.height = 1024
  keyLight.shadow.camera.near = 0.5
  keyLight.shadow.camera.far = 20
  scene.add(keyLight)

  const fptRim = new THREE.DirectionalLight(0xf37021, 1.85)
  fptRim.position.set(-4.5, 2.5, -2.5)
  scene.add(fptRim)

  const blueRim = new THREE.DirectionalLight(0x38bdf8, 1.1)
  blueRim.position.set(4.0, 2.0, -3.5)
  scene.add(blueRim)

  // Đĩa bàn xoay gia công thép đen + vòng sáng Cam FPT
  pedestalGroup = new THREE.Group()
  const baseRadius = props.singleMode ? 1.1 : 3.25
  const discGeo = new THREE.CylinderGeometry(baseRadius, baseRadius * 1.04, 0.14, 64)
  const discMat = new THREE.MeshStandardMaterial({
    color: 0x0f172a,
    metalness: 0.7,
    roughness: 0.42
  })
  const disc = new THREE.Mesh(discGeo, discMat)
  disc.position.y = -0.88
  disc.receiveShadow = true
  pedestalGroup.add(disc)

  const glowRing = new THREE.Mesh(
    new THREE.TorusGeometry(baseRadius - 0.08, 0.022, 12, 72),
    new THREE.MeshBasicMaterial({ color: 0xf37021 })
  )
  glowRing.rotation.x = Math.PI / 2
  glowRing.position.y = -0.8
  pedestalGroup.add(glowRing)
  scene.add(pedestalGroup)

  carouselGroup = new THREE.Group()
  scene.add(carouselGroup)

  raycaster = new THREE.Raycaster()
  clock = new THREE.Clock()

  rebuildModels()
  webglReady.value = true

  // Pointer & Drag handlers trên DOM element
  const dom = renderer.domElement
  const onPointerDown = (e) => {
    dragging.value = true
    dragMoved = false
    dragStartX = e.clientX
    dragStartY = e.clientY
  }
  const onPointerMove = (e) => {
    const rect = dom.getBoundingClientRect()
    pointerNdc.x = ((e.clientX - rect.left) / rect.width) * 2 - 1
    pointerNdc.y = -((e.clientY - rect.top) / rect.height) * 2 + 1

    if (!dragging.value) return
    const dx = e.clientX - dragStartX
    const dy = e.clientY - dragStartY
    if (Math.abs(dx) > 4 || Math.abs(dy) > 4) dragMoved = true
    dragStartX = e.clientX
    dragStartY = e.clientY
    orbitState.inspectSpin += dx * 0.012
    orbitState.inspectTilt = Math.max(-0.35, Math.min(0.45, orbitState.inspectTilt + dy * 0.004))
  }
  const onPointerUp = () => {
    if (dragging.value && !dragMoved && !props.singleMode && raycaster && modelGroups.length > 1) {
      raycaster.setFromCamera(pointerNdc, camera)
      const hits = raycaster.intersectObjects(modelGroups, true)
      if (hits.length > 0) {
        let obj = hits[0].object
        while (obj && obj.parent !== carouselGroup) obj = obj.parent
        const clickedIndex = obj?.userData?.index
        if (typeof clickedIndex === 'number' && clickedIndex !== activeIndex.value) {
          selectIndex(clickedIndex)
        }
      }
    }
    dragging.value = false
  }
  const onPointerLeave = () => {
    dragging.value = false
    pointerNdc.set(-99, -99)
  }

  dom.addEventListener('pointerdown', onPointerDown)
  window.addEventListener('pointermove', onPointerMove)
  window.addEventListener('pointerup', onPointerUp)
  dom.addEventListener('pointerleave', onPointerLeave)

  container._threeCleanupListeners = () => {
    dom.removeEventListener('pointerdown', onPointerDown)
    window.removeEventListener('pointermove', onPointerMove)
    window.removeEventListener('pointerup', onPointerUp)
    dom.removeEventListener('pointerleave', onPointerLeave)
  }

  resizeObserver = new ResizeObserver((entries) => {
    const entry = entries[0]
    if (!entry || !renderer || !camera) return
    if (entry.contentRect.width <= 0 || entry.contentRect.height <= 0) return
    const w = Math.max(200, entry.contentRect.width)
    const h = Math.max(240, entry.contentRect.height)
    camera.aspect = w / h
    camera.updateProjectionMatrix()
    renderer.setSize(w, h)
  })
  resizeObserver.observe(container)

  let activeDom = dom
  renderer.setAnimationLoop(() => renderFrame(activeDom))
}

function renderFrame(domEl) {
  if (!renderer || !scene || !camera || !clock) return
  const dt = Math.min(clock.getDelta(), 0.08)

  const targetCamY = 1.45 + (props.scrollProgress - 0.5) * 0.35 + orbitState.inspectTilt * 1.1
  camera.position.y += (targetCamY - camera.position.y) * 0.08
  camera.lookAt(0, 0.25, 0)

  if (carouselGroup) {
    carouselGroup.rotation.y = orbitState.ringAngle
  }

  modelGroups.forEach((group, idx) => {
    const isFocused = idx === activeIndex.value
    const base = group.userData.baseScale || 1
    if (isFocused) {
      if (!reducedMotion && autoRotate.value && !dragging.value) {
        group.rotation.y += dt * 0.65
      }
      group.rotation.y += orbitState.inspectSpin * 0.14
      orbitState.inspectSpin *= 0.86
      const targetY = props.singleMode ? -0.78 : -0.62
      group.position.y += (targetY - group.position.y) * 0.1
      const targetS = base * (props.singleMode ? 1 : 1.09)
      const nextS = group.scale.x + (targetS - group.scale.x) * 0.1
      group.scale.setScalar(nextS)
    } else {
      if (!reducedMotion && autoRotate.value) {
        group.rotation.y += dt * 0.25
      }
      group.position.y += (-0.82 - group.position.y) * 0.1
      const targetS = base * 0.86
      const nextS = group.scale.x + (targetS - group.scale.x) * 0.1
      group.scale.setScalar(nextS)
    }
  })

  if (domEl && pointerNdc.x > -2 && !dragging.value && modelGroups.length > 0) {
    raycaster.setFromCamera(pointerNdc, camera)
    const hits = raycaster.intersectObjects(modelGroups, true)
    domEl.style.cursor = hits.length > 0 ? 'pointer' : 'grab'
  }

  renderer.render(scene, camera)
}

function handleVisibilityChange() {
  if (!renderer) return
  if (document.hidden) {
    renderer.setAnimationLoop(null)
  } else if (isOnscreen) {
    clock?.getDelta()
    renderer.setAnimationLoop(() => renderFrame(renderer?.domElement))
  }
}

watch(
  () =>
    (props.products || [])
      .map((p) => `${p.inventoryId}:${p.effectivePrice}:${p.containerType}:${p.availableFullQuantity}`)
      .join('|'),
  () => {
    rebuildModels()
    restartAutoAdvance()
  }
)

onMounted(() => {
  mediaQuery = window.matchMedia('(prefers-reduced-motion: reduce)')
  reducedMotion = mediaQuery.matches
  if (reducedMotion) autoRotate.value = false

  const onMotionChange = (e) => {
    reducedMotion = e.matches
    if (reducedMotion) autoRotate.value = false
  }
  mediaQuery.addEventListener('change', onMotionChange)
  mediaQuery._cleanup = () => mediaQuery.removeEventListener('change', onMotionChange)

  setupScene()
  restartAutoAdvance()

  intersectionObserver = new IntersectionObserver(([entry]) => {
    isOnscreen = Boolean(entry?.isIntersecting)
  })
  if (rootEl.value) intersectionObserver.observe(rootEl.value)
  document.addEventListener('visibilitychange', handleVisibilityChange)
})

onBeforeUnmount(() => {
  clearInterval(autoTimer)
  if (orbitTween) orbitTween.kill()
  if (resizeObserver) resizeObserver.disconnect()
  if (intersectionObserver) intersectionObserver.disconnect()
  if (mediaQuery?._cleanup) mediaQuery._cleanup()
  document.removeEventListener('visibilitychange', handleVisibilityChange)
  if (canvasWrapEl.value?._threeCleanupListeners) {
    canvasWrapEl.value._threeCleanupListeners()
  }

  if (renderer) {
    renderer.setAnimationLoop(null)
    if (scene) disposeObject3D(scene)
    renderer.dispose()
    if (renderer.domElement?.parentNode) {
      renderer.domElement.parentNode.removeChild(renderer.domElement)
    }
    renderer = null
    scene = null
    camera = null
  }
})
</script>
