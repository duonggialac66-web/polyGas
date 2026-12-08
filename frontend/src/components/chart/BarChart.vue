<template>
  <div class="relative w-full select-none">
    <!-- Legend & Mode Toggle -->
    <div class="flex flex-wrap items-center justify-between gap-2 mb-3">
      <div class="flex flex-wrap items-center gap-3 text-[11px] font-semibold text-slate-600">
        <span
          v-for="s in activeSeriesMeta"
          :key="s.key"
          class="inline-flex items-center gap-1.5"
        >
          <span class="w-2.5 h-2.5 rounded-xs" :style="{ backgroundColor: s.color }"></span>
          <span>{{ s.label }}</span>
        </span>
      </div>

      <div class="inline-flex rounded-lg border border-slate-200 bg-slate-50 p-0.5 text-[11px] font-semibold">
        <button
          type="button"
          @click="mode = 'FULL'"
          class="px-2.5 py-1 rounded-md transition-colors"
          :class="mode === 'FULL' ? 'bg-slate-900 text-white' : 'text-slate-600 hover:text-slate-900'"
        >
          Bình Đầy (FULL)
        </button>
        <button
          type="button"
          @click="mode = 'EMPTY'"
          class="px-2.5 py-1 rounded-md transition-colors"
          :class="mode === 'EMPTY' ? 'bg-slate-900 text-white' : 'text-slate-600 hover:text-slate-900'"
        >
          Vỏ Rỗng (EMPTY)
        </button>
      </div>
    </div>

    <!-- Responsive SVG Chart (Offline-safe, zero external chart library) -->
    <div class="relative w-full overflow-x-auto">
      <svg
        :viewBox="`0 0 ${svgWidth} ${svgHeight}`"
        class="w-full min-w-[560px] h-64 overflow-visible"
        role="img"
        aria-label="Biểu đồ xuất nhập kho 12 tháng"
      >
        <!-- Horizontal Grid Lines & Y-Axis Labels -->
        <g v-for="tick in yTicks" :key="tick.value">
          <line
            :x1="padding.left"
            :x2="svgWidth - padding.right"
            :y1="tick.y"
            :y2="tick.y"
            stroke="#e2e8f0"
            stroke-dasharray="3 3"
            stroke-width="1"
          />
          <text
            :x="padding.left - 8"
            :y="tick.y + 3"
            text-anchor="end"
            class="fill-slate-400 text-[10px] font-mono"
          >
            {{ tick.value }}
          </text>
        </g>

        <!-- Base X-Axis Line -->
        <line
          :x1="padding.left"
          :x2="svgWidth - padding.right"
          :y1="baselineY"
          :y2="baselineY"
          stroke="#cbd5e1"
          stroke-width="1.2"
        />

        <!-- 12 Month Groups -->
        <g
          v-for="(point, idx) in normalizedSeries"
          :key="point.month || idx"
          @mouseenter="hoveredIndex = idx"
          @mouseleave="hoveredIndex = null"
          class="cursor-pointer"
        >
          <!-- Hover Highlight Column -->
          <rect
            :x="groupX(idx)"
            :y="padding.top"
            :width="groupWidth"
            :height="plotHeight"
            rx="4"
            :fill="hoveredIndex === idx ? '#f1f5f9' : 'transparent'"
          />

          <!-- Two Bars per Month (Inbound vs Outbound) -->
          <template v-for="(bar, bIdx) in barsForPoint(point, idx)" :key="bar.key">
            <rect
              :x="bar.x"
              :y="bar.y"
              :width="barWidth"
              :height="bar.height"
              rx="3"
              :fill="bar.color"
              :opacity="bar.value === 0 ? 0.35 : 0.92"
              class="transition-all duration-200"
            />
            <!-- Show 0 or non-zero indicator cleanly when hovered -->
            <text
              v-if="hoveredIndex === idx"
              :x="bar.x + barWidth / 2"
              :y="Math.max(padding.top + 10, bar.y - 5)"
              text-anchor="middle"
              class="fill-slate-800 text-[10px] font-mono font-bold"
            >
              {{ bar.value }}
            </text>
          </template>

          <!-- X-Axis Month Label -->
          <text
            :x="groupX(idx) + groupWidth / 2"
            :y="baselineY + 16"
            text-anchor="middle"
            class="text-[10px] font-mono"
            :class="hoveredIndex === idx ? 'fill-slate-900 font-bold' : 'fill-slate-500'"
          >
            {{ point.label || point.month }}
          </text>
        </g>
      </svg>
    </div>

    <!-- Interactive Tooltip Banner -->
    <div
      v-if="hoveredPoint"
      class="mt-2 px-3 py-2 rounded-lg bg-slate-900 text-white text-xs flex flex-wrap items-center justify-between gap-2"
    >
      <span class="font-bold font-mono">Tháng {{ hoveredPoint.label || hoveredPoint.month }}</span>
      <div class="flex flex-wrap items-center gap-4 font-mono">
        <span v-for="s in activeSeriesMeta" :key="s.key" class="flex items-center gap-1.5">
          <span class="w-2 h-2 rounded-xs" :style="{ backgroundColor: s.color }"></span>
          <span>{{ s.label }}: <strong>{{ hoveredPoint[s.key] ?? 0 }} {{ unit }}</strong></span>
        </span>
      </div>
    </div>
    <div
      v-else
      class="mt-2 px-3 py-2 rounded-lg bg-slate-50 border border-slate-200 text-[11px] text-slate-500 flex items-center justify-between"
    >
      <span>Di chuột lên từng cột tháng để xem chi tiết số lượng ({{ unit }}) — tháng không phát sinh hiển thị giá trị 0.</span>
      <span class="font-mono font-semibold text-slate-700">{{ normalizedSeries.length }} tháng</span>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  series: {
    type: Array,
    default: () => []
  },
  unit: {
    type: String,
    default: 'bình'
  }
})

const mode = ref('FULL') // 'FULL' | 'EMPTY'
const hoveredIndex = ref(null)

const svgWidth = 760
const svgHeight = 250
const padding = { top: 18, right: 16, bottom: 28, left: 44 }
const plotHeight = svgHeight - padding.top - padding.bottom
const baselineY = padding.top + plotHeight

const activeSeriesMeta = computed(() => {
  if (mode.value === 'EMPTY') {
    return [
      { key: 'inboundEmpty', label: 'Thu Vỏ Về Kho', color: '#0ea5e9' },
      { key: 'outboundEmpty', label: 'Trả Vỏ NCC', color: '#f59e0b' }
    ]
  }
  return [
    { key: 'inboundFull', label: 'Nhập Bình Đầy', color: '#10b981' },
    { key: 'outboundFull', label: 'Xuất Giao Khách', color: '#0f172a' }
  ]
})

const normalizedSeries = computed(() => {
  return Array.isArray(props.series) ? props.series : []
})

const maxValue = computed(() => {
  let max = 0
  for (const p of normalizedSeries.value) {
    for (const s of activeSeriesMeta.value) {
      const val = Number(p?.[s.key]) || 0
      if (val > max) max = val
    }
  }
  if (max === 0) return 10
  // Làm tròn mốc trên cho đẹp trục Y
  const magnitude = Math.pow(10, Math.floor(Math.log10(max)))
  const step = magnitude >= 10 ? magnitude / 2 : 2
  return Math.ceil(max / step) * step
})

const yTicks = computed(() => {
  const count = 4
  const ticks = []
  for (let i = 0; i <= count; i++) {
    const val = Math.round((maxValue.value / count) * i)
    const y = baselineY - (val / maxValue.value) * plotHeight
    ticks.push({ value: val, y })
  }
  return ticks
})

const groupWidth = computed(() => {
  const count = Math.max(1, normalizedSeries.value.length)
  return (svgWidth - padding.left - padding.right) / count
})

const barWidth = computed(() => {
  return Math.max(8, Math.min(20, (groupWidth.value - 10) / 2))
})

function groupX(idx) {
  return padding.left + idx * groupWidth.value
}

function barsForPoint(point, idx) {
  const gx = groupX(idx)
  const totalBarsWidth = barWidth.value * 2 + 4
  const startX = gx + (groupWidth.value - totalBarsWidth) / 2

  return activeSeriesMeta.value.map((s, sIdx) => {
    const val = Number(point?.[s.key]) || 0
    const rawH = (val / maxValue.value) * plotHeight
    // Tháng có giá trị 0 vẫn giữ vạch thấp 3px để người dùng thấy rõ cột bằng 0 thay vì mất cột
    const height = val > 0 ? Math.max(4, rawH) : 3
    return {
      key: s.key,
      label: s.label,
      color: s.color,
      value: val,
      x: startX + sIdx * (barWidth.value + 4),
      y: baselineY - height,
      height
    }
  })
}

const hoveredPoint = computed(() => {
  if (hoveredIndex.value === null) return null
  return normalizedSeries.value[hoveredIndex.value] || null
})
</script>
