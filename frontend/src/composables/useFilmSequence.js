import { onBeforeUnmount, onMounted, ref } from 'vue'

/** Độ trễ quán tính của phim — mẫu dùng 110ms */
const FOLLOW_MS = 110
/** Tốc độ bắt kịp tối thiểu, tính theo khung/giây, để phim không bao giờ "kẹt" */
const MIN_FRAMES_PER_SEC = 7

/**
 * Bộ máy "phim" (film scrubber) giống trang mẫu:
 *  - một dãy ảnh = một dãy khung hình
 *  - cuộn trang chỉ đổi CHỈ SỐ KHUNG, không tween CSS
 *  - chỉ số khung bám theo cuộn có quán tính: gap * (1 - e^(-dt/110))
 *  - luôn vẽ đúng MỘT khung gần nhất vào canvas (không trộn hai khung)
 *  - đứng yên thì phim đứng yên (không tự trôi)
 */
export function useFilmSequence({ canvasRef, actRef, frames, fit = 'cover', zoom, onProgress }) {
  const progress = ref(0)
  const frameIndex = ref(0)

  const images = []
  let ctx = null
  let dpr = 1
  let cssW = 0
  let cssH = 0
  let current = 0
  let painted = -1
  let last = 0
  let raf = 0
  let reduced = false
  const ready = ref(false)
  let singleFrame = false
  // Cấu hình zoom/pan cho act 1 frame: { from: 1.0, to: 1.3, panX: 0, panY: -0.15 }
  const zoomCfg = zoom || { from: 1, to: 1, panX: 0, panY: 0 }

  function resize() {
    const canvas = canvasRef.value
    if (!canvas) return
    const rect = canvas.getBoundingClientRect()
    if (!rect.width || !rect.height) return
    dpr = Math.min(window.devicePixelRatio || 1, 2)
    cssW = rect.width
    cssH = rect.height
    canvas.width = Math.round(cssW * dpr)
    canvas.height = Math.round(cssH * dpr)
    painted = -1
  }

  function draw(image, p) {
    if (!ctx || !image) return
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
    ctx.clearRect(0, 0, cssW, cssH)

    let scale, x, y
    if (singleFrame && zoomCfg.to > zoomCfg.from) {
      // Act 1 frame: zoom/pan theo tiến độ cuộn (giống trang mẫu "camera di chuyển")
      const t = typeof p === 'number' ? p : progress.value
      const s = zoomCfg.from + (zoomCfg.to - zoomCfg.from) * t
      const baseScale = fit === 'bottom'
        ? Math.min(cssH / image.height, (cssW * 0.94) / image.width) * 1.04
        : Math.max(cssW / image.width, cssH / image.height) * 1.02
      scale = baseScale * s
      const w = image.width * scale
      const h = image.height * scale
      // Pan: offset tính theo % kích thước ảnh, nhân với (s-1) để ảnh không bị "trượt" khi chưa zoom
      const panFactor = Math.max(0, s - 1) / Math.max(0.001, zoomCfg.to - zoomCfg.from)
      const maxPanX = (w - cssW) / 2
      const maxPanY = (h - cssH) / 2
      x = (cssW - w) / 2 - (zoomCfg.panX || 0) * maxPanX * panFactor
      y = fit === 'bottom'
        ? cssH - h + Math.min(h * 0.06, 46) - (zoomCfg.panY || 0) * maxPanY * panFactor
        : (cssH - h) / 2 - (zoomCfg.panY || 0) * maxPanY * panFactor
    } else {
      scale =
        fit === 'bottom'
          ? Math.min(cssH / image.height, (cssW * 0.94) / image.width) * 1.04
          : Math.max(cssW / image.width, cssH / image.height) * 1.02
      const w = image.width * scale
      const h = image.height * scale
      x = (cssW - w) / 2
      y = fit === 'bottom' ? cssH - h + Math.min(h * 0.06, 46) : (cssH - h) / 2
    }
    ctx.drawImage(image, x, y, image.width * scale, image.height * scale)
  }

  /**
   * Vẽ ảnh với hiệu ứng "biến đổi" (morph): 2 trạng thái thị giác crossfade theo scroll.
   * State A (progress=0): ấm, hơi mờ, rộng — State B (progress=1): sắc nét, lạnh hơn, phóng to.
   * Giống trang mẫu: ảnh "biến đổi" thành ảnh khác ngay trong khung hình.
   */
  function drawMorph(image, p) {
    if (!ctx || !image) return
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
    ctx.clearRect(0, 0, cssW, cssH)

    const t = typeof p === 'number' ? p : progress.value
    const baseScale = fit === 'bottom'
      ? Math.min(cssH / image.height, (cssW * 0.94) / image.width) * 1.04
      : Math.max(cssW / image.width, cssH / image.height) * 1.02

    // State A: ấm, hơi mờ, rộng hơn
    const scaleA = baseScale * 1.0
    const wA = image.width * scaleA
    const hA = image.height * scaleA
    const xA = (cssW - wA) / 2
    const yA = fit === 'bottom' ? cssH - hA + Math.min(hA * 0.06, 46) : (cssH - hA) / 2

    // State B: sắc nét, phóng to, lệch nhẹ
    const zoomTo = zoomCfg.to || 1.3
    const scaleB = baseScale * zoomTo
    const wB = image.width * scaleB
    const hB = image.height * scaleB
    const panX = zoomCfg.panX || 0
    const panY = zoomCfg.panY || 0
    const maxPanXB = (wB - cssW) / 2
    const maxPanYB = (hB - cssH) / 2
    const xB = (cssW - wB) / 2 - panX * maxPanXB
    const yB = fit === 'bottom'
      ? cssH - hB + Math.min(hB * 0.06, 46) - panY * maxPanYB
      : (cssH - hB) / 2 - panY * maxPanYB

    // Vẽ State A với filter ấm + mờ nhẹ, opacity giảm dần
    const opacityA = 1 - t
    if (opacityA > 0.01) {
      ctx.save()
      ctx.globalAlpha = opacityA
      ctx.filter = `blur(${2 * opacityA}px) sepia(0.25) brightness(1.06) saturate(1.1)`
      ctx.drawImage(image, xA, yA, wA, hA)
      ctx.restore()
    }

    // Vẽ State B với filter sắc nét + lạnh hơn, opacity tăng dần
    const opacityB = t
    if (opacityB > 0.01) {
      ctx.save()
      ctx.globalAlpha = opacityB
      ctx.filter = `blur(0px) sepia(0) brightness(1.0) saturate(1.15) contrast(1.05)`
      ctx.drawImage(image, xB, yB, wB, hB)
      ctx.restore()
    }
  }

  function readProgress() {
    const act = actRef.value
    if (!act) return 0
    const rect = act.getBoundingClientRect()
    const distance = rect.height - window.innerHeight
    if (distance <= 0) return 0
    return Math.min(1, Math.max(0, -rect.top / distance))
  }

  function tick(now) {
    raf = requestAnimationFrame(tick)
    const act = actRef.value
    if (!act || !ready.value) return

    const rect = act.getBoundingClientRect()
    const visible = rect.bottom > -window.innerHeight && rect.top < window.innerHeight * 2
    if (!visible) {
      last = now
      return
    }

    const dtRaw = last ? now - last : 16
    last = now

    const p = readProgress()
    progress.value = p
    if (onProgress) onProgress(p)

    const lastFrame = images.length - 1
    const target = p * lastFrame
    const dt = Math.min(dtRaw, 50)
    const gap = target - current

    if (reduced) {
      current = target
    } else {
      const move = Math.max(
        Math.abs(gap) * (1 - Math.exp(-dt / FOLLOW_MS)),
        (dt / 1000) * MIN_FRAMES_PER_SEC
      )
      current = Math.abs(gap) <= move ? target : current + Math.sign(gap) * move
    }

    const index = Math.min(lastFrame, Math.max(0, Math.round(current)))
    frameIndex.value = index
    if (singleFrame && zoomCfg.to > zoomCfg.from) {
      // Single-frame act: vẽ morph (2 trạng thái crossfade) thay vì chỉ zoom
      drawMorph(images[0], p)
    } else if (index !== painted) {
      painted = index
      draw(images[index])
    }
  }

  function preload() {
    return Promise.all(
      frames.map(
        (src) =>
          new Promise((resolve) => {
            const img = new Image()
            img.decoding = 'async'
            img.onload = () => resolve(img)
            img.onerror = () => resolve(null)
            img.src = src
          })
      )
    )
  }

  onMounted(async () => {
    const canvas = canvasRef.value
    if (!canvas) return
    ctx = canvas.getContext('2d', { alpha: false })
    resize()

    reduced = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
    const loaded = await preload()
    loaded.forEach((img) => {
      if (img) images.push(img)
    })
    ready.value = images.length > 0
    singleFrame = images.length === 1
    if (ready.value) {
      current = 0
      painted = -1
      if (singleFrame && zoomCfg.to > zoomCfg.from) {
        drawMorph(images[0], 0)
      } else {
        draw(images[0], 0)
      }
    }

    window.addEventListener('resize', resize)
    raf = requestAnimationFrame(tick)
  })

  onBeforeUnmount(() => {
    if (raf) cancelAnimationFrame(raf)
    window.removeEventListener('resize', resize)
  })

  return { progress, frameIndex, ready }
}
