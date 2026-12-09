/**
 * Directive v-reveal — hiện dần phần tử khi cuộn tới (cổng khách hàng).
 *
 * Cách dùng:
 *   v-reveal                       → trượt lên
 *   v-reveal="140"                 → trượt lên, trễ 140ms
 *   v-reveal="{ variant: 'mask' }" → dùng cho tiêu đề: mở ra như tấm màn
 *   v-reveal="{ variant: 'scale', delay: 120 }"
 *
 * Mọi chuyển động khai báo trong .shop-reveal (frontend/src/assets/main.css);
 * directive chỉ thêm class .is-in đúng một lần cho mỗi phần tử.
 */

const OBSERVER_OPTIONS = { rootMargin: '0px 0px -6% 0px', threshold: 0.12 }

let observer = null

function getObserver() {
  if (observer) return observer
  observer = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (!entry.isIntersecting) return
      entry.target.classList.add('is-in')
      observer.unobserve(entry.target)
    })
  }, OBSERVER_OPTIONS)
  return observer
}

function prefersReducedMotion() {
  return typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

function parseBinding(value) {
  if (typeof value === 'number') return { delay: value, variant: '' }
  if (typeof value === 'string') return { delay: Number(value) || 0, variant: '' }
  if (value && typeof value === 'object') {
    return { delay: Number(value.delay) || 0, variant: value.variant || '' }
  }
  return { delay: 0, variant: '' }
}

export default {
  mounted(el, binding) {
    const { delay, variant } = parseBinding(binding.value)

    el.classList.add('shop-reveal')
    if (variant) el.classList.add(`shop-reveal--${variant}`)
    if (delay) el.style.setProperty('--reveal-delay', `${delay}ms`)

    // Không có IntersectionObserver hoặc người dùng tắt hiệu ứng → hiện ngay
    if (prefersReducedMotion() || typeof IntersectionObserver === 'undefined') {
      el.classList.add('is-in')
      return
    }

    getObserver().observe(el)
  },

  unmounted(el) {
    if (observer) observer.unobserve(el)
  }
}
