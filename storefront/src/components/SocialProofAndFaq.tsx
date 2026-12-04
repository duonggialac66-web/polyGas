"use client";

import React, { useState } from "react";
import { ChevronDown, MessageSquareQuote, ShieldCheck } from "lucide-react";
import { FAQ_ITEMS } from "@/lib/seo";

const TESTIMONIALS = [
  {
    name: "Chị Minh Thư",
    context: "Hộ gia đình • Chung cư Quận 7",
    product: "Bình 12kg Đỏ",
    quote:
      "Đang nấu bữa tối thì hết gas, đặt trên web tầm 20 phút đã thấy bạn giao hàng lên tận nơi. Thích nhất là bạn đem cân điện tử cân cho xem đủ ký và kiểm tra lại dây van rất kỹ trước khi thu tiền.",
  },
  {
    name: "Anh Quốc Bảo",
    context: "Chủ quán Phở Gia Truyền • Quận 1",
    product: "Bình 45kg Công Nghiệp (Khách Sỉ)",
    quote:
      "Quán dùng bếp hầm liên tục nên sợ nhất bị đứt gas lúc đông khách. Dùng tài khoản sỉ của PolyGas thấy rõ giá ưu đãi riêng từng loại bình, gọi bù bình cực nhanh và có lịch sử đơn đối soát cuối tháng.",
  },
  {
    name: "Cô Thanh Hà",
    context: "Bếp ăn bán trú • Tân Bình",
    product: "Bình 12kg Xám & 45kg Công Nghiệp",
    quote:
      "Bình giao lúc nào cũng nguyên niêm phong màng co, quét QR rõ ràng nguồn gốc và hạn kiểm định vỏ. Thanh toán quét VietQR ngay sau khi lắp thử lửa xanh rất tiện lợi.",
  },
];

export function SocialProofAndFaq() {
  const [openIndex, setOpenIndex] = useState<number | null>(0);

  return (
    <>
      <section
        aria-labelledby="reviews-heading"
        className="border-t border-slate-200 bg-white py-16 sm:py-20"
      >
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="mx-auto max-w-2xl text-center">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-[#ecfdf5] px-3 py-1 text-xs font-bold uppercase tracking-wider text-[#065f46]">
              <MessageSquareQuote className="h-4 w-4" aria-hidden="true" />
              Phản hồi từ khách hàng thực tế
            </span>
            <h2
              id="reviews-heading"
              className="mt-3 text-2xl font-extrabold tracking-tight text-[#0f172a] sm:text-4xl"
            >
              Trải nghiệm đặt gas minh bạch từ hộ gia đình &amp; chủ quán
            </h2>
          </div>

          <div className="mt-10 grid gap-6 md:grid-cols-3">
            {TESTIMONIALS.map((item) => (
              <figure
                key={item.name}
                className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-[#f8fafc] p-6"
              >
                <blockquote className="text-sm leading-relaxed text-slate-700 sm:text-base">
                  &ldquo;{item.quote}&rdquo;
                </blockquote>
                <figcaption className="mt-5 border-t border-slate-200 pt-4">
                  <div className="flex items-center justify-between gap-2">
                    <p className="font-bold text-[#0f172a]">{item.name}</p>
                    <span className="inline-flex items-center gap-1 rounded-md bg-emerald-100 px-2 py-0.5 text-xs font-bold text-[#065f46]">
                      <ShieldCheck className="h-3.5 w-3.5" aria-hidden="true" />
                      Đã kiểm chứng
                    </span>
                  </div>
                  <p className="mt-0.5 text-xs font-medium text-slate-600">
                    {item.context} • {item.product}
                  </p>
                </figcaption>
              </figure>
            ))}
          </div>
        </div>
      </section>

      <section
        id="hoi-dap"
        aria-labelledby="faq-heading"
        className="border-t border-slate-200 bg-[#f8fafc] py-16 sm:py-20"
      >
        <div className="mx-auto max-w-4xl px-4 sm:px-6 lg:px-8">
          <div className="text-center">
            <h2
              id="faq-heading"
              className="text-2xl font-extrabold tracking-tight text-[#0f172a] sm:text-4xl"
            >
              Câu hỏi thường gặp khi đặt gas online
            </h2>
            <p className="mt-3 text-base text-slate-600">
              Giải đáp rõ ràng mọi băn khoăn về cân ký, thời gian giao, thanh toán
              VietQR và bảng giá sỉ/lẻ.
            </p>
          </div>

          <div className="mt-10 space-y-3">
            {FAQ_ITEMS.map((item, idx) => {
              const isOpen = openIndex === idx;
              const panelId = `faq-panel-${idx}`;
              const btnId = `faq-btn-${idx}`;
              return (
                <div
                  key={item.question}
                  className="overflow-hidden rounded-2xl border border-slate-200 bg-white"
                >
                  <h3>
                    <button
                      id={btnId}
                      type="button"
                      aria-expanded={isOpen}
                      aria-controls={panelId}
                      onClick={() => setOpenIndex(isOpen ? null : idx)}
                      className="flex min-h-14 w-full items-center justify-between gap-4 px-5 py-4 text-left text-base font-bold text-[#0f172a] transition-colors hover:bg-slate-50"
                    >
                      <span>{item.question}</span>
                      <ChevronDown
                        className={`h-5 w-5 shrink-0 text-slate-500 transition-transform ${
                          isOpen ? "rotate-180 text-[#c2410c]" : ""
                        }`}
                        aria-hidden="true"
                      />
                    </button>
                  </h3>
                  <div
                    id={panelId}
                    role="region"
                    aria-labelledby={btnId}
                    hidden={!isOpen}
                    className="border-t border-slate-100 px-5 pb-5 pt-3 text-sm leading-relaxed text-slate-700 sm:text-base"
                  >
                    {item.answer}
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </section>
    </>
  );
}
