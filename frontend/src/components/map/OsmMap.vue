<template>
  <!-- Bản đồ OSM thuần (không cần thư viện ngoài): tile + marker + kéo/thu phóng -->
  <div
    ref="container"
    class="relative overflow-hidden bg-slate-100 border border-slate-200 rounded-xl select-none touch-none"
    :class="cursorClass"
    :style="{ height: typeof height === 'number' ? height + 'px' : height }"
    @pointerdown="onPointerDown"
    @pointermove="onPointerMove"
    @pointerup="onPointerUp"
    @pointercancel="onPointerUp"
    @pointerleave="onPointerUp"
  >
    <!-- Lưới bản đồ -->
    <img
      v-for="tile in tiles"
      :key="tile.key"
      :src="tile.url"
      alt=""
      draggable="false"
      class="absolute w-64 h-64 pointer-events-none"
      :style="{ left: tile.left + 'px', top: tile.top + 'px' }"
      @error="onTileError"
    />

    <!-- Điểm ghim -->
    <button
      v-for="marker in markersOnScreen"
      :key="marker.id"
      type="button"
      class="absolute -translate-x-1/2 -translate-y-full group focus:outline-none"
      :style="{ left: marker.x + 'px', top: marker.y + 'px', zIndex: marker.selected ? 20 : 10 }"
      :title="marker.label"
      @pointerdown.stop
      @click.stop="$emit('select', marker.raw)"
    >
      <svg
        viewBox="0 0 24 24"
        class="drop-shadow-sm transition-transform"
        :class="[marker.kind === 'order' ? 'w-6 h-7' : 'w-7 h-8', marker.selected ? 'scale-125' : 'group-hover:scale-110']"
        :style="{ color: marker.color }"
      >
        <path fill="currentColor" stroke="white" stroke-width="1.2" d="M12 22s7-6.1 7-12A7 7 0 1 0 5 10c0 5.9 7 12 7 12z" />
        <circle cx="12" cy="10" r="2.7" fill="white" />
      </svg>
      <span
        v-if="showLabels && marker.label"
        class="absolute left-1/2 -translate-x-1/2 top-full mt-0.5 whitespace-nowrap rounded bg-white/95 border border-slate-200 px-1.5 py-0.5 text-[10px] font-semibold text-slate-700 shadow-2xs"
      >
        {{ marker.label }}
      </span>
    </button>

    <!-- Điều khiển thu phóng -->
    <div class="absolute top-2 right-2 flex flex-col bg-white border border-slate-200 rounded-lg overflow-hidden shadow-sm z-30">
      <button type="button" class="px-2 py-1 text-sm font-bold text-slate-700 hover:bg-slate-50" title="Phóng to" @click.stop="changeZoom(1)">+</button>
      <button type="button" class="px-2 py-1 text-sm font-bold text-slate-700 hover:bg-slate-50 border-t border-slate-200" title="Thu nhỏ" @click.stop="changeZoom(-1)">−</button>
    </div>

    <div class="absolute bottom-0 right-0 z-30 bg-white/85 px-1.5 py-0.5 text-[9px] text-slate-500">
      © OpenStreetMap
    </div>

    <div
      v-if="pickable"
      class="absolute bottom-2 left-2 z-30 bg-white/95 border border-slate-200 rounded px-2 py-1 text-[10px] font-medium text-slate-600"
    >
      Nhấp lên bản đồ để chọn toạ độ
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'

const props = defineProps({
  markers: { type: Array, default: () => [] },
  center: { type: Object, default: () => ({ lat: 10.7769, lng: 106.7009 }) },
  zoom: { type: Number, default: 12 },
  height: { type: [Number, String], default: 460 },
  pickable: { type: Boolean, default: false },
  showLabels: { type: Boolean, default: true },
  selectedId: { type: [String, Number], default: null }
})

const emit = defineEmits(['select', 'pick'])

const TILE_SIZE = 256
const MIN_ZOOM = 4
const MAX_ZOOM = 18

const container = ref(null)
const zoomLevel = ref(props.zoom)
const centerPoint = ref({ ...props.center })
const viewport = reactive({ width: 800, height: 460 })
const dragging = ref(false)
let drag = null

const cursorClass = computed(() => {
  if (dragging.value) return 'cursor-grabbing'
  return props.pickable ? 'cursor-crosshair' : 'cursor-grab'
})

function worldSize() {
  return TILE_SIZE * Math.pow(2, zoomLevel.value)
}

function project(lat, lng) {
  const size = worldSize()
  const safeLat = Math.max(Math.min(lat, 85.05112878), -85.05112878)
  const sin = Math.sin((safeLat * Math.PI) / 180)
  return {
    x: ((lng + 180) / 360) * size,
    y: (0.5 - Math.log((1 + sin) / (1 - sin)) / (4 * Math.PI)) * size
  }
}

function unproject(x, y) {
  const size = worldSize()
  const n = Math.PI - (2 * Math.PI * y) / size
  return {
    lat: (180 / Math.PI) * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n))),
    lng: (x / size) * 360 - 180
  }
}

/** Toạ độ pixel của góc trên-trái khung nhìn */
const origin = computed(() => {
  const point = project(centerPoint.value.lat, centerPoint.value.lng)
  return { x: point.x - viewport.width / 2, y: point.y - viewport.height / 2 }
})

const tiles = computed(() => {
  const { x, y } = origin.value
  const tileCount = Math.pow(2, zoomLevel.value)
  const startX = Math.floor(x / TILE_SIZE)
  const startY = Math.floor(y / TILE_SIZE)
  const endX = Math.floor((x + viewport.width) / TILE_SIZE)
  const endY = Math.floor((y + viewport.height) / TILE_SIZE)
  const result = []

  for (let tileX = startX; tileX <= endX; tileX += 1) {
    for (let tileY = startY; tileY <= endY; tileY += 1) {
      if (tileY < 0 || tileY >= tileCount) continue
      const wrappedX = ((tileX % tileCount) + tileCount) % tileCount
      result.push({
        key: `${zoomLevel.value}-${tileX}-${tileY}`,
        url: `https://tile.openstreetmap.org/${zoomLevel.value}/${wrappedX}/${tileY}.png`,
        left: Math.round(tileX * TILE_SIZE - x),
        top: Math.round(tileY * TILE_SIZE - y)
      })
    }
  }
  return result
})

const markersOnScreen = computed(() => {
  const { x, y } = origin.value
  return props.markers
    .filter(marker => Number.isFinite(Number(marker.lat)) && Number.isFinite(Number(marker.lng)))
    .map(marker => {
      const point = project(Number(marker.lat), Number(marker.lng))
      return {
        ...marker,
        raw: marker,
        x: Math.round(point.x - x),
        y: Math.round(point.y - y),
        selected: props.selectedId != null && String(props.selectedId) === String(marker.id)
      }
    })
    .filter(marker => marker.x > -80 && marker.y > -80 &&
      marker.x < viewport.width + 80 && marker.y < viewport.height + 80)
})

function measure() {
  if (!container.value) return
  viewport.width = container.value.clientWidth || 800
  viewport.height = container.value.clientHeight || 460
}

function changeZoom(step) {
  const next = Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, zoomLevel.value + step))
  if (next === zoomLevel.value) return
  zoomLevel.value = next
}

function localPoint(event) {
  const rect = container.value?.getBoundingClientRect()
  if (!rect) return { x: 0, y: 0 }
  return { x: event.clientX - rect.left, y: event.clientY - rect.top }
}

function onPointerDown(event) {
  if (event.button !== 0) return
  dragging.value = true
  drag = {
    startX: event.clientX,
    startY: event.clientY,
    center: { ...centerPoint.value },
    moved: false
  }
}

function onPointerMove(event) {
  if (!drag) return
  const dx = event.clientX - drag.startX
  const dy = event.clientY - drag.startY
  if (!drag.moved && Math.abs(dx) < 4 && Math.abs(dy) < 4) return
  drag.moved = true
  const start = project(drag.center.lat, drag.center.lng)
  centerPoint.value = unproject(start.x - dx, start.y - dy)
}

function onPointerUp(event) {
  if (!drag) {
    dragging.value = false
    return
  }
  const wasDrag = drag.moved
  drag = null
  dragging.value = false
  if (wasDrag || !props.pickable || !container.value) return

  const point = localPoint(event)
  const originPoint = origin.value
  const picked = unproject(originPoint.x + point.x, originPoint.y + point.y)
  emit('pick', { lat: Number(picked.lat.toFixed(6)), lng: Number(picked.lng.toFixed(6)) })
}

function onTileError(event) {
  if (event?.target) event.target.style.display = 'none'
}

watch(() => props.center, value => {
  if (value) centerPoint.value = { ...value }
}, { deep: true })

watch(() => props.zoom, value => {
  if (Number.isFinite(value)) zoomLevel.value = Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, value))
})

onMounted(() => {
  measure()
  window.addEventListener('resize', measure)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', measure)
})

defineExpose({ measure, recenter: (lat, lng) => { centerPoint.value = { lat, lng } } })
</script>
