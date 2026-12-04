export const SITE_URL =
  process.env.NEXT_PUBLIC_SITE_URL || "http://localhost:3000";

export const SITE_NAME = "PolyGas";
export const BRAND_LEGAL_NAME = "Hệ thống Giao Gas Chính Hãng PolyGas";
export const BRAND_HOTLINE = "1900 6868";
export const BRAND_HOTLINE_TEL = "tel:19006868";
export const STAFF_CONSOLE_URL =
  process.env.NEXT_PUBLIC_STAFF_CONSOLE_URL || "http://localhost:5173/login";

export const FAQ_ITEMS = [
  {
    question: "Đặt gas online tại PolyGas bao lâu thì giao đến tận bếp?",
    answer:
      "Sau khi bạn xác nhận đơn hàng, hệ thống tự động điều phối nhân viên kho gần khu vực của bạn nhất. Thời gian giao và lắp đặt hoàn chỉnh trung bình từ 15 đến 30 phút (hỗ trợ cả ngoài giờ trưa và tối muộn).",
  },
  {
    question: "Làm sao biết bình gas đủ ký và chưa bị sang chiết giả?",
    answer:
      "100% bình gas PolyGas còn nguyên màng co niêm phong van, tem QR truy xuất nguồn gốc và tem kiểm định định kỳ của vỏ bình. Nhân viên giao hàng mang theo cân kiểm tra đối chứng ngay tại cửa trước khi lắp và xuất phiếu giao hàng.",
  },
  {
    question: "Tôi cần thanh toán trước qua mạng hay thanh toán khi nhận hàng?",
    answer:
      "Bạn không phải trả trước bất kỳ khoản nào khi đặt trên website. Sau khi nhân viên lắp bình vào bếp, kiểm tra rò rỉ van và dây dẫn an toàn xong xuôi, bạn mới thanh toán tiền mặt hoặc quét mã VietQR trực tiếp với shipper.",
  },
  {
    question: "Giá trên website là giá cố định hay khách quen có giá riêng?",
    answer:
      "Giá hiển thị công khai khi chưa đăng nhập là giá tham khảo bán lẻ theo từng dòng bình. Khi đăng nhập bằng tài khoản Khách Hàng (hộ gia đình thân thiết hoặc quán ăn/nhà hàng dùng giá sỉ), hệ thống tự động hiển thị bảng giá ưu đãi riêng của bạn.",
  },
  {
    question: "Nhà tôi dùng bếp đôi, chưa có vỏ bình cũ có đặt được không?",
    answer:
      "Hoàn toàn được. Bạn chỉ cần ghi chú trong đơn hàng là chưa có vỏ bình đổi, tổng đài hoặc nhân viên giao hàng sẽ mang theo vỏ bình đạt chuẩn kiểm định và hỗ trợ tư vấn dây dẫn, van điều áp đồng bộ an toàn.",
  },
  {
    question: "Quán ăn, nhà hàng đặt bình 45kg hoặc đặt định kỳ có lợi ích gì?",
    answer:
      "Khách hàng doanh nghiệp/quán ăn (nhóm Sỉ) được áp dụng bảng giá sỉ riêng theo tài khoản, ưu tiên giao bù bình dự phòng không để bếp đứt lửa giờ cao điểm, có lịch sử đơn hàng và tổng hợp chi phí rõ ràng.",
  },
] as const;

export function buildOrganizationJsonLd() {
  return {
    "@context": "https://schema.org",
    "@graph": [
      {
        "@type": "Organization",
        "@id": `${SITE_URL}/#organization`,
        name: BRAND_LEGAL_NAME,
        alternateName: SITE_NAME,
        url: SITE_URL,
        telephone: BRAND_HOTLINE,
        sameAs: [],
      },
      {
        "@type": "LocalBusiness",
        "@id": `${SITE_URL}/#localbusiness`,
        name: "PolyGas — Giao Gas Chính Hãng Tận Nhà 15–30 Phút",
        url: SITE_URL,
        telephone: BRAND_HOTLINE,
        priceRange: "25.000đ - 1.500.000đ",
        areaServed: {
          "@type": "Country",
          name: "Việt Nam",
        },
        openingHoursSpecification: [
          {
            "@type": "OpeningHoursSpecification",
            dayOfWeek: [
              "Monday",
              "Tuesday",
              "Wednesday",
              "Thursday",
              "Friday",
              "Saturday",
              "Sunday",
            ],
            opens: "06:00",
            closes: "22:30",
          },
        ],
        parentOrganization: {
          "@id": `${SITE_URL}/#organization`,
        },
      },
      {
        "@type": "FAQPage",
        "@id": `${SITE_URL}/#faq`,
        mainEntity: FAQ_ITEMS.map((item) => ({
          "@type": "Question",
          name: item.question,
          acceptedAnswer: {
            "@type": "Answer",
            text: item.answer,
          },
        })),
      },
    ],
  };
}
