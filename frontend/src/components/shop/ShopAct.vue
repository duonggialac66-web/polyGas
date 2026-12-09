<template>
  <section ref="actEl" class="shop-act" :style="{ '--act-span': span }">
    <div class="shop-act-stage" :style="{ backgroundColor: bg }">
      <div class="shop-act-frame" :style="{ clipPath: clipStyle }">
        <canvas ref="canvasEl" class="shop-act-canvas"></canvas>
      </div>
      <div v-if="!canvasReady" class="shop-act-frame shop-act-fallback" :style="{ clipPath: clipStyle }">
        <img
          v-for="(src, index) in frames"
          :key="index"
          :src="src"
          class="shop-act-fallback-img"
          :style="fallbackImgStyle(index)"
          :alt="''"
        />
      </div>
      <slot name="stage" :progress="progress" :frame="frameIndex" />
    </div>

    <div class="shop-act-copy">
      <slot name="copy" :progress="progress" :frame="frameIndex" />
    </div>
  </section>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useFilmSequence } from '../../composables/useFilmSequence.js'

const props = defineProps({
  frames: { type: Array, required: true },
  span: { type: Number, default: 3.4 },
  fit: { type: String, default: 'cover' },
  window: {
    type: Object,
    default: () => ({ top: 0, right: 0, bottom: 0, left: 0, radius: 0, from: 0, to: 0.3 })
  },
  bg: { type: String, default: '#0b0f17' },
  zoom: {
    type: Object,
    default: () => ({ from: 1, to: 1, panX: 0, panY: 0 })
  }
})

const actEl = ref(null)
const canvasEl = ref(null)
const canvasReady = ref(false)

const { progress, frameIndex, ready } = useFilmSequence({
  canvasRef: canvasEl,
  actRef: actEl,
  frames: props.frames,
  fit: props.fit,
  zoom: props.zoom
})

watch(ready, (val) => {
  if (val) canvasReady.value = true
}, { immediate: true })

onMounted(() => {
  setTimeout(() => {
    if (!ready.value) canvasReady.value = false
  }, 1500)
})

const clipStyle = computed(() => {
  const cfg = props.window
  if (!cfg || (!cfg.top && !cfg.right && !cfg.bottom && !cfg.left)) return 'none'
  const span = Math.max(cfg.to - cfg.from, 0.001)
  const open = Math.min(1, Math.max(0, (progress.value - cfg.from) / span))
  const shut = 1 - open
  if (shut <= 0.001) return 'none'
  const radius = Math.min(10, (cfg.radius || 6) * shut)
  return `inset(${(cfg.top || 0) * shut}% ${(cfg.right || 0) * shut}% ${(cfg.bottom || 0) * shut}% ${(cfg.left || 0) * shut}% round ${radius}px)`
})

function fallbackImgStyle(index) {
  const t = progress.value
  const isSingle = props.frames.length === 1
  if (!isSingle) {
    return {
      opacity: index === frameIndex.value ? 1 : 0,
      transform: 'scale(1)',
      transition: 'opacity 300ms ease'
    }
  }
  const zoomTo = props.zoom?.to || 1.3
  const scale = 1 + (zoomTo - 1) * t
  const panX = (props.zoom?.panX || 0) * t * 5
  const panY = (props.zoom?.panY || 0) * t * 5
  const blur = 1.5 * (1 - t)
  return {
    transform: `scale(${scale}) translate(${panX}%, ${panY}%)`,
    filter: `blur(${blur}px) contrast(1.06)`,
    opacity: 1,
    transition: 'none'
  }
}
</script>

<style scoped>
.shop-act-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
}
.shop-act-fallback-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  will-change: transform, filter;
}
</style>
