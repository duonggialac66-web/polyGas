export function formatCurrencyVnd(amount: number | null | undefined): string {
  if (amount == null || Number.isNaN(amount)) {
    return "Liên hệ";
  }
  return new Intl.NumberFormat("vi-VN").format(Math.round(amount)) + "đ";
}

export function slugifyCylinder(value: string): string {
  return value
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/đ/g, "d")
    .replace(/Đ/g, "D")
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "");
}

export function formatDateTimeVi(isoOrText: string | null | undefined): string {
  if (!isoOrText) return "";
  const parsed = new Date(isoOrText.replace(" ", "T"));
  if (Number.isNaN(parsed.getTime())) {
    return isoOrText;
  }
  return new Intl.DateTimeFormat("vi-VN", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  }).format(parsed);
}

export type CylinderSegment = "household" | "commercial" | "mini";

export function detectCylinderSegment(name: string): CylinderSegment {
  const lower = name.toLowerCase();
  if (lower.includes("45")) return "commercial";
  if (lower.includes("mini") || lower.includes("lon")) return "mini";
  return "household";
}

export function getCylinderSpecs(name: string) {
  const lower = name.toLowerCase();
  if (lower.includes("45")) {
    return {
      weightLabel: "45 kg gas tinh khiết",
      valveType: "Van công nghiệp 2 chiều / ren chuyên dụng",
      suitableFor: "Nhà hàng, quán phở, bếp ăn tập thể, xưởng sản xuất",
      usageEstimate: "Đáp ứng công suất bếp khò liên tục",
      deliverySla: "20–35 phút (xe chuyên dụng + nâng hạ)",
      accentColor: "#0369a1",
    };
  }
  if (lower.includes("mini") || lower.includes("lon")) {
    return {
      weightLabel: "250 g / lon chuẩn áp suất",
      valveType: "Đầu gài chống nổ RVR an toàn",
      suitableFor: "Bếp du lịch, lẩu nướng bàn tiệc, dã ngoại",
      usageEstimate: "Khoảng 90–120 phút cháy liên tục/lon",
      deliverySla: "15–25 phút (đặt kèm bình lớn hoặc số lượng)",
      accentColor: "#047857",
    };
  }
  if (lower.includes("đỏ") || lower.includes("do")) {
    return {
      weightLabel: "12 kg gas + kiểm định vỏ định kỳ",
      valveType: "Van ngang Shell / Composite phổ thông",
      suitableFor: "Gia đình 3–6 người, căn hộ, quán ăn vừa",
      usageEstimate: "Khoảng 45–60 ngày nấu ăn gia đình",
      deliverySla: "15–30 phút lắp đặt tận bếp",
      accentColor: "#c2410c",
    };
  }
  return {
    weightLabel: "12 kg gas tinh khiết (tổng ~25 kg cả vỏ)",
    valveType: "Van chụp hoặc van ngang tiêu chuẩn",
    suitableFor: "Hộ gia đình 2–5 người, chung cư, phòng trọ",
    usageEstimate: "Khoảng 45–60 ngày nấu ăn hàng ngày",
    deliverySla: "15–30 phút lắp đặt tận bếp",
    accentColor: "#334155",
  };
}
