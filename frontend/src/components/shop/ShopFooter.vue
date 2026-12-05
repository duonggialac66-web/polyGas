<template>
  <footer class="mt-20 border-t border-shop-line bg-white">
    <div class="mx-auto grid max-w-7xl gap-10 px-4 py-12 sm:px-6 lg:grid-cols-4 lg:px-8">
      <div>
        <div class="flex items-center gap-2.5">
          <span class="grid h-10 w-10 place-items-center rounded-xl bg-shop-primary text-white">
            <ShopIcon name="flame" size="md" />
          </span>
          <div>
            <p class="text-base font-extrabold tracking-tight text-shop-ink">PolyGas</p>
            <p class="text-xs font-medium text-shop-muted">Gas chính hãng · Giao trong ngày</p>
          </div>
        </div>
        <p class="mt-4 text-sm leading-6 text-shop-muted">
          Hệ thống phân phối gas dân dụng và công nghiệp. Đặt gas online, theo dõi đơn hàng và
          thanh toán minh bạch ngay trên điện thoại.
        </p>
      </div>

      <div>
        <h3 class="text-sm font-bold uppercase tracking-wider text-shop-ink">Mua hàng</h3>
        <ul class="mt-4 space-y-2.5 text-sm text-shop-muted">
          <li><RouterLink to="/shop" class="transition hover:text-shop-primary">Tất cả sản phẩm</RouterLink></li>
          <li><RouterLink to="/shop/cart" class="transition hover:text-shop-primary">Giỏ hàng</RouterLink></li>
          <li><RouterLink to="/shop/orders" class="transition hover:text-shop-primary">Đơn của tôi</RouterLink></li>
          <li><RouterLink to="/shop/profile" class="transition hover:text-shop-primary">Địa chỉ giao gas</RouterLink></li>
        </ul>
      </div>

      <div>
        <h3 class="text-sm font-bold uppercase tracking-wider text-shop-ink">Hỗ trợ</h3>
        <ul class="mt-4 space-y-2.5 text-sm text-shop-muted">
          <li class="flex items-center gap-2"><ShopIcon name="phone" size="sm" /> 1900 6868</li>
          <li class="flex items-center gap-2"><ShopIcon name="clock" size="sm" /> 7:00 – 21:00 hằng ngày</li>
          <li class="flex items-center gap-2"><ShopIcon name="truck" size="sm" /> Giao trong 2 giờ</li>
        </ul>
      </div>

      <div>
        <h3 class="text-sm font-bold uppercase tracking-wider text-shop-ink">Cam kết</h3>
        <ul class="mt-4 space-y-2.5 text-sm text-shop-muted">
          <li class="flex items-center gap-2"><ShopIcon name="shield" size="sm" /> Bình gas kiểm định an toàn</li>
          <li class="flex items-center gap-2"><ShopIcon name="check" size="sm" /> Thu đổi vỏ rỗng tận nơi</li>
          <li class="flex items-center gap-2"><ShopIcon name="check" size="sm" /> Giá hiển thị đã gồm VAT</li>
        </ul>
      </div>
    </div>

    <div class="border-t border-shop-line">
      <div class="mx-auto flex max-w-7xl flex-col gap-2 px-4 py-5 text-xs text-shop-muted sm:flex-row sm:items-center sm:justify-between sm:px-6 lg:px-8">
        <p>© 2026 PolyGas. Cổng đặt gas trực tuyến cho khách hàng.</p>
        <p>Hotline kỹ thuật: 1900 6868 · polygas.vn</p>
      </div>
    </div>
  </footer>
</template>

<script setup>
import ShopIcon from './ShopIcon.vue'
</script>
