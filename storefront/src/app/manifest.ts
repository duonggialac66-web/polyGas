import type { MetadataRoute } from "next";
import { SITE_URL } from "@/lib/seo";

export default function manifest(): MetadataRoute.Manifest {
  return {
    name: "PolyGas — Đặt Gas Chính Hãng Giao Nhanh 15–30 Phút",
    short_name: "PolyGas",
    description:
      "Đặt gas gia đình 12kg và công nghiệp 45kg chính hãng. Cân đủ ký tại nhà, kiểm tra rò rỉ miễn phí, thanh toán khi nhận.",
    start_url: "/",
    display: "standalone",
    background_color: "#f8fafc",
    theme_color: "#0f172a",
    lang: "vi",
    icons: [
      {
        src: "/icon",
        sizes: "48x48",
        type: "image/png",
      },
    ],
    scope: SITE_URL,
  };
}
