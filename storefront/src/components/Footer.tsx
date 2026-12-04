import React from "react";
import Link from "next/link";
import { Clock, MapPin, PhoneCall, ShieldCheck } from "lucide-react";
import { PolyGasLogo } from "@/components/CylinderGraphic";
import {
  BRAND_HOTLINE,
  BRAND_HOTLINE_TEL,
  STAFF_CONSOLE_URL,
} from "@/lib/seo";

export function Footer() {
  return (
    <footer className="mt-auto border-t border-slate-800 bg-[#020617] text-slate-200">
      <div className="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="grid gap-10 md:grid-cols-2 lg:grid-cols-4">
          <div className="space-y-4">
            <div className="flex items-center gap-3">
              <PolyGasLogo className="h-10 w-10 shrink-0" />
              <div>
                <p className="text-lg font-extrabold text-white">PolyGas</p>
                <p className="text-xs font-medium text-emerald-300">
                  Gas Chính Hãng • Kiểm Định An Toàn
                </p>
              </div>
            </div>
            <p className="max-w-xs text-sm leading-relaxed text-slate-300">
              Hệ thống giao đổi bình gas dân dụng 12kg và công nghiệp 45kg trực
              tiếp từ kho PolyGas. Cân đủ ký tại nhà, kiểm tra rò rỉ miễn phí,
              chỉ thanh toán sau khi lắp đặt hoàn tất.
            </p>
          </div>

          <div className="space-y-3">
            <h2 className="text-sm font-bold uppercase tracking-wider text-white">
              Sản phẩm &amp; Đặt hàng
            </h2>
            <ul className="space-y-2 text-sm text-slate-300">
              <li>
                <Link
                  href="/san-pham/binh-12kg-xam"
                  className="hover:text-white hover:underline"
                >
                  Bình Gas 12kg Xám Gia Đình
                </Link>
              </li>
              <li>
                <Link
                  href="/san-pham/binh-12kg-do"
                  className="hover:text-white hover:underline"
                >
                  Bình Gas 12kg Đỏ Cao Cấp
                </Link>
              </li>
              <li>
                <Link
                  href="/san-pham/binh-45kg-cong-nghiep"
                  className="hover:text-white hover:underline"
                >
                  Bình Gas 45kg Nhà Hàng &amp; Bếp Sỉ
                </Link>
              </li>
              <li>
                <Link
                  href="/san-pham/gas-lon-mini"
                  className="hover:text-white hover:underline"
                >
                  Lon Gas Mini An Toàn Du Lịch
                </Link>
              </li>
            </ul>
          </div>

          <div className="space-y-3">
            <h2 className="text-sm font-bold uppercase tracking-wider text-white">
              An toàn &amp; Hỗ trợ
            </h2>
            <ul className="space-y-2 text-sm text-slate-300">
              <li>
                <Link
                  href="/an-toan-su-dung-gas"
                  className="hover:text-white hover:underline"
                >
                  Cẩm nang kiểm tra rò rỉ &amp; tem QR
                </Link>
              </li>
              <li>
                <Link href="/#an-toan" className="hover:text-white hover:underline">
                  Quy trình giao lắp 5 bước chuẩn
                </Link>
              </li>
              <li>
                <Link href="/#hoi-dap" className="hover:text-white hover:underline">
                  Câu hỏi thường gặp (FAQ)
                </Link>
              </li>
              <li>
                <Link
                  href="/#theo-doi-don"
                  className="hover:text-white hover:underline"
                >
                  Tra cứu đơn &amp; giá khách quen
                </Link>
              </li>
            </ul>
          </div>

          <div className="space-y-3">
            <h2 className="text-sm font-bold uppercase tracking-wider text-white">
              Tổng đài điều phối 24/7
            </h2>
            <ul className="space-y-2.5 text-sm text-slate-300">
              <li className="flex items-center gap-2.5">
                <PhoneCall
                  className="h-4 w-4 shrink-0 text-[#fb923c]"
                  aria-hidden="true"
                />
                <a
                  href={BRAND_HOTLINE_TEL}
                  className="font-mono text-base font-bold text-white hover:underline"
                >
                  {BRAND_HOTLINE}
                </a>
              </li>
              <li className="flex items-start gap-2.5">
                <Clock
                  className="mt-0.5 h-4 w-4 shrink-0 text-emerald-400"
                  aria-hidden="true"
                />
                <span>Giao lắp mỗi ngày: 06:00 – 22:30 (Hỗ trợ khẩn cấp)</span>
              </li>
              <li className="flex items-start gap-2.5">
                <MapPin
                  className="mt-0.5 h-4 w-4 shrink-0 text-sky-400"
                  aria-hidden="true"
                />
                <span>Kho điều phối trung tâm &amp; đội shipper khu vực</span>
              </li>
              <li className="flex items-start gap-2.5">
                <ShieldCheck
                  className="mt-0.5 h-4 w-4 shrink-0 text-emerald-400"
                  aria-hidden="true"
                />
                <span>0đ trả trước — Tiền mặt hoặc quét VietQR khi nhận bình</span>
              </li>
            </ul>
          </div>
        </div>

        <div className="mt-12 flex flex-col items-start justify-between gap-4 border-t border-slate-800 pt-6 text-xs text-slate-400 sm:flex-row sm:items-center">
          <p>
            © 2026 PolyGas. Dữ liệu bảng giá và tồn kho được đồng bộ trực tiếp
            từ hệ thống điều phối PolyGas.
          </p>
          <a
            href={STAFF_CONSOLE_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="font-medium text-slate-300 underline decoration-slate-600 underline-offset-4 hover:text-white"
          >
            Cổng quản trị &amp; Nhân viên giao nhận
          </a>
        </div>
      </div>
    </footer>
  );
}
