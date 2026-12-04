import type { Metadata } from "next";
import React from "react";
import Link from "next/link";
import {
  AlertOctagon,
  ArrowLeft,
  CheckCircle2,
  Flame,
  PhoneCall,
  QrCode,
  Scale,
  ShieldAlert,
  ShieldCheck,
} from "lucide-react";
import { Navbar } from "@/components/Navbar";
import { Footer } from "@/components/Footer";
import { BRAND_HOTLINE, BRAND_HOTLINE_TEL, SITE_URL } from "@/lib/seo";

export const metadata: Metadata = {
  title: "Cẩm Nang Kiểm Tra Rò Rỉ Gas & Nhận Biết Bình Chính Hãng",
  description:
    "Hướng dẫn 5 bước kiểm tra tem niêm phong QR, cân đủ ký bình gas 12kg/45kg, cách thử xà phòng phát hiện rò rỉ van dây dẫn và xử lý khẩn cấp khi có mùi gas.",
  alternates: {
    canonical: "/an-toan-su-dung-gas",
  },
  openGraph: {
    title: "Cẩm Nang An Toàn Sử Dụng Gas Tại Nhà | PolyGas",
    description:
      "Mọi gia đình cần biết: cách kiểm tra bình gas thật đủ ký, quy tắc xử lý mùi gas an toàn và lịch kiểm định vỏ bình.",
    url: `${SITE_URL}/an-toan-su-dung-gas`,
  },
};

const EMERGENCY_STEPS = [
  {
    step: "1",
    title: "Tuyệt đối KHÔNG bật/tắt công tắc điện hay bật lửa",
    desc: "Không chạm vào ổ cắm, quạt hút mùi, điện thoại hay bất kỳ nguồn phát tia lửa nào trong khu vực bếp.",
  },
  {
    step: "2",
    title: "Khóa chặt van đầu bình gas theo chiều kim đồng hồ",
    desc: "Bình tĩnh xoay núm van trên đầu bình về trạng thái OFF (hoặc bật lẫy ngắt của van chụp).",
  },
  {
    step: "3",
    title: "Mở hết cửa sổ, cửa chính cho khí gas thoát ra ngoài",
    desc: "Khí LPG nặng hơn không khí nên thường tích tụ sát sàn bếp; dùng bìa các-tông quạt nhẹ đẩy khí ra ngoài.",
  },
  {
    step: "4",
    title: "Ra khỏi khu vực kín và gọi kỹ thuật viên PolyGas",
    desc: `Khi đã đứng ở nơi thoáng khí, gọi hotline ${BRAND_HOTLINE} để kỹ thuật viên mang thiết bị dò khí tới xử lý miễn phí.`,
  },
];

export default function GasSafetyGuidePage() {
  const howToJsonLd = {
    "@context": "https://schema.org",
    "@type": "HowTo",
    name: "Cách kiểm tra bình gas chính hãng đủ ký và thử kín an toàn tại nhà",
    description:
      "Quy trình 4 bước giúp hộ gia đình tự kiểm chứng tem QR, trọng lượng vỏ + ruột và độ kín van trước khi sử dụng bình gas mới.",
    step: [
      {
        "@type": "HowToStep",
        name: "Kiểm tra màng co niêm phong & tem QR",
        text: "Đảm bảo màng co bọc van còn nguyên vẹn chưa bị cắt rách, quét mã QR để đối chiếu trạm chiết.",
      },
      {
        "@type": "HowToStep",
        name: "Cân đối chứng vỏ bình + ruột gas",
        text: "Đọc trọng lượng vỏ (Tare Weight) khắc trên tay xách bình cộng với 12kg hoặc 45kg ruột để đối chiếu trên cân điện tử.",
      },
      {
        "@type": "HowToStep",
        name: "Kiểm tra dây dẫn và cổ dê siết van",
        text: "Dùng bọt nước xà phòng quét quanh đầu van và khớp nối ống dẫn để đảm bảo không sủi bọt khí.",
      },
      {
        "@type": "HowToStep",
        name: "Bật bếp quan sát ngọn lửa xanh",
        text: "Ngọn lửa cháy đều, màu xanh dương tinh khiết không bốc muội đỏ chứng tỏ áp suất và chất lượng gas chuẩn.",
      },
    ],
  };

  return (
    <div className="flex min-h-dvh flex-col bg-[#f8fafc]">
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(howToJsonLd) }}
      />
      <Navbar />

      <main id="main-content" className="flex-1">
        <section className="bg-[#0f172a] py-14 text-white sm:py-18">
          <div className="mx-auto max-w-5xl px-4 sm:px-6 lg:px-8">
            <Link
              href="/"
              className="inline-flex items-center gap-2 text-sm font-semibold text-slate-300 hover:text-white"
            >
              <ArrowLeft className="h-4 w-4" aria-hidden="true" />
              Quay lại trang chủ &amp; Đặt gas
            </Link>

            <div className="mt-6 inline-flex items-center gap-2 rounded-full border border-emerald-400/40 bg-emerald-950 px-3.5 py-1 text-xs font-bold uppercase tracking-wider text-emerald-200">
              <ShieldCheck className="h-4 w-4" aria-hidden="true" />
              Tiêu chuẩn an toàn PolyGas TCVN
            </div>

            <h1 className="mt-4 max-w-3xl text-3xl font-extrabold leading-tight sm:text-5xl">
              Cẩm nang kiểm tra bình gas chính hãng &amp; xử lý rò rỉ an toàn tại
              nhà
            </h1>
            <p className="mt-4 max-w-2xl text-base leading-relaxed text-slate-200 sm:text-lg">
              Trang bị kiến thức kiểm định thực tế giúp gia đình và bếp ăn chủ
              động phòng ngừa 100% rủi ro gas giả, cân thiếu ký hay hở van dây
              dẫn.
            </p>
          </div>
        </section>

        <section className="py-14 sm:py-16">
          <div className="mx-auto max-w-5xl space-y-10 px-4 sm:px-6 lg:px-8">
            <article className="rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
              <h2 className="text-2xl font-extrabold text-[#0f172a]">
                3 Dấu hiệu nhận biết bình gas chính hãng đủ ký trước khi trả tiền
              </h2>

              <div className="mt-6 grid gap-5 md:grid-cols-3">
                <div className="rounded-2xl border border-slate-200 bg-[#f8fafc] p-5">
                  <QrCode className="h-6 w-6 text-[#0369a1]" aria-hidden="true" />
                  <h3 className="mt-3 text-base font-bold text-[#0f172a]">
                    1. Tem chống giả &amp; Màng co nguyên seal
                  </h3>
                  <p className="mt-2 text-sm leading-relaxed text-slate-600">
                    Màng co nhiệt ôm khít cổ van bình, không có vết hơ nóng lại
                    hoặc vết cắt. Tem QR cho phép kiểm tra ngày xuất kho.
                  </p>
                </div>

                <div className="rounded-2xl border border-slate-200 bg-[#f8fafc] p-5">
                  <Scale className="h-6 w-6 text-[#047857]" aria-hidden="true" />
                  <h3 className="mt-3 text-base font-bold text-[#0f172a]">
                    2. Công thức cân đối chứng = Vỏ + Ruột
                  </h3>
                  <p className="mt-2 text-sm leading-relaxed text-slate-600">
                    Mỗi vỏ bình đều khắc trọng lượng vỏ (ví dụ 13.2 kg) trên tay
                    xách. Khi đặt lên cân, bình 12kg chuẩn phải đạt 13.2 + 12.0 =
                    25.2 kg.
                  </p>
                </div>

                <div className="rounded-2xl border border-slate-200 bg-[#f8fafc] p-5">
                  <ShieldAlert
                    className="h-6 w-6 text-[#c2410c]"
                    aria-hidden="true"
                  />
                  <h3 className="mt-3 text-base font-bold text-[#0f172a]">
                    3. Hạn kiểm định vỏ còn hiệu lực
                  </h3>
                  <p className="mt-2 text-sm leading-relaxed text-slate-600">
                    Thân bình và tai bình dập chìm năm sản xuất cùng hạn kiểm
                    định tiếp theo (thường 5 năm/lần) — tuyệt đối không nhận bình
                    gỉ sét quá hạn.
                  </p>
                </div>
              </div>
            </article>

            <article className="rounded-3xl border-2 border-red-200 bg-white p-6 shadow-sm sm:p-8">
              <div className="flex items-center gap-3 text-[#b91c1c]">
                <AlertOctagon className="h-7 w-7 shrink-0" aria-hidden="true" />
                <h2 className="text-2xl font-extrabold">
                  4 Việc phải làm ngay khi ngửi thấy mùi gas trong bếp
                </h2>
              </div>

              <ol className="mt-6 grid gap-4 sm:grid-cols-2">
                {EMERGENCY_STEPS.map((item) => (
                  <li
                    key={item.step}
                    className="rounded-2xl border border-red-100 bg-[#fef2f2]/70 p-4"
                  >
                    <span className="font-mono text-xs font-extrabold uppercase text-[#b91c1c]">
                      Hành động {item.step}
                    </span>
                    <h3 className="mt-1 text-base font-bold text-[#0f172a]">
                      {item.title}
                    </h3>
                    <p className="mt-1.5 text-sm leading-relaxed text-slate-700">
                      {item.desc}
                    </p>
                  </li>
                ))}
              </ol>

              <div className="mt-6 flex flex-wrap items-center justify-between gap-4 rounded-2xl bg-[#0f172a] p-5 text-white">
                <div className="flex items-start gap-3">
                  <CheckCircle2
                    className="mt-0.5 h-5 w-5 shrink-0 text-emerald-400"
                    aria-hidden="true"
                  />
                  <p className="text-sm text-slate-200">
                    Đội kỹ thuật PolyGas luôn sẵn sàng kiểm tra dây dẫn, van điều
                    áp và bảo dưỡng định kỳ cho khách hàng đặt gas tại hệ thống.
                  </p>
                </div>
                <div className="flex flex-wrap gap-3">
                  <a
                    href={BRAND_HOTLINE_TEL}
                    className="inline-flex min-h-11 items-center gap-2 rounded-xl border border-slate-500 px-4 py-2 text-sm font-bold text-white hover:bg-white/10"
                  >
                    <PhoneCall className="h-4 w-4 text-[#fb923c]" aria-hidden="true" />
                    {BRAND_HOTLINE}
                  </a>
                  <Link
                    href="/#dat-gas"
                    className="inline-flex min-h-11 items-center gap-2 rounded-xl bg-[#c2410c] px-5 py-2 text-sm font-bold text-white hover:bg-[#9a3412]"
                  >
                    <Flame className="h-4 w-4" aria-hidden="true" />
                    Đặt gas an toàn ngay
                  </Link>
                </div>
              </div>
            </article>
          </div>
        </section>
      </main>

      <Footer />
    </div>
  );
}
