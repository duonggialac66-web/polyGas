# PolyGas Next.js Storefront (SEO + Đặt Gas Trực Tuyến)

Trang chủ & cổng đặt gas công khai dành cho khách hàng PolyGas, được xây dựng với **Next.js App Router (TypeScript + Tailwind CSS)** để tối ưu SEO kỹ thuật, tốc độ tải đầu trang và chuyển đổi đặt gas tin cậy.

> Hệ thống nội bộ (Admin, Manager, Shipper điều phối) tiếp tục chạy song song ở thư mục [`../frontend`](../frontend) (Vue 3) và kết nối chung backend Spring Boot tại cổng `:8080`.

## Kiến trúc SEO & Tính năng nổi bật

- **Next.js App Router + Server Components (`cacheComponents: true` + `<Suspense>`):**
  - Shell trang chủ SEO (Hero, Cam kết 5 bước, Bảng so sánh Lẻ/Sỉ, Testimonials, FAQ) render ngay từ Server HTML.
  - Bảng giá & tồn kho kết nối trực tiếp tới `GET /api/v1/public/catalog` qua `<Suspense>` (tự động fallback an toàn nếu backend `:8080` tạm tắt khi build).
- **SEO Toàn diện (`src/app/`):**
  - `layout.tsx`: `Be Vietnam Pro` & `JetBrains Mono` qua `next/font/google`, OpenGraph tiếng Việt (`vi_VN`), Twitter card, canonical, robots, Schema.org JSON-LD (`Organization`, `LocalBusiness`, `FAQPage`).
  - `sitemap.ts`, `robots.ts`, `manifest.ts`, `opengraph-image.tsx`, `icon.tsx`.
  - Trang SEO chi tiết từng loại bình `/san-pham/[slug]` (`BreadcrumbList` + `Product` + `Offer` JSON-LD) và trang cẩm nang `/an-toan-su-dung-gas` (`HowTo` JSON-LD).
- **Luồng đặt gas thực tế gắn Backend Spring Boot:**
  - Khách mới: Đặt nhanh & tự tạo tài khoản `CUSTOMER` (`POST /api/v1/auth/register-customer`) + tạo đơn ngay (`POST /api/v1/customer-orders`).
  - Khách quen / Quán ăn (`LE` / `SI`): Đăng nhập (`POST /api/v1/auth/login`) -> tự động nạp bảng giá ưu đãi riêng (`customerPrice`), theo dõi đơn (`GET /api/v1/customer-orders/my-orders`) và hủy đơn khi còn `PENDING` (`PATCH /api/v1/customer-orders/{id}/status`).
  - Hỗ trợ gắn tọa độ GPS và thanh toán khi nhận hàng (Tiền mặt / VietQR shipper, 0đ trả trước).

## Khởi chạy local

Cần chạy backend Spring Boot tại `http://localhost:8080` (hoặc cấu hình biến môi trường bên dưới):

```bash
# Cài dependencies (nếu mới clone)
npm install

# Chạy dev tại http://localhost:3000
npm run dev

# Build production & kiểm tra
npm run lint
npm run build
```

## Biến môi trường tùy chọn (`.env.local`)

| Biến | Mặc định | Mục đích |
|---|---|---|
| `NEXT_PUBLIC_API_BASE_URL` | `http://localhost:8080` | URL backend Spring Boot cho trình duyệt gọi API |
| `BACKEND_INTERNAL_URL` | `http://localhost:8080` | URL backend dùng trong Server Component (SSR) |
| `NEXT_PUBLIC_SITE_URL` | `http://localhost:3000` | Domain chính thức dùng trong `metadataBase`, `sitemap.xml`, JSON-LD |
| `NEXT_PUBLIC_STAFF_CONSOLE_URL` | `http://localhost:5173/login` | Đường dẫn cổng quản trị/nhân viên Vue |
