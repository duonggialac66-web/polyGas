import { ImageResponse } from "next/og";

export const alt =
  "PolyGas — Giao Gas Chính Hãng Tận Nhà Trong 15–30 Phút, Cân Đủ Ký Mới Thanh Toán";
export const size = {
  width: 1200,
  height: 630,
};
export const contentType = "image/png";

export default function OpenGraphImage() {
  return new ImageResponse(
    (
      <div
        style={{
          width: "100%",
          height: "100%",
          display: "flex",
          flexDirection: "column",
          justifyContent: "space-between",
          padding: "56px 64px",
          background: "linear-gradient(135deg, #020617 0%, #0f172a 60%, #1e293b 100%)",
          color: "#ffffff",
          fontFamily: "sans-serif",
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: "18px" }}>
          <div
            style={{
              width: 60,
              height: 60,
              borderRadius: 16,
              background: "#c2410c",
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
            }}
          >
            <svg width="34" height="34" viewBox="0 0 24 24" fill="none">
              <path
                d="M12 2C12 2 6.5 7.7 6.5 13.1C6.5 16.9 9 20.5 12 21.5C15 20.5 17.5 16.9 17.5 13.1C17.5 7.7 12 2 12 2Z"
                fill="#ffffff"
              />
            </svg>
          </div>
          <div style={{ display: "flex", flexDirection: "column" }}>
            <span style={{ fontSize: 34, fontWeight: 800, letterSpacing: -0.5 }}>
              PolyGas
            </span>
            <span style={{ fontSize: 18, color: "#94a3b8" }}>
              HỆ THỐNG GIAO GAS CHÍNH HÃNG & KIỂM ĐỊNH AN TOÀN
            </span>
          </div>
        </div>

        <div style={{ display: "flex", flexDirection: "column", gap: "20px", maxWidth: 940 }}>
          <div
            style={{
              display: "flex",
              alignItems: "center",
              alignSelf: "flex-start",
              padding: "8px 18px",
              borderRadius: 999,
              background: "rgba(16, 185, 129, 0.16)",
              border: "1px solid rgba(52, 211, 153, 0.45)",
              color: "#6ee7b7",
              fontSize: 20,
              fontWeight: 700,
            }}
          >
            ĐẠI LÝ CHÍNH HÃNG • TEM NIÊM PHONG QR • CÂN ĐỐI CHỨNG TẠI CỬA
          </div>
          <div style={{ fontSize: 58, fontWeight: 800, lineHeight: 1.15 }}>
            Giao gas tận bếp 15–30 phút. An tâm tuyệt đối từng lần bật lửa.
          </div>
        </div>

        <div
          style={{
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
            paddingTop: "24px",
            borderTop: "1px solid rgba(148, 163, 184, 0.25)",
            fontSize: 22,
            color: "#e2e8f0",
          }}
        >
          <span>• Bình 12kg Dân Dụng & 45kg Công Nghiệp</span>
          <span>• Thử rò rỉ miễn phí</span>
          <span style={{ color: "#fb923c", fontWeight: 700 }}>• 0đ trả trước — VietQR / Tiền mặt</span>
        </div>
      </div>
    ),
    { ...size }
  );
}
