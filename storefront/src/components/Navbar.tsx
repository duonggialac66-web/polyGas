"use client";

import React, { useState } from "react";
import Link from "next/link";
import { Menu, PhoneCall, ShieldCheck, ShoppingBag, X } from "lucide-react";
import { PolyGasLogo } from "@/components/CylinderGraphic";
import { BRAND_HOTLINE, BRAND_HOTLINE_TEL } from "@/lib/seo";

const NAV_LINKS = [
  { href: "/#bang-gia", label: "Bảng giá gas" },
  { href: "/#an-toan", label: "Cam kết 5 bước" },
  { href: "/#khach-hang-si", label: "Quán ăn & Sỉ" },
  { href: "/an-toan-su-dung-gas", label: "Cẩm nang an toàn" },
  { href: "/#hoi-dap", label: "Hỏi đáp" },
];

export function Navbar() {
  const [mobileOpen, setMobileOpen] = useState(false);

  return (
    <header className="sticky top-0 z-40 border-b border-slate-200/90 bg-white/95 backdrop-blur supports-[backdrop-filter]:bg-white/90">
      <div className="mx-auto flex h-20 max-w-7xl items-center justify-between gap-4 px-4 sm:px-6 lg:px-8">
        <Link
          href="/"
          className="flex items-center gap-3 rounded-lg py-1 focus-visible:outline-none"
          aria-label="PolyGas — Trang chủ đặt gas chính hãng"
        >
          <PolyGasLogo className="h-10 w-10 shrink-0" />
          <div className="flex flex-col leading-tight">
            <span className="text-lg font-extrabold tracking-tight text-[#0f172a]">
              PolyGas
            </span>
            <span className="flex items-center gap-1 text-xs font-semibold text-[#065f46]">
              <ShieldCheck className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
              Giao nhanh 15–30p
            </span>
          </div>
        </Link>

        <nav
          aria-label="Điều hướng chính"
          className="hidden items-center gap-1 lg:flex"
        >
          {NAV_LINKS.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              className="rounded-lg px-3 py-2 text-sm font-semibold text-slate-700 transition-colors hover:bg-slate-100 hover:text-[#0f172a]"
            >
              {item.label}
            </Link>
          ))}
        </nav>

        <div className="hidden items-center gap-3 md:flex">
          <a
            href={BRAND_HOTLINE_TEL}
            className="inline-flex min-h-11 items-center gap-2 rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2 text-sm font-bold text-[#0f172a] transition-colors hover:border-slate-300 hover:bg-slate-100"
          >
            <PhoneCall className="h-4 w-4 text-[#c2410c]" aria-hidden="true" />
            <span className="font-mono tabular-nums">{BRAND_HOTLINE}</span>
          </a>

          <Link
            href="/#theo-doi-don"
            className="inline-flex min-h-11 items-center rounded-xl border border-slate-300 px-3.5 py-2 text-sm font-semibold text-slate-700 transition-colors hover:bg-slate-100 hover:text-[#0f172a]"
          >
            Tài khoản &amp; Đơn
          </Link>

          <Link
            href="/#dat-gas"
            className="inline-flex min-h-11 items-center gap-2 rounded-xl bg-[#c2410c] px-4 py-2.5 text-sm font-bold text-white shadow-sm transition-colors hover:bg-[#9a3412]"
          >
            <ShoppingBag className="h-4 w-4" aria-hidden="true" />
            <span>Đặt Gas Ngay</span>
          </Link>
        </div>

        <div className="flex items-center gap-2 md:hidden">
          <Link
            href="/#dat-gas"
            className="inline-flex min-h-11 items-center gap-1.5 rounded-xl bg-[#c2410c] px-3.5 py-2 text-sm font-bold text-white"
          >
            <span>Đặt Gas</span>
          </Link>
          <button
            type="button"
            onClick={() => setMobileOpen((prev) => !prev)}
            aria-expanded={mobileOpen}
            aria-controls="mobile-nav-menu"
            aria-label={mobileOpen ? "Đóng menu điều hướng" : "Mở menu điều hướng"}
            className="inline-flex h-11 w-11 items-center justify-center rounded-xl border border-slate-200 bg-white text-[#0f172a] hover:bg-slate-100"
          >
            {mobileOpen ? (
              <X className="h-5 w-5" aria-hidden="true" />
            ) : (
              <Menu className="h-5 w-5" aria-hidden="true" />
            )}
          </button>
        </div>
      </div>

      {mobileOpen && (
        <nav
          id="mobile-nav-menu"
          aria-label="Menu di động"
          className="border-t border-slate-200 bg-white px-4 pb-5 pt-3 md:hidden"
        >
          <div className="flex flex-col gap-1.5">
            {NAV_LINKS.map((item) => (
              <Link
                key={item.href}
                href={item.href}
                onClick={() => setMobileOpen(false)}
                className="flex min-h-11 items-center rounded-xl px-3 text-base font-semibold text-slate-800 hover:bg-slate-100"
              >
                {item.label}
              </Link>
            ))}
            <Link
              href="/#theo-doi-don"
              onClick={() => setMobileOpen(false)}
              className="flex min-h-11 items-center rounded-xl px-3 text-base font-semibold text-slate-800 hover:bg-slate-100"
            >
              Đăng nhập &amp; Theo dõi đơn
            </Link>
            <a
              href={BRAND_HOTLINE_TEL}
              className="mt-2 flex min-h-12 items-center justify-center gap-2 rounded-xl border border-slate-300 bg-slate-50 px-4 text-base font-bold text-[#0f172a]"
            >
              <PhoneCall className="h-4 w-4 text-[#c2410c]" aria-hidden="true" />
              Gọi khẩn cấp: {BRAND_HOTLINE}
            </a>
          </div>
        </nav>
      )}
    </header>
  );
}
