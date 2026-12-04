import React from "react";
import Link from "next/link";
import {
  Building2,
  CheckCircle2,
  ClipboardCheck,
  Home,
  PhoneCall,
  QrCode,
  Scale,
  ShieldAlert,
  ShieldCheck,
  Truck,
} from "lucide-react";

const SAFETY_STEPS = [
  {
    number: "01",
    title: "Niêm phong màng co & QR truy xuất",
    desc: "Mỗi bình gas xuất kho PolyGas đều nguyên tem màng co đầu van, mã QR kiểm tra trạm chiết và hạn kiểm định dập nổi trên quai bình.",
    icon: QrCode,
  },
  {
    number: "02",
    title: "Cân điện tử kiểm chứng tận nhà",
    desc: "Shipper cân cả bình đầy trước mặt khách hàng (đối chiếu tổng vỏ + ruột gas 12kg hoặc 45kg), chỉ ký nhận khi đúng từng lạng.",
    icon: Scale,
  },
  {
    number: "03",
    title: "Thay gioăng, vệ sinh & thử kín van",
    desc: "Kiểm tra dây dẫn cao su, cổ dê và đầu van điều áp; thử rò rỉ bằng dung dịch chuyên dụng trước khi bàn giao bếp hoạt động.",
    icon: ShieldCheck,
  },
  {
    number: "04",
    title: "Thu hồi vỏ an toàn & lưu hồ sơ",
    desc: "Vỏ bình rỗng được đối soát chuẩn xác trên hệ thống, đảm bảo vỏ thu hồi đi kiểm định áp suất định kỳ theo quy chuẩn TCVN.",
    icon: ClipboardCheck,
  },
  {
    number: "05",
    title: "Bảo hành kỹ thuật & hỗ trợ 24/7",
    desc: "Nếu có mùi gas lạ hoặc ngọn lửa đỏ bất thường, tổng đài 1900 6868 điều kỹ thuật viên tới kiểm tra miễn phí trong vòng 20 phút.",
    icon: PhoneCall,
  },
];

export function SafetyGuaranteeSection() {
  return (
    <>
      <section
        id="an-toan"
        aria-labelledby="safety-heading"
        className="border-t border-slate-200 bg-white py-16 sm:py-20"
      >
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="flex flex-col justify-between gap-6 md:flex-row md:items-end">
            <div className="max-w-2xl space-y-3">
              <span className="inline-flex items-center gap-1.5 rounded-full bg-[#ecfdf5] px-3 py-1 text-xs font-bold uppercase tracking-wider text-[#065f46]">
                <ShieldCheck className="h-4 w-4" aria-hidden="true" />
                Quy trình kiểm chứng an toàn 5 bước
              </span>
              <h2
                id="safety-heading"
                className="text-2xl font-extrabold tracking-tight text-[#0f172a] sm:text-4xl"
              >
                Vì sao hơn 12.000 căn bếp tin chọn đặt gas tại PolyGas?
              </h2>
              <p className="text-base leading-relaxed text-slate-600">
                Gas là nhiên liệu nhạy cảm. Thay vì lời hứa chung chung, PolyGas
                chuẩn hóa thành 5 bước kiểm tra hữu hình mà bạn trực tiếp giám
                sát ngay tại bếp nhà mình.
              </p>
            </div>
            <Link
              href="/an-toan-su-dung-gas"
              className="inline-flex min-h-11 shrink-0 items-center justify-center gap-2 rounded-xl border border-slate-300 bg-slate-50 px-4 py-2.5 text-sm font-bold text-[#0f172a] transition-colors hover:bg-slate-100"
            >
              <ShieldAlert className="h-4 w-4 text-[#c2410c]" aria-hidden="true" />
              <span>Đọc cẩm nang phòng tránh rò rỉ gas</span>
            </Link>
          </div>

          <div className="mt-10 grid gap-5 sm:grid-cols-2 lg:grid-cols-5">
            {SAFETY_STEPS.map((step) => {
              const Icon = step.icon;
              return (
                <article
                  key={step.number}
                  className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-[#f8fafc] p-5 transition-colors hover:border-slate-300"
                >
                  <div>
                    <div className="flex items-center justify-between">
                      <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#0f172a] text-white">
                        <Icon className="h-5 w-5" aria-hidden="true" />
                      </div>
                      <span className="font-mono text-sm font-bold text-[#c2410c]">
                        Bước {step.number}
                      </span>
                    </div>
                    <h3 className="mt-4 text-base font-bold leading-snug text-[#0f172a]">
                      {step.title}
                    </h3>
                    <p className="mt-2 text-sm leading-relaxed text-slate-600">
                      {step.desc}
                    </p>
                  </div>
                </article>
              );
            })}
          </div>
        </div>
      </section>

      <section
        id="khach-hang-si"
        aria-labelledby="segment-heading"
        className="border-t border-slate-200 bg-[#f8fafc] py-16 sm:py-20"
      >
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="mx-auto max-w-2xl text-center">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-[#f0f9ff] px-3 py-1 text-xs font-bold uppercase tracking-wider text-[#0369a1]">
              <Truck className="h-4 w-4" aria-hidden="true" />
              Giải pháp theo từng nhu cầu sử dụng
            </span>
            <h2
              id="segment-heading"
              className="mt-3 text-2xl font-extrabold tracking-tight text-[#0f172a] sm:text-4xl"
            >
              Phục vụ tối ưu cho cả Hộ Gia Đình &amp; Quán Ăn Công Nghiệp
            </h2>
            <p className="mt-3 text-base text-slate-600">
              Hệ thống PolyGas tự động ghi nhận phân nhóm Lẻ (LE) hoặc Sỉ (SI)
              ngay trên tài khoản để áp đúng bảng giá và chu kỳ giao nhắc lịch.
            </p>
          </div>

          <div className="mt-10 grid gap-6 lg:grid-cols-2">
            <article className="flex flex-col justify-between rounded-3xl border border-slate-200 bg-white p-7 shadow-sm sm:p-8">
              <div>
                <div className="flex items-center gap-3">
                  <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-[#fff7ed] text-[#c2410c]">
                    <Home className="h-6 w-6" aria-hidden="true" />
                  </div>
                  <div>
                    <span className="font-mono text-xs font-bold uppercase text-[#c2410c]">
                      Nhóm Lẻ • Hộ gia đình
                    </span>
                    <h3 className="text-xl font-extrabold text-[#0f172a]">
                      Đổi gas 12kg Xám / Đỏ &amp; Gas Mini tại nhà
                    </h3>
                  </div>
                </div>
                <ul className="mt-6 space-y-3 text-sm text-slate-700 sm:text-base">
                  {[
                    "Đặt nhanh không cần gọi lặp lại địa chỉ nhờ lưu hồ sơ khách hàng",
                    "Giao lắp tận tầng chung cư / hẻm nhỏ chỉ trong 15–30 phút",
                    "Miễn phí kiểm tra dây dẫn, vệ sinh bếp & thay gioăng cao su",
                    "Thanh toán tiền mặt hoặc quét VietQR trực tiếp sau khi kiểm tra đủ ký",
                  ].map((point) => (
                    <li key={point} className="flex items-start gap-2.5">
                      <CheckCircle2
                        className="mt-0.5 h-5 w-5 shrink-0 text-[#047857]"
                        aria-hidden="true"
                      />
                      <span>{point}</span>
                    </li>
                  ))}
                </ul>
              </div>
              <div className="mt-7 pt-5 border-t border-slate-100">
                <a
                  href="#dat-gas"
                  className="inline-flex min-h-11 items-center justify-center rounded-xl bg-[#0f172a] px-5 py-2.5 text-sm font-bold text-white transition-colors hover:bg-slate-800"
                >
                  Đặt gas Hộ gia đình ngay
                </a>
              </div>
            </article>

            <article className="flex flex-col justify-between rounded-3xl border-2 border-[#0369a1]/30 bg-white p-7 shadow-sm sm:p-8">
              <div>
                <div className="flex items-center gap-3">
                  <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-[#f0f9ff] text-[#0369a1]">
                    <Building2 className="h-6 w-6" aria-hidden="true" />
                  </div>
                  <div>
                    <span className="font-mono text-xs font-bold uppercase text-[#0369a1]">
                      Nhóm Sỉ • Quán ăn &amp; Nhà hàng
                    </span>
                    <h3 className="text-xl font-extrabold text-[#0f172a]">
                      Bình 45kg Công Nghiệp &amp; Giá Sỉ Định Kỳ
                    </h3>
                  </div>
                </div>
                <ul className="mt-6 space-y-3 text-sm text-slate-700 sm:text-base">
                  {[
                    "Áp dụng bảng giá sỉ riêng tự động hiển thị ngay khi đăng nhập",
                    "Ưu tiên điều phối xe giao bù bình dự phòng — không đứt bữa giờ cao điểm",
                    "Theo dõi lịch sử toàn bộ đơn hàng, sản lượng tiêu thụ & đối soát vỏ bình",
                    "Hỗ trợ ký hợp đồng định kỳ và xuất chứng từ bàn giao minh bạch",
                  ].map((point) => (
                    <li key={point} className="flex items-start gap-2.5">
                      <CheckCircle2
                        className="mt-0.5 h-5 w-5 shrink-0 text-[#0369a1]"
                        aria-hidden="true"
                      />
                      <span>{point}</span>
                    </li>
                  ))}
                </ul>
              </div>
              <div className="mt-7 pt-5 border-t border-slate-100 flex flex-wrap items-center gap-3">
                <a
                  href="#dat-gas"
                  className="inline-flex min-h-11 items-center justify-center rounded-xl bg-[#0369a1] px-5 py-2.5 text-sm font-bold text-white transition-colors hover:bg-sky-800"
                >
                  Đăng ký / Đặt đơn Giá Sỉ
                </a>
                <span className="text-xs font-medium text-slate-600">
                  Chọn loại &ldquo;Quán ăn / Nhà hàng (Sỉ)&rdquo; ngay trong form đặt
                </span>
              </div>
            </article>
          </div>
        </div>
      </section>
    </>
  );
}
