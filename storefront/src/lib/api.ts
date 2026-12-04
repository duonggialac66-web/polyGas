import type {
  ApiResponse,
  AuthSession,
  CatalogItem,
  CustomerOrderPayload,
  CustomerOrderResponse,
  CustomerRegisterPayload,
  CustomerRegisterResponseData,
  LoginPayload,
  LoginResponseData,
} from "@/lib/types";

export const PUBLIC_API_BASE_URL =
  process.env.NEXT_PUBLIC_API_BASE_URL || "http://localhost:8080";

const SESSION_STORAGE_KEY = "polygas_storefront_session_v1";

export function loadStoredSession(): AuthSession | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = window.localStorage.getItem(SESSION_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as AuthSession;
    if (!parsed?.token) return null;
    return parsed;
  } catch {
    return null;
  }
}

export function saveStoredSession(session: AuthSession | null): void {
  if (typeof window === "undefined") return;
  try {
    if (!session) {
      window.localStorage.removeItem(SESSION_STORAGE_KEY);
    } else {
      window.localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(session));
    }
  } catch {
    // Ignore storage quota errors in restricted browsing modes
  }
}

async function parseJsonSafe<T>(response: Response): Promise<T | null> {
  const text = await response.text();
  if (!text) return null;
  try {
    return JSON.parse(text) as T;
  } catch {
    return null;
  }
}

function buildErrorMessage(
  response: Response,
  payload: { message?: string; errors?: Record<string, string> } | null,
  fallback: string
): string {
  if (payload?.errors && typeof payload.errors === "object") {
    const firstFieldError = Object.values(payload.errors)[0];
    if (firstFieldError) return firstFieldError;
  }
  if (payload?.message) return payload.message;
  if (response.status === 401) {
    return "Phiên đăng nhập đã hết hạn hoặc thông tin chưa chính xác.";
  }
  if (response.status === 403) {
    return "Tài khoản hiện tại không có quyền đặt đơn khách hàng. Vui lòng dùng tài khoản Khách Hàng.";
  }
  return fallback;
}

export async function fetchPublicCatalogClient(
  token?: string | null,
  keyword?: string
): Promise<CatalogItem[]> {
  const url = new URL(`${PUBLIC_API_BASE_URL}/api/v1/public/catalog`);
  if (keyword && keyword.trim()) {
    url.searchParams.set("keyword", keyword.trim());
  }
  const headers: Record<string, string> = {
    Accept: "application/json",
  };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(url.toString(), {
    method: "GET",
    headers,
    cache: "no-store",
  });
  const payload = await parseJsonSafe<ApiResponse<CatalogItem[]>>(response);
  if (!response.ok || !payload?.success) {
    throw new Error(
      buildErrorMessage(response, payload, "Không thể tải bảng giá gas từ máy chủ.")
    );
  }
  return (payload.data || []).map((item) => ({ ...item, isFallback: false }));
}

export async function loginCustomerClient(
  credentials: LoginPayload
): Promise<AuthSession> {
  const response = await fetch(`${PUBLIC_API_BASE_URL}/api/v1/auth/login`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Accept: "application/json",
    },
    body: JSON.stringify(credentials),
  });
  const payload = await parseJsonSafe<ApiResponse<LoginResponseData>>(response);
  if (!response.ok || !payload?.success || !payload.data?.token) {
    throw new Error(
      buildErrorMessage(
        response,
        payload,
        "Đăng nhập thất bại. Vui lòng kiểm tra lại tên đăng nhập và mật khẩu."
      )
    );
  }
  return {
    token: payload.data.token,
    username: payload.data.username,
    name: payload.data.name,
    role: payload.data.role,
    expiresIn: payload.data.expiresIn,
  };
}

export async function registerCustomerClient(
  body: CustomerRegisterPayload
): Promise<AuthSession> {
  const response = await fetch(
    `${PUBLIC_API_BASE_URL}/api/v1/auth/register-customer`,
    {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
      },
      body: JSON.stringify(body),
    }
  );
  const payload =
    await parseJsonSafe<ApiResponse<CustomerRegisterResponseData>>(response);
  if (!response.ok || !payload?.success || !payload.data?.token) {
    throw new Error(
      buildErrorMessage(
        response,
        payload,
        "Không thể đăng ký tài khoản khách hàng. Vui lòng kiểm tra thông tin nhập."
      )
    );
  }
  return {
    token: payload.data.token,
    username: payload.data.user.username,
    name: payload.data.customer?.name || payload.data.user.name,
    role: payload.data.user.role,
    phone: payload.data.customer?.phone || payload.data.user.phone,
    address: payload.data.customer?.address,
    customerTier: payload.data.customer?.customerTier,
    expiresIn: payload.data.expiresIn,
  };
}

export async function createCustomerOrderClient(
  token: string,
  order: CustomerOrderPayload
): Promise<CustomerOrderResponse> {
  const response = await fetch(`${PUBLIC_API_BASE_URL}/api/v1/customer-orders`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Accept: "application/json",
      Authorization: `Bearer ${token}`,
    },
    body: JSON.stringify(order),
  });
  const payload = await parseJsonSafe<ApiResponse<CustomerOrderResponse>>(response);
  if (!response.ok || !payload?.success || !payload.data) {
    throw new Error(
      buildErrorMessage(
        response,
        payload,
        "Không thể gửi đơn đặt gas. Vui lòng kiểm tra kết nối và số lượng tồn kho."
      )
    );
  }
  return payload.data;
}

export async function fetchMyOrdersClient(
  token: string
): Promise<CustomerOrderResponse[]> {
  const response = await fetch(
    `${PUBLIC_API_BASE_URL}/api/v1/customer-orders/my-orders`,
    {
      method: "GET",
      headers: {
        Accept: "application/json",
        Authorization: `Bearer ${token}`,
      },
      cache: "no-store",
    }
  );
  const payload =
    await parseJsonSafe<ApiResponse<CustomerOrderResponse[]>>(response);
  if (!response.ok || !payload?.success) {
    throw new Error(
      buildErrorMessage(response, payload, "Không tải được lịch sử đơn hàng của bạn.")
    );
  }
  return payload.data || [];
}

export async function cancelMyOrderClient(
  token: string,
  orderId: string,
  cancelReason: string
): Promise<CustomerOrderResponse> {
  const response = await fetch(
    `${PUBLIC_API_BASE_URL}/api/v1/customer-orders/${encodeURIComponent(orderId)}/status`,
    {
      method: "PATCH",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
        Authorization: `Bearer ${token}`,
      },
      body: JSON.stringify({
        status: "CANCELLED",
        cancelReason,
      }),
    }
  );
  const payload = await parseJsonSafe<ApiResponse<CustomerOrderResponse>>(response);
  if (!response.ok || !payload?.success || !payload.data) {
    throw new Error(
      buildErrorMessage(response, payload, "Không thể hủy đơn hàng này.")
    );
  }
  return payload.data;
}
