import type { Metadata, Viewport } from "next";
import { Be_Vietnam_Pro, JetBrains_Mono } from "next/font/google";
import { buildOrganizationJsonLd, SITE_NAME, SITE_URL } from "@/lib/seo";
import "./globals.css";

const beVietnamPro = Be_Vietnam_Pro({
  variable: "--font-be-vietnam",
  subsets: ["vietnamese", "latin"],
  weight: ["400", "500", "600", "700", "800"],
  display: "swap",
});

const jetbrainsMono = JetBrains_Mono({
  variable: "--font-jetbrains-mono",
  subsets: ["vietnamese", "latin"],
  weight: ["500", "600", "700"],
  display: "swap",
});

export const viewport: Viewport = {
  themeColor: "#0f172a",
  width: "device-width",
  initialScale: 1,
};

export const metadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  title: {
    default: "PolyGas — Đặt Gas Chính Hãng Online | Giao Nhanh 15–30 Phút, Cân Đủ Ký",
    template: "%s | PolyGas",
  },
  description:
    "Đặt đổi bình gas 12kg gia đình, gas 45kg công nghiệp và gas mini chính hãng PolyGas. Giao lắp tận bếp 15–30 phút, cân đủ ký tại cửa, kiểm tra rò rỉ an toàn, 0đ trả trước.",
  keywords: [
    "đặt gas online",
    "đổi gas tận nhà",
    "giao gas nhanh 15 phút",
    "bình gas 12kg chính hãng",
    "bình gas 45kg nhà hàng",
    "giá gas hôm nay",
    "PolyGas",
    "gas an toàn",
  ],
  applicationName: SITE_NAME,
  authors: [{ name: "PolyGas" }],
  category: "home services",
  alternates: {
    canonical: "/",
  },
  robots: {
    index: true,
    follow: true,
    googleBot: {
      index: true,
      follow: true,
      "max-snippet": -1,
      "max-image-preview": "large",
      "max-video-preview": -1,
    },
  },
  openGraph: {
    type: "website",
    locale: "vi_VN",
    url: SITE_URL,
    siteName: SITE_NAME,
    title: "PolyGas — Giao Gas Chính Hãng 15–30 Phút, Cân Đủ Ký Mới Thanh Toán",
    description:
      "Minh bạch tem niêm phong QR, cân đối chứng tận nhà, thử kín rò rỉ miễn phí. Thanh toán tiền mặt hoặc VietQR sau khi lắp đặt xong.",
  },
  twitter: {
    card: "summary_large_image",
    title: "PolyGas — Đặt Gas Chính Hãng Tận Bếp Trong 15–30 Phút",
    description:
      "Cân đủ ký tại cửa, kiểm tra rò rỉ van & dây dẫn miễn phí, 0đ thanh toán trước.",
  },
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  const jsonLd = buildOrganizationJsonLd();

  return (
    <html
      lang="vi"
      className={`${beVietnamPro.variable} ${jetbrainsMono.variable} h-full antialiased`}
    >
      <body className="min-h-full flex flex-col bg-[#f8fafc] text-[#0f172a] selection:bg-[#fff7ed] selection:text-[#9a3412]">
        <a
          href="#main-content"
          className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 focus:rounded-lg focus:bg-[#0f172a] focus:px-4 focus:py-2.5 focus:text-sm focus:font-semibold focus:text-white focus:shadow-lg"
        >
          Chuyển thẳng tới nội dung chính
        </a>
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{ __html: JSON.stringify(jsonLd) }}
        />
        {children}
      </body>
    </html>
  );
}
