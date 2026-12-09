import { onBeforeUnmount, onMounted, ref } from 'vue'

/**
 * Tiến độ cuộn của một "khung ghim" (pinned scene).
 *   0 = khung vừa chạm đỉnh viewport
 *   1 = đã cuộn hết chiều cao khung (height - viewport)
 *
 * Dùng để biến đổi ảnh / khối màu / chữ NGAY TRONG một khung hình khi lướt chuột,
 * thay vì chỉ hiện dần khi phần tử lọt vào tầm nhìn.
 */
export function usePinProgress(elRef, { fallback = 0 } = {}) {
  const progress = ref(fallback)
  let frame = 0

  function measure() {
    const el = elRef.value
    if (!el) return
    const rect = el.getBoundingClientRect()
    const distance = rect.height - window.innerHeight
    const raw = distance > 0 ? -rect.top / distance : rect.top <= 0 ? 1 : 0
    progress.value = Math.min(1, Math.max(0, raw))
  }

  function schedule() {
    if (frame) return
    frame = requestAnimationFrame(() => {
      frame = 0
      measure()
    })
  }

  onMounted(() => {
    // Người dùng tắt chuyển động: hiển thị luôn trạng thái cuối, không bám theo cuộn
    const reduced = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
    if (reduced) {
      progress.value = fallback || 1
      return
    }
    measure()
    window.addEventListener('scroll', schedule, { passive: true })
    window.addEventListener('resize', schedule)
  })

  onBeforeUnmount(() => {
    if (frame) cancelAnimationFrame(frame)
    window.removeEventListener('scroll', schedule)
    window.removeEventListener('resize', schedule)
  })

  return progress
}

export function clamp01(value) {
  return Math.min(1, Math.max(0, value))
}
