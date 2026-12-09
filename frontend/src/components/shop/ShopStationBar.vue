<template>
  <nav
    aria-label="Thanh tiến độ các khu vực"
    class="pointer-events-none fixed bottom-4 left-1/2 z-30 -translate-x-1/2 px-3 transition-all duration-300"
    :class="hiddenAtFooter ? 'translate-y-6 opacity-0' : 'translate-y-0 opacity-100'"
  >
    <ol class="pointer-events-auto flex items-center gap-1 rounded-[4px] border-2 border-[#0b0f17] bg-white/95 p-1.5 shadow-[4px_4px_0_#f37021] backdrop-blur-md">
      <li v-for="(station, idx) in stations" :key="station.id" class="shrink-0">
        <button
          type="button"
          class="group relative flex flex-col items-start rounded-[2px] px-2.5 py-1.5 text-left transition-colors sm:px-3"
          :class="activeId === station.id ? 'bg-[#0b0f17] text-white' : 'text-slate-700 hover:bg-slate-100'"
          @click="scrollToStation(station.id)"
        >
          <span class="flex items-center gap-1.5 font-studio text-[10px] font-bold uppercase tracking-wider sm:text-[11px]">
            <span
              :class="activeId === station.id ? 'text-[#f37021]' : 'text-slate-500'"
            >0{{ idx + 1 }}</span>
            <span :class="activeId === station.id ? 'inline' : 'hidden md:inline'">
              {{ station.label }}
            </span>
          </span>
          <!-- Thanh tiến độ Frostwhistle (scaleX theo progress của từng act) -->
          <span
            aria-hidden="true"
            class="mt-1 block h-[3px] w-full overflow-hidden rounded-[1px]"
            :class="activeId === station.id ? 'bg-white/20' : 'bg-slate-200'"
          >
            <span
              class="block h-full origin-left bg-[#f37021] transition-transform duration-75"
              :style="{ transform: `scaleX(${progressMap[station.id] ?? 0})` }"
            ></span>
          </span>
        </button>
      </li>
    </ol>
  </nav>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'

const props = defineProps({
  stations: {
    type: Array,
    default: () => [
      { id: 'cua-hang', label: 'Cửa hàng' },
      { id: 'an-toan', label: 'Kiểm định' },
      { id: 'mat-hang', label: 'Model 3D' },
      { id: 'lien-he', label: 'Liên hệ' },
      { id: 'danh-muc', label: 'Danh mục' }
    ]
  }
})

const activeId = ref(props.stations[0]?.id || 'cua-hang')
const hiddenAtFooter = ref(false)
const progressMap = reactive({})
let rafId = 0

function measureStations() {
  const vh = window.innerHeight || 1
  let currentActive = props.stations[0]?.id

  for (const st of props.stations) {
    const el = document.getElementById(st.id)
    if (!el) continue
    const rect = el.getBoundingClientRect()
    const total = Math.max(1, rect.height - vh * 0.45)
    const raw = (vh * 0.45 - rect.top) / total
    const clamped = Math.min(1, Math.max(0, raw))
    progressMap[st.id] = clamped

    if (rect.top <= vh * 0.5 && rect.bottom >= vh * 0.25) {
      currentActive = st.id
    }
  }

  if (currentActive) {
    activeId.value = currentActive
  }

  const footerEl = document.querySelector('.shop-root footer')
  if (footerEl) {
    const fRect = footerEl.getBoundingClientRect()
    hiddenAtFooter.value = fRect.top < vh * 0.88
  }
}

function scheduleMeasure() {
  if (rafId) return
  rafId = requestAnimationFrame(() => {
    rafId = 0
    measureStations()
  })
}

function scrollToStation(id) {
  const target = document.getElementById(id)
  if (!target) return
  target.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

onMounted(() => {
  measureStations()
  window.addEventListener('scroll', scheduleMeasure, { passive: true })
  window.addEventListener('resize', scheduleMeasure)
})

onBeforeUnmount(() => {
  if (rafId) cancelAnimationFrame(rafId)
  window.removeEventListener('scroll', scheduleMeasure)
  window.removeEventListener('resize', scheduleMeasure)
})
</script>
