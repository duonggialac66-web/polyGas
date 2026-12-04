import React from "react";
import Link from "next/link";
import {
  ArrowRight,
  BadgeCheck,
  CheckCircle2,
  Clock,
  Flame,
  QrCode,
  Scale,
  ShieldCheck,
  Wallet,
} from "lucide-react";

const HERO_CHECKLIST = [
  {
    step: "01",
    title: "Quét QR & soi màng co van",
    detail: "Kiểm tra tem niêm phong nguyên vẹn, vỏ bình còn hạn kiểm định TCVN.",
    icon: QrCode,
  },
  {
    step: "02",
    title: "Cân điện tử đối chứng tại cửa",
    detail: "Cân đủ tổng trọng lượng vỏ + ruột (12kg hoặc 45kg) trước mặt bạn.",
    icon: Scale,
  },
  {
    step: "03",
    title: "Thử kín rò rỉ van & dây dẫn",
    detail: "Kỹ thuật viên lắp bình tận bếp và kiểm tra áp suất an toàn miễn phí.",
    icon: ShieldCheck,
  },
  {
    step: "04",
    title: "0đ trả trước — Cash / VietQR",
    detail: "Chỉ thanh toán tiền mặt hoặc quét VietQR của shipper sau khi bàn giao.",
    icon: Wallet,
  },
];

export function HeroSection() {
  return (
    <section
      aria-labelledby="hero-heading"
      className="relative overflow-hidden bg-[#0f172a] text-white"
    >
      {/* Subtle architectural grid + warm flame highlight */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_top_right,rgba(251,146,60,0.16),transparent_45%),linear-gradient(to_right,rgba(148,163,184,0.06)_1px,transparent_1px),linear-gradient(to_bottom,rgba(148,163,184,0.06)_1px,transparent_1px)] bg-[length:auto,40px_40px,40px_40px]"
      />

      <div className="relative mx-auto grid max-w-7xl items-center gap-10 px-4 py-14 sm:px-6 sm:py-16 lg:grid-cols-12 lg:gap-12 lg:px-8 lg:py-20">
        <div className="space-y-7 lg:col-span-7">
          <div className="inline-flex items-center gap-2 rounded-full border border-emerald-400/40 bg-emerald-950/90 px-4 py-1.5 text-xs font-bold uppercase tracking-wider text-emerald-200">
            <BadgeCheck className="h-4 w-4 shrink-0 text-emerald-300" aria-hidden="true" />
            <span>Đại lý chính hãng PolyGas • Kiểm định van &amp; Tem QR</span>
          </div>

          <h1
            id="hero-heading"
            className="max-w-[20ch] text-balance text-3xl font-extrabold leading-tight tracking-tight text-white sm:text-5xl lg:text-[3.25rem]"
          >
            Giao gas chính hãng tận bếp{" "}
            <span className="text-[#fb923c]">15–30 phút</span> — Cân đủ ký mới
            thanh toán.
          </h1>

          <p className="max-w-2xl text-base leading-relaxed text-slate-200 sm:text-lg">
            Không còn nỗi lo bình sang chiết lậu hay cân thiếu gas. Nhân viên
            PolyGas mang cân đối chứng tại nhà, lắp đặt và kiểm tra rò rỉ van &amp;
            dây dẫn hoàn toàn miễn phí.{" "}
            <strong className="font-bold text-white">
              Không thu tiền trước trên web — trả tiền mặt hoặc quét VietQR sau khi
              bếp lên lửa xanh an toàn.
            </strong>
          </p>

          <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
            <a
              href="#dat-gas"
              className="inline-flex min-h-13 items-center justify-center gap-2 rounded-xl bg-[#c2410c] px-6 py-3.5 text-base font-bold text-white shadow-lg shadow-orange-950/40 transition-colors hover:bg-[#9a3412]"
            >
              <Flame className="h-5 w-5" aria-hidden="true" />
              <span>Đặt Đổi Gas Ngay (0đ trả trước)</span>
              <ArrowRight className="h-4 w-4" aria-hidden="true" />
            </a>

            <a
              href="#bang-gia"
              className="inline-flex min-h-13 items-center justify-center rounded-xl border border-slate-500 bg-white/5 px-5 py-3.5 text-base font-semibold text-white transition-colors hover:border-slate-300 hover:bg-white/10"
            >
              Xem bảng giá gas hôm nay
            </a>
          </div>

          <div className="grid grid-cols-1 gap-3 pt-2 sm:grid-cols-3">
            <div className="rounded-2xl border border-slate-700/80 bg-slate-900/80 px-4 py-3.5">
              <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-slate-300">
                <Clock className="h-4 w-4 text-[#fb923c]" aria-hidden="true" />
                <span>Tốc độ giao</span>
              </div>
              <p className="mt-1 font-mono text-xl font-bold tabular-nums text-white">
                15–30 phút
              </p>
              <p className="text-xs text-slate-300">Điều phối kho gần nhất</p>
            </div>

            <div className="rounded-2xl border border-slate-700/80 bg-slate-900/80 px-4 py-3.5">
              <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-slate-300">
                <Scale className="h-4 w-4 text-emerald-400" aria-hidden="true" />
                <span>Cam kết trọng lượng</span>
              </div>
              <p className="mt-1 font-mono text-xl font-bold tabular-nums text-white">
                100% đủ ký
              </p>
              <p className="text-xs text-slate-300">Bù ngay nếu lệch chuẩn</p>
            </div>

            <div className="rounded-2xl border border-slate-700/80 bg-slate-900/80 px-4 py-3.5">
              <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-slate-300">
                <Wallet className="h-4 w-4 text-sky-400" aria-hidden="true" />
                <span>Thanh toán sau</span>
              </div>
              <p className="mt-1 font-mono text-xl font-bold tabular-nums text-white">
                0đ trả trước
              </p>
              <p className="text-xs text-slate-300">Tiền mặt hoặc VietQR</p>
            </div>
          </div>
        </div>

        <aside
          aria-label="Quy chuẩn kiểm tra minh bạch tại nhà"
          className="rounded-3xl border border-slate-700 bg-slate-900/95 p-6 shadow-2xl sm:p-7 lg:col-span-5"
        >
          <div className="flex items-start justify-between gap-4 border-b border-slate-800 pb-4">
            <div>
              <p className="text-xs font-bold uppercase tracking-wider text-[#fb923c]">
                Minh bạch trước khi thu tiền
              </p>
              <h2 className="mt-1 text-xl font-extrabold text-white">
                Phiếu kiểm chứng 4 bước tại bếp
              </h2>
            </div>
            <span className="inline-flex items-center gap-1 rounded-lg bg-emerald-950 px-2.5 py-1 text-xs font-bold text-emerald-200 ring-1 ring-emerald-500/40">
              <CheckCircle2 className="h-3.5 w-3.5" aria-hidden="true" />
              Chuẩn PolyGas
            </span>
          </div>

          <ol className="mt-5 space-y-4">
            {HERO_CHECKLIST.map((item) => {
              const Icon = item.icon;
              return (
                <li
                  key={item.step}
                  className="flex items-start gap-3.5 rounded-2xl border border-slate-800 bg-slate-950/60 p-3.5"
                >
                  <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[#0f172a] text-[#fb923c] ring-1 ring-slate-700">
                    <Icon className="h-5 w-5" aria-hidden="true" />
                  </div>
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-xs font-bold text-emerald-300">
                        {item.step}
                      </span>
                      <h3 className="text-sm font-bold text-white">
                        {item.title}
                      </h3>
                    </div>
                    <p className="mt-0.5 text-xs leading-relaxed text-slate-300">
                      {item.detail}
                    </p>
                  </div>
                </li>
              );
            })}
          </ol>

          <div className="mt-5 rounded-2xl border border-slate-700/80 bg-slate-800/70 p-4 text-xs leading-relaxed text-slate-200">
            <strong className="font-bold text-white">Chính sách giá rõ ràng:</strong>{" "}
            Giá hiển thị công khai là{" "}
            <span className="font-semibold text-[#fb923c]">giá tham khảo</span>{" "}
            cho khách đặt mới. Khách quen hộ gia đình &amp; Quán ăn/Nhà hàng đăng
            nhập tài khoản sẽ tự động thấy{" "}
            <strong className="text-white">bảng giá ưu đãi riêng</strong>.
            <div className="mt-3 flex flex-wrap gap-2">
              <Link
                href="/an-toan-su-dung-gas"
                className="font-semibold text-emerald-300 underline decoration-emerald-500/50 underline-offset-4 hover:text-emerald-200"
              >
                Xem cách nhận biết bình thật &amp; thử rò rỉ →
              </Link>
            </div>
          </div>
        </aside>
      </div>
    </section>
  );
}
