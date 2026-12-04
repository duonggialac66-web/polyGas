import React from "react";

export default function RootLoading() {
  return (
    <div
      aria-busy="true"
      aria-label="Đang tải trang đặt gas PolyGas"
      className="flex min-h-dvh flex-col bg-[#f8fafc]"
    >
      <div className="h-20 border-b border-slate-200 bg-white" />
      <div className="h-[28rem] bg-[#0f172a]" />
      <div className="mx-auto w-full max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {[1, 2, 3, 4].map((slot) => (
            <div
              key={slot}
              className="h-72 animate-pulse rounded-3xl border border-slate-200 bg-white"
            />
          ))}
        </div>
      </div>
    </div>
  );
}
