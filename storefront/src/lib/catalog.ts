import { slugifyCylinder } from "@/lib/format";
import type { ApiResponse, CatalogItem } from "@/lib/types";

export const BACKEND_INTERNAL_URL =
  process.env.BACKEND_INTERNAL_URL ||
  process.env.NEXT_PUBLIC_API_BASE_URL ||
  "http://localhost:8080";

/**
 * Dữ liệu tham khảo khi backend Spring Boot (:8080) chưa khởi động lúc build
 * hoặc tạm mất kết nối. Khi backend hoạt động, storefront luôn đọc trực tiếp kho thật.
 */
export const FALLBACK_CATALOG: CatalogItem[] = [
  {
    inventoryId: "fallback-binh-12kg-xam",
    containerType: "Bình 12kg Xám",
    availableFullQuantity: 100,
    inStock: true,
    defaultMinPrice: 380000,
    customerPrice: null,
    effectivePrice: 380000,
    description:
      "Bình gas dân dụng 12kg vỏ xám tiêu chuẩn, niêm phong van màng co QR, phù hợp bếp gas hộ gia đình.",
    imageUrl: null,
    updatedAt: null,
    isFallback: true,
  },
  {
    inventoryId: "fallback-binh-12kg-do",
    containerType: "Bình 12kg Đỏ",
    availableFullQuantity: 80,
    inStock: true,
    defaultMinPrice: 390000,
    customerPrice: null,
    effectivePrice: 390000,
    description:
      "Bình gas 12kg vỏ đỏ dòng áp suất ổn định, kiểm định vỏ định kỳ, thích hợp gia đình nấu nướng thường xuyên.",
    imageUrl: null,
    updatedAt: null,
    isFallback: true,
  },
  {
    inventoryId: "fallback-binh-45kg-cong-nghiep",
    containerType: "Bình 45kg Công Nghiệp",
    availableFullQuantity: 35,
    inStock: true,
    defaultMinPrice: 1350000,
    customerPrice: null,
    effectivePrice: 1350000,
    description:
      "Bình gas công nghiệp 45kg công suất cao chuyên dụng cho nhà hàng, quán ăn, bếp ăn tập thể.",
    imageUrl: null,
    updatedAt: null,
    isFallback: true,
  },
  {
    inventoryId: "fallback-gas-lon-mini",
    containerType: "Gas Lon Mini",
    availableFullQuantity: 200,
    inStock: true,
    defaultMinPrice: 25000,
    customerPrice: null,
    effectivePrice: 25000,
    description: "Lon gas mini du lịch an toàn van chống nổ, dùng cho bếp lẩu bàn tiệc & dã ngoại.",
    imageUrl: null,
    updatedAt: null,
    isFallback: true,
  },
];

export interface ServerCatalogResult {
  items: CatalogItem[];
  isLive: boolean;
}

export async function fetchServerCatalog(): Promise<ServerCatalogResult> {
  try {
    const res = await fetch(`${BACKEND_INTERNAL_URL}/api/v1/public/catalog`, {
      cache: "no-store",
      signal: AbortSignal.timeout(2500),
      headers: {
        Accept: "application/json",
      },
    });
    if (!res.ok) {
      return { items: FALLBACK_CATALOG, isLive: false };
    }
    const payload = (await res.json()) as ApiResponse<CatalogItem[]>;
    if (payload?.success && Array.isArray(payload.data) && payload.data.length > 0) {
      return {
        items: payload.data.map((item) => ({ ...item, isFallback: false })),
        isLive: true,
      };
    }
    return { items: FALLBACK_CATALOG, isLive: false };
  } catch {
    return { items: FALLBACK_CATALOG, isLive: false };
  }
}

export function findCatalogItemBySlugOrId(
  items: CatalogItem[],
  slugOrId: string
): CatalogItem | undefined {
  const normalized = slugifyCylinder(decodeURIComponent(slugOrId));
  return items.find(
    (item) =>
      item.inventoryId === slugOrId ||
      slugifyCylinder(item.containerType) === normalized
  );
}
