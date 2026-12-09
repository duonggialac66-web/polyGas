<template>
  <ShopShell>
    <!-- Thanh điều hướng tiến độ nổi kiểu Frostwhistle (phiên bản Cam FPT cứng cáp) -->
    <ShopStationBar :stations="stations" />

    <!-- ============================================================
         ACT 1 · CỬA HÀNG & MỞ CỔNG KIỂM ĐỊNH (Scroll Portal + GSAP)
         ============================================================ -->
    <ShopAct
      id="cua-hang"
      :frames="heroFrames"
      :span="1.45"
      fit="cover"
      bg="#0b0f17"
      :zoom="{ from: 1, to: 1.48, panX: 0, panY: -0.06 }"
      :window="{ top: 16, right: 14, bottom: 16, left: 14, radius: 6, from: 0, to: 0.42 }"
    >
      <template #stage="{ progress }">
        <!-- Lớp phủ tối đảm bảo tương phản >= 4.5:1 trên ảnh nền -->
        <div
          aria-hidden="true"
          class="pointer-events-none absolute inset-0 z-[1] bg-gradient-to-t from-[#0b0f17]/95 via-[#0b0f17]/55 to-[#0b0f17]/40"
        ></div>

        <!-- Hint cuộn góc dưới phải (mờ đi khi bắt đầu cuộn) -->
        <div
          class="pointer-events-none absolute inset-x-0 bottom-0 z-10 flex items-end justify-between px-5 pb-6 sm:px-9"
          :style="{ opacity: Math.max(0, 1 - progress * 6) }"
        >
          <span class="font-studio text-[11px] font-bold uppercase tracking-[0.18em] text-slate-300">
            {{ text('contact.hours') }}
          </span>
          <span class="flex items-center gap-2 rounded-[3px] border border-[#f37021] bg-[#0b0f17]/90 px-3 py-1.5 font-studio text-[11px] font-bold uppercase tracking-[0.16em] text-[#f37021]">
            Cuộn khám phá
            <ShopIcon name="arrowRight" size="sm" class="rotate-90" />
          </span>
        </div>

        <!-- Tem định danh thương hiệu trên góc trái -->
        <span
          class="absolute left-5 top-[5rem] z-10 inline-flex items-center gap-2.5 rounded-[3px] border-2 border-[#0b0f17] bg-white px-3.5 py-1.5 font-studio text-[11px] font-bold uppercase tracking-wider text-[#0b0f17] shadow-[4px_4px_0_#f37021] transition-opacity duration-200 sm:left-9 sm:top-[6rem]"
        >
          <span class="h-2 w-2 bg-[#f37021]"></span>
          {{ text('brand.name') }} · {{ text('brand.tagline') }}
        </span>

        <!-- Khối tiêu đề chính cứng cáp với staggered chunk motion -->
        <div
          ref="heroHeadlineRef"
          class="absolute inset-x-0 bottom-[26vh] z-10 px-5 sm:px-9"
        >
          <div class="mx-auto max-w-[1400px]">
            <p class="shop-eyebrow text-[#ff8a3d]">{{ text('hero.eyebrow') }}</p>
            <h1 class="shop-mega mt-4 flex flex-col items-start gap-2">
              <span class="hero-chunk-1 shop-chunk shop-chunk--pink inline-block -rotate-[1.2deg] px-[0.26em] py-[0.06em]">
                {{ text('hero.titleTop') }}
              </span>
              <span class="hero-chunk-2 shop-chunk shop-chunk--sky ml-4 inline-block rotate-[0.8deg] px-[0.26em] py-[0.06em] sm:ml-10">
                {{ text('hero.titleBottom') }}
              </span>
            </h1>
          </div>
        </div>

        <!-- Thẻ hành động chuyển đổi nhanh -->
        <div class="absolute inset-x-0 bottom-[6vh] z-10 px-5 sm:px-9">
          <div class="mx-auto max-w-[1400px]">
            <div class="max-w-xl rounded-[4px] border-2 border-[#f37021] bg-[#0b0f17]/95 p-5 shadow-[6px_6px_0_#f37021] backdrop-blur-md">
              <p class="font-studio text-[11px] font-bold uppercase tracking-[0.16em] text-[#f37021]">
                TIÊU CHUẨN AN TOÀN • GIAO TẬN BẾP
              </p>
              <p class="mt-2 text-sm leading-relaxed text-slate-200">
                {{ text('hero.note') }} Cân đối chứng đủ ký tại cửa — 0đ thanh toán trước.
              </p>
              <div class="mt-4 flex flex-wrap items-center gap-3">
                <a href="#mat-hang" class="shop-pill shop-pill--orange text-xs">
                  <span>Xem Model 3D Xoay Vòng</span>
                  <span class="shop-pill-chip"><ShopIcon name="arrowRight" size="sm" /></span>
                </a>
                <a
                  :href="hotlineHref"
                  class="inline-flex min-h-[3rem] items-center gap-2 rounded-[4px] border-2 border-white/30 bg-white/10 px-4 font-studio text-xs font-bold uppercase tracking-wider text-white transition hover:border-[#f37021] hover:text-[#f37021]"
                >
                  <ShopIcon name="phone" size="sm" />
                  {{ text('contact.hotline') }}
                </a>
              </div>
            </div>
          </div>
        </div>
      </template>

      <template #copy>
        <div class="h-[45svh]"></div>
      </template>
    </ShopAct>

    <!-- ============================================================
         BLOCK 1 · KINETIC PHRASE CHỒNG MÉP (Kiểu Frostwhistle block-phrase)
         ============================================================ -->
    <section
      ref="phraseBlockRef"
      aria-label="Khu vực trưng bày 3D"
      class="relative z-10 -mt-[14svh] overflow-hidden bg-gradient-to-b from-transparent via-[#0b0f17] via-25% to-[#0b0f17] pb-20 pt-[18svh] text-white"
    >
      <div class="mx-auto max-w-[1400px] px-5 text-center sm:px-9">
        <p class="shop-eyebrow text-[#f37021]">KHO HÀNG TRỰC QUAN 360°</p>
        <div class="mt-5 space-y-2 overflow-hidden">
          <p class="phrase-line-1 shop-display text-[clamp(2.2rem,7.2vw,6.4rem)] leading-none text-white">
            TRƯNG BÀY BÌNH GAS 3D
          </p>
          <p class="phrase-line-2 shop-display text-[clamp(2.2rem,7.2vw,6.4rem)] leading-none text-[#f37021]">
            CHUẨN KHO POLYGAS
          </p>
        </div>
      </div>
    </section>

    <!-- ============================================================
         ACT 2 · TRƯNG BÀY MODEL 3D XOAY VÒNG CÁC SẢN PHẨM
         ============================================================ -->
    <section id="mat-hang" ref="carouselSectionRef" class="scroll-mt-20 relative border-t-2 border-[#0b0f17] bg-[#f3f5f8] px-4 py-16 sm:px-8 sm:py-24">
      <div class="mx-auto max-w-[1400px]">
        <div class="mb-10 flex flex-wrap items-end justify-between gap-6">
          <div class="max-w-2xl">
            <p class="shop-eyebrow text-[#c2410c]">{{ text('products.eyebrow') }} • 3D SHOWROOM</p>
            <h2 class="shop-mega mt-3 text-[#0b0f17]">{{ text('products.title') }}</h2>
            <p class="mt-3 text-sm leading-relaxed text-slate-700 sm:text-base">
              {{ text('products.note') }} Quan sát trực quan từng loại vỏ bình thép, cụm van đồng và bảng giá trực tiếp từ hệ thống kho PolyGas.
            </p>
          </div>
          <div class="flex flex-wrap items-center gap-3">
            <a href="#danh-muc" class="shop-pill text-xs">
              <span>Bảng giá tất cả ({{ filteredProducts.length }})</span>
              <span class="shop-pill-chip"><ShopIcon name="arrowRight" size="sm" /></span>
            </a>
          </div>
        </div>

        <!-- Sân khấu 3D Carousel xoay vòng đúng các sản phẩm Admin chọn -->
        <ProductCarousel3D
          :products="showcaseProducts"
          :loading="loading"
          :scroll-progress="carouselScrollProgress"
          @add="handleAdd"
        />
      </div>
    </section>

    <!-- ============================================================
         BLOCK 3 · RIBBON THÔNG SỐ TRƯỢT NGANG THEO CUỘN (Frostwhistle .ribbon)
         ============================================================ -->
    <section
      ref="ribbonSectionRef"
      aria-label="Dải thông số sản phẩm"
      class="overflow-hidden border-y-2 border-[#0b0f17] bg-[#0b0f17] py-7"
    >
      <div ref="ribbonTrackRef" class="flex w-max items-center gap-4 px-6 will-change-transform">
        <div
          v-for="(item, idx) in ribbonBadges"
          :key="idx"
          class="flex shrink-0 items-center gap-3 rounded-[4px] border-2 px-5 py-3 font-display text-lg font-bold uppercase tracking-wide sm:text-2xl"
          :class="idx % 2 === 0
            ? 'border-[#f37021] bg-[#f37021] text-[#0b0f17]'
            : 'border-white/25 bg-[#111827] text-white'"
        >
          <span class="h-2.5 w-2.5" :class="idx % 2 === 0 ? 'bg-[#0b0f17]' : 'bg-[#f37021]'"></span>
          <span>{{ item }}</span>
        </div>
      </div>
    </section>

    <!-- ============================================================
         ACT 3 · QUY TRÌNH AN TOÀN (Radial Flood Wipes + SVG Elbow Leaders)
         ============================================================ -->
    <ShopAct
      id="an-toan"
      :frames="safetyFrames"
      :span="2.2"
      fit="cover"
      bg="#0b0f17"
      :zoom="{ from: 1, to: 1.2, panX: 0.12, panY: -0.06 }"
      :window="{ top: 8, right: 6, bottom: 8, left: 6, radius: 6, from: 0.02, to: 0.36 }"
    >
      <template #stage="{ progress }">
        <!-- Tấm phủ nền theo nấc tiến độ -->
        <div
          aria-hidden="true"
          class="pointer-events-none absolute inset-0 z-[1] bg-[#0b0f17]/75"
        ></div>

        <!-- Two-tone Radial Flood Wipes mở rộng từ điểm kiểm định (copy Frostwhistle flood) -->
        <div
          aria-hidden="true"
          class="pointer-events-none absolute inset-0 z-[2] transition-[clip-path,opacity] duration-700 ease-out"
          :style="radialFloodStyle(progress)"
        ></div>

        <!-- SVG Elbow Leader Line kết nối từ thẻ hướng dẫn sang tâm kiểm chứng -->
        <svg
          aria-hidden="true"
          viewBox="0 0 1000 600"
          preserveAspectRatio="none"
          class="pointer-events-none absolute inset-0 z-[6] hidden h-full w-full lg:block"
        >
          <path
            :d="activeLeader(progress).path"
            fill="none"
            stroke="rgba(11,15,23,0.75)"
            stroke-width="6"
          />
          <path
            :d="activeLeader(progress).path"
            fill="none"
            stroke="#f37021"
            stroke-width="2.5"
            pathLength="1"
            class="transition-all duration-500"
            :style="{ strokeDasharray: 1, strokeDashoffset: progress > 0.06 ? 0 : 1 }"
          />
          <circle
            :cx="activeLeader(progress).dotX"
            :cy="activeLeader(progress).dotY"
            r="14"
            fill="none"
            stroke="#f37021"
            stroke-width="2"
            opacity="0.7"
          />
          <circle
            :cx="activeLeader(progress).dotX"
            :cy="activeLeader(progress).dotY"
            r="6"
            fill="#f37021"
            stroke="#ffffff"
            stroke-width="2"
          />
        </svg>

        <!-- Số bước công nghiệp khổ lớn -->
        <span class="pointer-events-none absolute bottom-[7vh] left-6 z-10 font-display text-[clamp(4.5rem,15vh,8.5rem)] font-bold leading-none text-white/90 sm:left-10">
          {{ pad(displayedSafetyStep(progress) + 1) }}
        </span>

        <span class="absolute right-5 top-[5.5rem] z-10 rounded-[3px] border-2 border-[#f37021] bg-[#0b0f17] px-3.5 py-1.5 font-studio text-[11px] font-bold uppercase tracking-[0.16em] text-[#f37021] shadow-[4px_4px_0_#f37021] sm:right-9">
          TCVN • KIỂM ĐỊNH 100%
        </span>
      </template>

      <template #copy="{ progress }">
        <div v-copy-fade class="flex h-[100svh] items-end px-5 pb-[16vh] sm:px-9">
          <div class="mx-auto w-full max-w-[1400px]">
            <p class="shop-eyebrow text-[#ff8a3d]">{{ text('safety.eyebrow') }}</p>
            <h2 class="shop-mega mt-4 max-w-4xl text-white">{{ text('safety.title') }}</h2>
          </div>
        </div>

        <div v-copy-fade class="flex h-[100svh] items-center px-5 sm:px-9">
          <div class="mx-auto w-full max-w-[1400px]">
            <ol class="w-full max-w-xl space-y-3">
              <li
                v-for="(step, index) in safetySteps"
                :key="index"
                class="cursor-pointer rounded-[4px] border-2 p-4 transition-all duration-300"
                :class="index === displayedSafetyStep(progress)
                  ? 'border-[#f37021] bg-[#0b0f17] text-white shadow-[5px_5px_0_#f37021]'
                  : 'border-white/20 bg-[#111827]/85 text-slate-300 hover:border-white/50'"
                @click="manualSafetyStep = index"
              >
                <div class="flex items-center justify-between gap-3">
                  <div class="flex items-center gap-3">
                    <span
                      class="grid h-8 w-8 shrink-0 place-items-center rounded-[2px] font-studio text-xs font-bold"
                      :class="index === displayedSafetyStep(progress) ? 'bg-[#f37021] text-[#0b0f17]' : 'bg-white/10 text-slate-300'"
                    >{{ pad(index + 1) }}</span>
                    <p class="shop-cond text-lg">{{ step.title }}</p>
                  </div>
                  <span class="font-studio text-[10px] uppercase tracking-wider text-[#f37021]">
                    {{ index === displayedSafetyStep(progress) ? 'ĐANG KIỂM CHỨNG' : 'XEM BƯỚC' }}
                  </span>
                </div>
                <p class="mt-2 pl-11 text-[13px] leading-6 text-slate-300">{{ step.desc }}</p>
                <div class="ml-11 mt-3 h-[3px] overflow-hidden bg-white/15">
                  <span
                    class="block h-full bg-[#f37021] transition-all duration-150"
                    :style="{ width: (manualSafetyStep === index ? 100 : stepPercent(progress, index)) + '%' }"
                  ></span>
                </div>
              </li>
            </ol>
          </div>
        </div>
      </template>
    </ShopAct>

    <!-- ============================================================
         BLOCK 2 · SLAB CHUYỂN CẢNH CAM FPT (Copy block-hand Frostwhistle)
         ============================================================ -->
    <section
      ref="slabBlockRef"
      aria-label="Cam kết chính hãng"
      class="relative z-10 -mt-[12svh] overflow-hidden bg-gradient-to-b from-transparent via-[#f37021] via-30% to-[#f37021] pb-20 pt-[16svh]"
    >
      <div class="mx-auto flex max-w-[1400px] flex-col items-center justify-center gap-3 px-5 sm:px-9">
        <p class="slab-chunk-1 shop-chunk shop-chunk--cream shop-display -rotate-[1.4deg] px-6 py-3 text-[clamp(2rem,6vw,5.2rem)]">
          CHÍNH HÃNG TỪ KHO
        </p>
        <p class="slab-chunk-2 shop-chunk shop-chunk--sky shop-display rotate-[1deg] px-6 py-3 text-[clamp(2rem,6vw,5.2rem)]">
          CÂN ĐỦ KÝ TẠI BẾP
        </p>
      </div>
    </section>

    <!-- ============================================================
         ACT 4 · LIÊN HỆ + ĐỊA CHỈ KHO BÃI
         ============================================================ -->
    <section id="lien-he" class="relative px-4 py-16 sm:px-8 sm:py-24">
      <div class="mx-auto max-w-[1400px]">
        <p class="shop-eyebrow text-[#c2410c]">{{ text('contact.eyebrow') }}</p>
        <h2 class="shop-mega mt-3 max-w-4xl text-[#0b0f17]">{{ text('contact.title') }}</h2>

        <div class="mt-10 grid gap-8 lg:grid-cols-[1.05fr_0.95fr] lg:items-center lg:gap-12">
          <div class="space-y-4">
            <ul class="grid gap-4 sm:grid-cols-1">
              <li class="flex gap-4 rounded-[4px] border-2 border-[#0b0f17] bg-white p-4 shadow-[4px_4px_0_rgba(11,15,23,0.12)]">
                <span class="grid h-10 w-10 shrink-0 place-items-center rounded-[3px] bg-[#0b0f17] text-[#f37021]">
                  <ShopIcon name="mapPin" size="sm" />
                </span>
                <div>
                  <p class="shop-eyebrow text-slate-500">Địa chỉ cửa hàng / Kho</p>
                  <p class="mt-1 text-[15px] font-bold leading-6 text-[#0b0f17]">{{ text('contact.address') }}</p>
                </div>
              </li>

              <li class="flex gap-4 rounded-[4px] border-2 border-[#0b0f17] bg-white p-4 shadow-[4px_4px_0_rgba(11,15,23,0.12)]">
                <span class="grid h-10 w-10 shrink-0 place-items-center rounded-[3px] bg-[#f37021] text-[#0b0f17]">
                  <ShopIcon name="phone" size="sm" />
                </span>
                <div>
                  <p class="shop-eyebrow text-slate-500">Tổng đài điều phối 24/7</p>
                  <a :href="hotlineHref" class="mt-1 block font-studio text-lg font-bold text-[#c2410c] hover:underline">{{ text('contact.hotline') }}</a>
                </div>
              </li>

              <li class="flex gap-4 rounded-[4px] border-2 border-[#0b0f17] bg-white p-4 shadow-[4px_4px_0_rgba(11,15,23,0.12)]">
                <span class="grid h-10 w-10 shrink-0 place-items-center rounded-[3px] bg-[#0056a8] text-white">
                  <ShopIcon name="clock" size="sm" />
                </span>
                <div>
                  <p class="shop-eyebrow text-slate-500">Giờ phục vụ</p>
                  <p class="mt-1 text-[15px] font-bold text-[#0b0f17]">{{ text('contact.hours') }}</p>
                </div>
              </li>
            </ul>

            <p class="border-l-4 border-[#f37021] bg-white px-4 py-3 text-[13px] font-medium leading-6 text-slate-700">
              {{ text('contact.note') }}
            </p>

            <div class="flex flex-wrap items-center gap-3 pt-2">
              <a :href="hotlineHref" class="shop-pill shop-pill--orange text-xs">
                <span>Gọi đặt gas ngay</span>
                <span class="shop-pill-chip"><ShopIcon name="phone" size="sm" /></span>
              </a>
              <a :href="text('contact.mapsUrl')" target="_blank" rel="noopener" class="shop-pill shop-pill--ghost text-xs">
                <ShopIcon name="road" size="sm" />
                <span>Chỉ đường Google Maps</span>
              </a>
            </div>
          </div>

          <figure class="relative overflow-hidden rounded-[4px] border-2 border-[#0b0f17] bg-[#0b0f17] shadow-[8px_8px_0_#f37021]">
            <img
              :src="image('contact.image')"
              alt="Quầy tiếp khách và kho phân phối PolyGas"
              class="aspect-[4/3] w-full object-cover"
            />
            <span class="absolute bottom-4 left-4 rounded-[2px] border-2 border-[#0b0f17] bg-[#f37021] px-3.5 py-1.5 font-studio text-[11px] font-bold uppercase tracking-[0.14em] text-[#0b0f17]">
              ĐỔI VỎ TẬN NƠI • CÂN ĐỦ KÝ
            </span>
          </figure>
        </div>
      </div>
    </section>

    <!-- ============================================================
         DANH MỤC ĐẦY ĐỦ (Lọc + Tìm kiếm + Đặt hàng)
         ============================================================ -->
    <section id="danh-muc" class="border-t-2 border-[#0b0f17] bg-white px-4 py-16 sm:px-8 sm:py-20">
      <div class="mx-auto max-w-[1400px]">
        <div class="flex flex-wrap items-end justify-between gap-5">
          <div>
            <p class="shop-eyebrow text-[#c2410c]">DANH MỤC TRỰC TIẾP</p>
            <h2 class="shop-display mt-2 text-[clamp(1.9rem,4.4vw,3.2rem)] text-[#0b0f17]">Tất cả mặt hàng</h2>
            <p class="mt-2 text-[13px] font-medium text-slate-600">
              {{ loading ? 'Đang đồng bộ kho hàng…' : `${filteredProducts.length} loại bình đồng bộ trực tiếp từ hệ thống kho` }}
            </p>
          </div>

          <form class="flex items-center gap-2" @submit.prevent="applySearch">
            <input v-model="searchInput" class="shop-input w-56 text-[13px]" type="search" placeholder="Tìm bình gas…" />
            <button type="submit" class="shop-pill shop-pill--orange text-xs">Tìm</button>
          </form>
        </div>

        <div class="mt-6 flex flex-wrap gap-2">
          <button
            v-for="category in categories"
            :key="category.value"
            type="button"
            class="rounded-[3px] border-2 px-4 py-2 font-studio text-xs font-bold uppercase tracking-wider transition"
            :class="activeCategory === category.value
              ? 'border-[#0b0f17] bg-[#0b0f17] text-[#f37021]'
              : 'border-slate-300 bg-[#f3f5f8] text-[#0b0f17] hover:border-[#0b0f17]'"
            @click="activeCategory = category.value"
          >
            {{ category.label }}
          </button>
        </div>

        <div v-if="loading" class="mt-8 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4">
          <div v-for="n in 4" :key="`sk-${n}`" class="shop-skeleton h-80 rounded-[4px]"></div>
        </div>

        <div v-else-if="error" class="mt-8 rounded-[4px] border-2 border-red-300 bg-red-50 p-6 text-center">
          <p class="text-sm font-bold text-[#b91c1c]">{{ error }}</p>
          <button type="button" class="shop-pill mt-4 text-xs" @click="loadProducts">Thử lại</button>
        </div>

        <div v-else-if="filteredProducts.length" class="mt-8 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4">
          <ProductCard
            v-for="product in visibleProducts"
            :key="product.inventoryId"
            :product="product"
            @add="handleAdd"
          />
        </div>

        <div v-else class="mt-8 rounded-[4px] border-2 border-slate-300 bg-[#f8fafc] p-8 text-center">
          <p class="text-sm font-bold text-[#0b0f17]">Không tìm thấy mặt hàng phù hợp.</p>
          <button type="button" class="shop-pill mt-4 text-xs" @click="clearSearch">Xóa bộ lọc tìm kiếm</button>
        </div>

        <div v-if="filteredProducts.length > COLLAPSED_COUNT" class="mt-8 flex justify-center">
          <button type="button" class="shop-pill shop-pill--ghost text-xs" @click="toggleAll">
            {{ showAll ? 'Thu gọn danh sách' : `Xem tất cả ${filteredProducts.length} mặt hàng` }}
          </button>
        </div>
      </div>
    </section>

    <transition name="toast">
      <div
        v-if="toastMessage"
        class="fixed bottom-16 left-1/2 z-50 -translate-x-1/2 rounded-[4px] border-2 border-[#f37021] bg-[#0b0f17] px-5 py-3 text-xs font-bold text-white shadow-[4px_4px_0_#f37021]"
        role="status"
      >
        <span class="flex items-center gap-2">
          <ShopIcon name="check" size="sm" class="text-[#f37021]" />
          {{ toastMessage }}
        </span>
      </div>
    </transition>
  </ShopShell>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import gsap from 'gsap'
import { ScrollTrigger } from 'gsap/ScrollTrigger'
import ProductCard from '../../components/shop/ProductCard.vue'
import ProductCarousel3D from '../../components/shop/ProductCarousel3D.vue'
import ShopAct from '../../components/shop/ShopAct.vue'
import ShopIcon from '../../components/shop/ShopIcon.vue'
import ShopShell from '../../components/shop/ShopShell.vue'
import ShopStationBar from '../../components/shop/ShopStationBar.vue'
import { vCopyFade } from '../../directives/copyFade.js'
import shopService from '../../services/shopService.js'
import { loadStorefrontContent, storefrontState } from '../../services/storefrontService.js'
import { addToCart, resolveImageUrl } from '../../utils/shop.js'

gsap.registerPlugin(ScrollTrigger)

const COLLAPSED_COUNT = 4

const route = useRoute()
const router = useRouter()

const content = computed(() => storefrontState.data)
const products = ref([])
const loading = ref(true)
const error = ref('')
const activeCategory = ref('all')
const searchInput = ref(route.query.q || '')
const searchKeyword = ref(route.query.q || '')
const toastMessage = ref('')
const showAll = ref(false)
const manualSafetyStep = ref(null)
const carouselScrollProgress = ref(0.5)
let toastTimer = null
let gsapMatchMedia = null

const heroHeadlineRef = ref(null)
const phraseBlockRef = ref(null)
const slabBlockRef = ref(null)
const carouselSectionRef = ref(null)
const ribbonSectionRef = ref(null)
const ribbonTrackRef = ref(null)

const stations = [
  { id: 'cua-hang', label: 'Cửa hàng' },
  { id: 'mat-hang', label: 'Model 3D' },
  { id: 'an-toan', label: 'Kiểm định' },
  { id: 'lien-he', label: 'Liên hệ' },
  { id: 'danh-muc', label: 'Danh mục' }
]

const categories = [
  { value: 'all', label: 'Tất cả' },
  { value: 'household', label: 'Dân dụng 12kg' },
  { value: 'industrial', label: 'Công nghiệp 45kg' },
  { value: 'mini', label: 'Lon mini' }
]

const showcaseProducts = computed(() => {
  const raw = text('products.featuredIds')
  if (!raw || !products.value.length) return products.value
  const ids = raw
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
  if (!ids.length) return products.value
  const map = new Map(products.value.map((p) => [p.inventoryId, p]))
  const picked = ids.map((id) => map.get(id)).filter(Boolean)
  return picked.length ? picked : products.value
})

const ribbonBadges = computed(() => {
  const productTags = showcaseProducts.value.map(
    (p) => `${p.containerType} · ${Number(p.effectivePrice || 0).toLocaleString('vi-VN')} ₫`
  )
  return [
    ...productTags,
    'CÂN ĐỐI CHỨNG ĐỦ KÝ TẠI BẾP',
    '0Đ TRẢ TRƯỚC • VIETQR / TIỀN MẶT'
  ]
})

function text(key) {
  const value = content.value[key]
  return typeof value === 'string' && value.trim() ? value : ''
}

function image(key) {
  return resolveImageUrl(text(key))
}

const heroFrames = computed(() => [image('hero.image')])
const safetyFrames = computed(() => [image('safety.image')])
const hotlineHref = computed(() => `tel:${text('contact.hotline').replace(/[^\d+]/g, '')}`)

const safetySteps = computed(() => [
  { title: text('safety.step1.title'), desc: text('safety.step1.desc') },
  { title: text('safety.step2.title'), desc: text('safety.step2.desc') },
  { title: text('safety.step3.title'), desc: text('safety.step3.desc') }
])

function activeStep(progress) {
  return Math.min(2, Math.floor(progress * 3))
}

function displayedSafetyStep(progress) {
  if (manualSafetyStep.value !== null && progress > 0.35 && progress < 0.92) {
    return manualSafetyStep.value
  }
  return activeStep(progress)
}

function stepPercent(progress, index) {
  return Math.round(Math.min(1, Math.max(0, progress * 3 - index)) * 100)
}

function radialFloodStyle(progress) {
  const step = displayedSafetyStep(progress)
  const palette =
    step === 0
      ? 'rgba(0, 86, 168, 0.24)'
      : step === 1
        ? 'rgba(243, 112, 33, 0.28)'
        : 'rgba(4, 120, 87, 0.24)'
  const radius = Math.round(18 + (progress % 0.34) * 240)
  return {
    backgroundColor: palette,
    clipPath: `circle(${radius}% at 74% 48%)`
  }
}

const LEADER_TARGETS = [
  { dotX: 740, dotY: 230, path: 'M 560 205 L 675 205 L 740 230' },
  { dotX: 720, dotY: 310, path: 'M 560 285 L 660 285 L 720 310' },
  { dotX: 760, dotY: 380, path: 'M 560 365 L 685 365 L 760 380' }
]

function activeLeader(progress) {
  const idx = displayedSafetyStep(progress)
  return LEADER_TARGETS[idx] || LEADER_TARGETS[0]
}

function pad(value) {
  return String(value).padStart(2, '0')
}

const filteredProducts = computed(() => {
  const keyword = searchKeyword.value.trim().toLowerCase()
  return products.value.filter((product) => {
    const name = (product.containerType || '').toLowerCase()
    const matchesCategory =
      activeCategory.value === 'all'
        ? true
        : activeCategory.value === 'household'
          ? name.includes('12kg')
          : activeCategory.value === 'industrial'
            ? name.includes('45kg')
            : name.includes('mini') || name.includes('lon')
    const matchesKeyword =
      !keyword || name.includes(keyword) || (product.description || '').toLowerCase().includes(keyword)
    return matchesCategory && matchesKeyword
  })
})

const visibleProducts = computed(() =>
  showAll.value ? filteredProducts.value : filteredProducts.value.slice(0, COLLAPSED_COUNT)
)

function toggleAll() {
  showAll.value = !showAll.value
}

async function loadProducts() {
  loading.value = true
  error.value = ''
  try {
    products.value = await shopService.getCatalog()
  } catch (err) {
    error.value = err.message || 'Không tải được danh sách sản phẩm. Vui lòng thử lại.'
  } finally {
    loading.value = false
  }
}

function applySearch() {
  searchKeyword.value = searchInput.value
  showAll.value = true
  router.replace({ path: '/shop', query: searchInput.value ? { q: searchInput.value } : {} })
}

function clearSearch() {
  searchInput.value = ''
  searchKeyword.value = ''
  router.replace({ path: '/shop' })
}

function handleAdd(product) {
  if (!product || product.isFallback) return
  addToCart(product, 1)
  toastMessage.value = `Đã thêm ${product.containerType} vào giỏ`
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => {
    toastMessage.value = ''
  }, 2400)
}

function initGsapAnimations() {
  gsapMatchMedia = gsap.matchMedia()
  gsapMatchMedia.add('(prefers-reduced-motion: no-preference)', () => {
    if (heroHeadlineRef.value) {
      gsap.from('.hero-chunk-1, .hero-chunk-2', {
        y: 36,
        opacity: 0,
        duration: 0.65,
        stagger: 0.12,
        ease: 'power3.out'
      })
    }

    if (phraseBlockRef.value) {
      gsap.to('.phrase-line-1', {
        xPercent: -8,
        ease: 'none',
        scrollTrigger: { trigger: phraseBlockRef.value, start: 'top bottom', end: 'bottom top', scrub: 1 }
      })
      gsap.to('.phrase-line-2', {
        xPercent: 8,
        ease: 'none',
        scrollTrigger: { trigger: phraseBlockRef.value, start: 'top bottom', end: 'bottom top', scrub: 1 }
      })
    }

    if (slabBlockRef.value) {
      gsap.to('.slab-chunk-1', {
        xPercent: -6,
        rotation: -3,
        ease: 'none',
        scrollTrigger: { trigger: slabBlockRef.value, start: 'top bottom', end: 'bottom top', scrub: 1 }
      })
      gsap.to('.slab-chunk-2', {
        xPercent: 6,
        rotation: 3,
        ease: 'none',
        scrollTrigger: { trigger: slabBlockRef.value, start: 'top bottom', end: 'bottom top', scrub: 1 }
      })
    }

    if (carouselSectionRef.value) {
      ScrollTrigger.create({
        trigger: carouselSectionRef.value,
        start: 'top bottom',
        end: 'bottom top',
        onUpdate: (self) => {
          carouselScrollProgress.value = self.progress
        }
      })
    }

    if (ribbonSectionRef.value && ribbonTrackRef.value) {
      gsap.fromTo(
        ribbonTrackRef.value,
        { xPercent: 4 },
        {
          xPercent: -28,
          ease: 'none',
          scrollTrigger: {
            trigger: ribbonSectionRef.value,
            start: 'top bottom',
            end: 'bottom top',
            scrub: 0.8
          }
        }
      )
    }
  })
}

watch(
  () => route.query.q,
  (value) => {
    searchKeyword.value = value || ''
    searchInput.value = value || ''
    if (value) showAll.value = true
  }
)

onMounted(() => {
  loadStorefrontContent(true)
  loadProducts()
  initGsapAnimations()
})

onBeforeUnmount(() => {
  clearTimeout(toastTimer)
  if (gsapMatchMedia) gsapMatchMedia.revert()
})
</script>

<style scoped>
.toast-enter-active,
.toast-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}
.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translate(-50%, 8px);
}
</style>
