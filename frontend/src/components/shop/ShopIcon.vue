<template>
  <svg
    xmlns="http://www.w3.org/2000/svg"
    viewBox="0 0 24 24"
    fill="none"
    :stroke="color"
    :stroke-width="strokeWidth"
    stroke-linecap="round"
    stroke-linejoin="round"
    :class="sizeClass"
    aria-hidden="true"
    focusable="false"
  >
    <path v-for="(d, index) in paths" :key="index" :d="d" />
    <circle
      v-for="(c, index) in circles"
      :key="'c' + index"
      :cx="c.cx"
      :cy="c.cy"
      :r="c.r"
    />
  </svg>
</template>

<script setup>
import { computed } from 'vue'

/**
 * Bộ icon vector dùng chung (không dùng emoji làm icon cấu trúc).
 * Nét vẽ đồng nhất 1.75px theo quy chuẩn icon của design system PolyGas.
 */
const props = defineProps({
  name: { type: String, required: true },
  size: { type: String, default: 'md' }, // sm | md | lg
  color: { type: String, default: 'currentColor' },
  strokeWidth: { type: [Number, String], default: 1.75 }
})

const ICONS = {
  flame: ['M12 3c2.5 3 5 5.2 5 9a5 5 0 0 1-10 0c0-2.2 1-3.6 2-5'],
  home: ['M4 10.5 12 4l8 6.5V20a1 1 0 0 1-1 1h-4v-6H9v6H5a1 1 0 0 1-1-1z'],
  grid: ['M4 4h6v6H4z', 'M14 4h6v6h-6z', 'M4 14h6v6H4z', 'M14 14h6v6h-6z'],
  receipt: ['M6 3h12v18l-3-2-3 2-3-2-3 2z', 'M9 8h6', 'M9 12h6'],
  user: ['M4 21v-1a6 6 0 0 1 6-6h4a6 6 0 0 1 6 6v1', 'M12 3a4 4 0 1 1 0 8 4 4 0 0 1 0-8'],
  cart: ['M3 4h2l2.4 10.5a2 2 0 0 0 2 1.5h7.2a2 2 0 0 0 2-1.6L20 8H6'],
  search: ['M11 4a7 7 0 1 1 0 14 7 7 0 0 1 0-14', 'M20 20l-4-4'],
  plus: ['M12 5v14', 'M5 12h14'],
  minus: ['M5 12h14'],
  trash: ['M4 7h16', 'M9 7V5h6v2', 'M6 7l1 13h10l1-13'],
  arrowRight: ['M5 12h14', 'M13 6l6 6-6 6'],
  check: ['M4 12.5 9 17.5 20 6.5'],
  truck: ['M3 6h11v10H3z', 'M14 10h4l3 3v3h-7', 'M7 19a1.6 1.6 0 1 0 0-3.2 1.6 1.6 0 0 0 0 3.2', 'M17 19a1.6 1.6 0 1 0 0-3.2 1.6 1.6 0 0 0 0 3.2'],
  shield: ['M12 3l7 3v6c0 4.2-3 7.7-7 9-4-1.3-7-4.8-7-9V6z', 'M9 12l2 2 4-4'],
  clock: ['M12 4a8 8 0 1 1 0 16 8 8 0 0 1 0-16', 'M12 8v4.5l3 2'],
  phone: ['M6 3h3l1.5 4-2 1.5a11 11 0 0 0 5 5L20 11l1 4v3a2 2 0 0 1-2 2C10.5 20 4 13.5 4 5a2 2 0 0 1 2-2'],
  mapPin: ['M12 21s7-5.3 7-11a7 7 0 1 0-14 0c0 5.7 7 11 7 11', 'M12 7.5a2.5 2.5 0 1 1 0 5 2.5 2.5 0 0 1 0-5'],
  logout: ['M15 4h3a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1h-3', 'M10 8l-4 4 4 4', 'M6 12h9'],
  close: ['M6 6l12 12', 'M18 6 6 18'],
  package: ['M12 3 4 7v10l8 4 8-4V7z', 'M4 7l8 4 8-4', 'M12 11v10'],
  spark: ['M12 3v4', 'M12 17v4', 'M3 12h4', 'M17 12h4'],
  road: ['M6 21 9 3', 'M18 21 15 3', 'M12 6v3', 'M12 12v3', 'M12 18v3']
}

const paths = computed(() => ICONS[props.name] || ICONS.grid)
const circles = computed(() => (props.name === 'cart' ? [{ cx: 9, cy: 19, r: 1.4 }, { cx: 17, cy: 19, r: 1.4 }] : []))

const sizeClass = computed(() => {
  if (props.size === 'sm') return 'h-4 w-4'
  if (props.size === 'lg') return 'h-6 w-6'
  return 'h-5 w-5'
})
</script>
