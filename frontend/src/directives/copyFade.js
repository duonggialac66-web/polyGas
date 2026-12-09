/**
 * Directive v-copy-fade: làm mờ khối chữ khi nó ở gần mép trên/dưới viewport,
 * nét khi ở vùng giữa. Dùng cho các khối "copy" trượt qua khung phim ghim dính.
 *
 * Kèm theo dịch chuyển dọc nhẹ (±22px) để khối chữ như "trôi" vào khung.
 */
const FADE = 0.28 // 28% mỗi đầu viewport là vùng mờ

function update(el) {
  const rect = el.getBoundingClientRect()
  const vh = window.innerHeight
  if (vh <= 0) return

  const top = rect.top / vh
  const bottom = rect.bottom / vh

  // Phần tử nằm ngoài viewport → ẩn hẳn
  if (bottom <= 0 || top >= 1) {
    el.style.opacity = '0'
    el.style.translate = `0 ${top >= 1 ? '22px' : '-22px'}`
    return
  }

  // Mờ đầu (vào từ đáy): top 1→(1-FADE) thì opacity 0→1
  let opacity = 1
  if (top > 1 - FADE) {
    opacity = Math.max(0, (1 - top) / FADE)
  }
  // Mờ cuối (ra khỏi đỉnh): top 0→FADE thì opacity 0→1
  if (top < FADE) {
    opacity = Math.min(opacity, Math.max(0, top / FADE))
  }
  // Cũng xét đáy: nếu đáy chưa vào hết vùng mờ
  if (bottom < FADE) {
    opacity = Math.min(opacity, Math.max(0, bottom / FADE))
  }

  el.style.opacity = String(opacity)
  // Dịch chuyển nhẹ: ở giữa = 0, ở đáy = +22px, ở đỉnh = −22px
  const center = (top + bottom) / 2
  const shift = Math.max(-22, Math.min(22, (center - 0.5) * 44))
  el.style.translate = `0 ${shift}px`
}

function schedule(el) {
  if (el.__copyFadeRaf) return
  el.__copyFadeRaf = requestAnimationFrame(() => {
    el.__copyFadeRaf = 0
    update(el)
  })
}

export const vCopyFade = {
  beforeMount(el) {
    el.style.willChange = 'opacity, translate'
    el.style.transition = 'opacity 80ms linear'
  },
  mounted(el) {
    const handler = () => schedule(el)
    window.addEventListener('scroll', handler, { passive: true })
    window.addEventListener('resize', handler)
    el.__copyFadeCleanup = () => {
      if (el.__copyFadeRaf) cancelAnimationFrame(el.__copyFadeRaf)
      window.removeEventListener('scroll', handler)
      window.removeEventListener('resize', handler)
    }
    update(el)
  },
  unmounted(el) {
    if (typeof el.__copyFadeCleanup === 'function') {
      el.__copyFadeCleanup()
    }
  }
}
