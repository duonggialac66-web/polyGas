import * as THREE from 'three'

export function detectCylinderArchetype(containerType = '') {
  const lower = String(containerType).toLowerCase()
  if (lower.includes('45')) return '45kg'
  if (lower.includes('mini') || lower.includes('lon')) return 'mini'
  if (lower.includes('đỏ') || lower.includes('do')) return '12kg-do'
  return '12kg-xam'
}

function getArchetypePalette(archetype, index = 0) {
  switch (archetype) {
    case '45kg':
      return {
        body: '#0056a8',
        collar: '#111827',
        stripe: '#f37021',
        stencil: '45 KG',
        subtext: 'CÔNG NGHIỆP • ÁP SUẤT CAO',
        badge: 'NHÓM SỈ / NHÀ HÀNG',
        roughness: 0.34,
        metalness: 0.55
      }
    case 'mini':
      return {
        body: '#f37021',
        collar: '#0b0f17',
        stripe: '#ffffff',
        stencil: '250 G',
        subtext: 'GAS LON MINI RVR',
        badge: 'VAN CHỐNG NỔ',
        roughness: 0.28,
        metalness: 0.5
      }
    case '12kg-do':
      return {
        body: '#b91c1c',
        collar: '#334155',
        stripe: '#f37021',
        stencil: '12 KG',
        subtext: 'DÂN DỤNG CAO CẤP',
        badge: 'VAN NGANG • KIỂM ĐỊNH',
        roughness: 0.28,
        metalness: 0.46
      }
    default: {
      const altTint = index % 2 === 1 ? '#475569' : '#64748b'
      return {
        body: altTint,
        collar: '#f37021',
        stripe: '#f37021',
        stencil: '12 KG',
        subtext: 'DÂN DỤNG TIÊU CHUẨN',
        badge: 'TEM NIÊM PHONG QR',
        roughness: 0.34,
        metalness: 0.65
      }
    }
  }
}

function createLabelTexture(product, palette) {
  const canvas = document.createElement('canvas')
  canvas.width = 1024
  canvas.height = 512
  const ctx = canvas.getContext('2d')
  if (!ctx) return null

  ctx.fillStyle = palette.body
  ctx.fillRect(0, 0, canvas.width, canvas.height)

  // Dải sọc kỹ thuật Cam FPT quanh thân bình
  ctx.fillStyle = '#0b0f17'
  ctx.fillRect(0, 148, canvas.width, 212)

  ctx.fillStyle = palette.stripe
  ctx.fillRect(0, 140, canvas.width, 14)
  ctx.fillRect(0, 354, canvas.width, 14)

  // Mặt trước & mặt sau tem in lặp lại 2 bên chu vi
  for (const cx of [256, 768]) {
    ctx.textAlign = 'center'

    ctx.fillStyle = '#f37021'
    ctx.font = '700 26px "Chakra Petch", sans-serif'
    ctx.fillText('POLYGAS • CHÍNH HÃNG', cx, 198)

    ctx.fillStyle = '#ffffff'
    ctx.font = '800 84px "Chakra Petch", sans-serif'
    ctx.fillText(palette.stencil, cx, 286)

    ctx.fillStyle = '#e2e8f0'
    ctx.font = '700 22px "JetBrains Mono", monospace'
    ctx.fillText(palette.subtext, cx, 326)
  }

  const texture = new THREE.CanvasTexture(canvas)
  texture.colorSpace = THREE.SRGBColorSpace
  texture.anisotropy = 4
  texture.needsUpdate = true
  return texture
}

/**
 * Dựng mô hình 3D PBR bình gas chân thực theo đúng loại bình trong kho.
 * Sử dụng LatheGeometry + vòng bảo vệ van + van đồng nguyên khối.
 */
export function buildGasCylinderModel(product, index = 0) {
  const archetype = detectCylinderArchetype(product?.containerType)
  const palette = getArchetypePalette(archetype, index)
  const group = new THREE.Group()

  const metalBrassMat = new THREE.MeshStandardMaterial({
    color: 0xeab308,
    metalness: 0.88,
    roughness: 0.22
  })
  const darkSteelMat = new THREE.MeshStandardMaterial({
    color: 0x0b0f17,
    metalness: 0.65,
    roughness: 0.4
  })
  const collarMat = new THREE.MeshStandardMaterial({
    color: new THREE.Color(palette.collar),
    metalness: 0.5,
    roughness: 0.35
  })

  if (archetype === 'mini') {
    const labelTex = createLabelTexture(product, palette)
    const bodyMat = new THREE.MeshStandardMaterial({
      map: labelTex,
      metalness: palette.metalness,
      roughness: palette.roughness
    })
    const shell = new THREE.Mesh(
      new THREE.CylinderGeometry(0.28, 0.28, 0.96, 36, 1),
      bodyMat
    )
    shell.position.y = 0.52
    shell.castShadow = true
    shell.receiveShadow = true
    group.add(shell)

    // Vai bình vát chóp
    const shoulder = new THREE.Mesh(
      new THREE.CylinderGeometry(0.2, 0.28, 0.14, 36),
      collarMat
    )
    shoulder.position.y = 1.07
    shoulder.castShadow = true
    group.add(shoulder)

    // Đai RVR khía chống nổ
    const rim = new THREE.Mesh(new THREE.TorusGeometry(0.21, 0.028, 12, 36), collarMat)
    rim.rotation.x = Math.PI / 2
    rim.position.y = 1.13
    group.add(rim)

    // Vòi xịt nhôm + nắp cam
    const nozzle = new THREE.Mesh(
      new THREE.CylinderGeometry(0.036, 0.045, 0.14, 20),
      metalBrassMat
    )
    nozzle.position.y = 1.2
    group.add(nozzle)

    // Đế viền dưới
    const foot = new THREE.Mesh(new THREE.TorusGeometry(0.27, 0.025, 12, 36), darkSteelMat)
    foot.rotation.x = Math.PI / 2
    foot.position.y = 0.04
    group.add(foot)

    group.scale.setScalar(1.18)
  } else {
    const isLarge = archetype === '45kg'
    const radius = isLarge ? 0.5 : 0.48
    const straightH = isLarge ? 1.56 : 0.92
    const domeH = isLarge ? 0.28 : 0.25

    // Profile LatheGeometry cho vỏ bình thép bo vai công nghiệp
    const points = [
      new THREE.Vector2(0.0, 0.08),
      new THREE.Vector2(radius * 0.82, 0.08),
      new THREE.Vector2(radius, 0.2),
      new THREE.Vector2(radius, 0.2 + straightH),
      new THREE.Vector2(radius * 0.92, 0.2 + straightH + domeH * 0.45),
      new THREE.Vector2(radius * 0.56, 0.2 + straightH + domeH * 0.85),
      new THREE.Vector2(radius * 0.22, 0.2 + straightH + domeH),
      new THREE.Vector2(0.0, 0.2 + straightH + domeH)
    ]

    const labelTex = createLabelTexture(product, palette)
    const bodyMat = new THREE.MeshStandardMaterial({
      map: labelTex,
      metalness: palette.metalness,
      roughness: palette.roughness
    })

    const shellGeo = new THREE.LatheGeometry(points, 40)
    const shellMesh = new THREE.Mesh(shellGeo, bodyMat)
    shellMesh.castShadow = true
    shellMesh.receiveShadow = true
    group.add(shellMesh)

    // Đai chân đế chịu lực dưới đáy bình
    const footRing = new THREE.Mesh(
      new THREE.CylinderGeometry(radius * 0.78, radius * 0.82, 0.14, 36, 1, true),
      new THREE.MeshStandardMaterial({
        color: darkSteelMat.color,
        metalness: 0.65,
        roughness: 0.45,
        side: THREE.DoubleSide
      })
    )
    footRing.position.y = 0.07
    footRing.castShadow = true
    group.add(footRing)

    const topShoulderY = 0.2 + straightH + domeH

    // Quai bảo vệ van thép dập 2 thanh trụ đứng + vòng bảo vệ
    const shroudHeight = isLarge ? 0.26 : 0.22
    const shroudRadius = isLarge ? 0.24 : 0.22
    const shroudRing = new THREE.Mesh(
      new THREE.TorusGeometry(shroudRadius, 0.028, 12, 32),
      collarMat
    )
    shroudRing.rotation.x = Math.PI / 2
    shroudRing.position.y = topShoulderY + shroudHeight
    shroudRing.castShadow = true
    group.add(shroudRing)

    const postGeo = new THREE.CylinderGeometry(0.025, 0.03, shroudHeight, 12)
    for (const angle of [0, Math.PI]) {
      const post = new THREE.Mesh(postGeo, collarMat)
      post.position.set(
        Math.cos(angle) * shroudRadius,
        topShoulderY + shroudHeight / 2 - 0.02,
        Math.sin(angle) * shroudRadius
      )
      post.castShadow = true
      group.add(post)
    }

    // Cụm van đồng chính giữa + tay vặn
    const valveBody = new THREE.Mesh(
      new THREE.CylinderGeometry(0.055, 0.065, 0.14, 20),
      metalBrassMat
    )
    valveBody.position.y = topShoulderY + 0.06
    group.add(valveBody)

    const valveSpout = new THREE.Mesh(
      new THREE.CylinderGeometry(0.032, 0.032, 0.1, 16),
      metalBrassMat
    )
    valveSpout.rotation.z = Math.PI / 2
    valveSpout.position.set(0.07, topShoulderY + 0.08, 0)
    group.add(valveSpout)

    const handWheel = new THREE.Mesh(
      new THREE.CylinderGeometry(0.085, 0.085, 0.026, 20),
      darkSteelMat
    )
    handWheel.position.y = topShoulderY + 0.145
    group.add(handWheel)

    // Bình 45kg bổ sung đồng hồ đo áp lực
    if (isLarge) {
      const gaugeCase = new THREE.Mesh(
        new THREE.CylinderGeometry(0.065, 0.065, 0.035, 20),
        darkSteelMat
      )
      gaugeCase.rotation.x = Math.PI / 2
      gaugeCase.position.set(-0.09, topShoulderY + 0.1, 0.06)
      group.add(gaugeCase)

      const gaugeFace = new THREE.Mesh(
        new THREE.CircleGeometry(0.05, 20),
        new THREE.MeshBasicMaterial({ color: 0xf8fafc })
      )
      gaugeFace.position.set(-0.09, topShoulderY + 0.1, 0.08)
      group.add(gaugeFace)
    }
  }

  group.userData = {
    inventoryId: product?.inventoryId,
    containerType: product?.containerType || 'Bình gas',
    archetype,
    index
  }

  return group
}

/** Giải phóng toàn bộ geometry, material và texture để tránh rò rỉ VRAM */
export function disposeObject3D(root) {
  if (!root) return
  root.traverse((child) => {
    if (child.geometry) {
      child.geometry.dispose()
    }
    if (child.material) {
      const materials = Array.isArray(child.material) ? child.material : [child.material]
      for (const mat of materials) {
        if (mat.map) mat.map.dispose()
        if (mat.normalMap) mat.normalMap.dispose()
        if (mat.roughnessMap) mat.roughnessMap.dispose()
        mat.dispose()
      }
    }
  })
}
