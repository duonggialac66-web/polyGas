"use client";

import React, { useEffect } from "react";
import Link from "next/link";
import { AlertTriangle, PhoneCall, RefreshCw } from "lucide-react";
import { BRAND_HOTLINE, BRAND_HOTLINE_TEL } from "@/lib/seo";

export default function GlobalError({
  error,
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  useEffect(() => {
    console.error("PolyGas Storefront Error:", error);
  }, [error]);

  return (
    <div className="flex min-h-dvh items-center justify-center bg-[#f8fafc] px-4 py-16">
      <div className="max-w-lg rounded-3xl border border-slate-200 bg-white p-8 text-center shadow-sm">
        <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-red-50 text-[#b91c1c]">
          <AlertTriangle className="h-7 w-7" aria-hidden="true" />
        </div>
        <h1 className="mt-5 text-2xl font-extrabold text-[#0f172a]">
          Không thể tải tạm thời trang đặt gas
        </h1>
        <p className="mt-2 text-sm leading-relaxed text-slate-600">
          Đã có sự cố kết nối tạm thời. Bạn có thể tải lại trang hoặc gọi thẳng
          tổng đài để được điều phối giao bình gas ngay.
        </p>
        <div className="mt-6 flex flex-col justify-center gap-3 sm:flex-row">
          <button
            type="button"
            onClick={() => reset()}
            className="inline-flex min-h-11 items-center justify-center gap-2 rounded-xl bg-[#0f172a] px-5 py-2.5 text-sm font-bold text-white hover:bg-slate-800"
          >
            <RefreshCw className="h-4 w-4" aria-hidden="true" />
            Thử tải lại
          </button>
          <a
            href={BRAND_HOTLINE_TEL}
            className="inline-flex min-h-11 items-center justify-center gap-2 rounded-xl bg-[#c2410c] px-5 py-2.5 text-sm font-bold text-white hover:bg-[#9a3412]"
          >
            <PhoneCall className="h-4 w-4" aria-hidden="true" />
            Gọi {BRAND_HOTLINE}
          </a>
        </div>
        <div className="mt-4">
          <Link
            href="/"
            className="text-xs font-semibold text-slate-600 underline hover:text-[#0f172a]"
          >
            Quay về trang chủ PolyGas
          </Link>
        </div>
      </div>
    </div>
  );
}
