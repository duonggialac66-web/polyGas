export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
}

export interface CatalogItem {
  inventoryId: string;
  containerType: string;
  availableFullQuantity: number;
  inStock: boolean;
  defaultMinPrice: number;
  customerPrice: number | null;
  effectivePrice: number;
  description: string | null;
  imageUrl: string | null;
  updatedAt: string | null;
  isFallback?: boolean;
}

export interface CustomerProfile {
  id: string;
  name: string;
  phone: string;
  address: string;
  latitude?: number | null;
  longitude?: number | null;
  customerTier: "LE" | "SI" | string;
  owedEmptyQty?: number;
  avgRefillDays?: number;
  notes?: string | null;
}

export interface AuthSession {
  token: string;
  username: string;
  name: string;
  role: string;
  phone?: string;
  address?: string;
  customerTier?: string;
  expiresIn?: number;
}

export interface LoginPayload {
  username: string;
  password: string;
}

export interface LoginResponseData {
  userId: string;
  token: string;
  username: string;
  name: string;
  role: string;
  permissions?: string[];
  expiresIn: number;
}

export interface CustomerRegisterPayload {
  username: string;
  password: string;
  name: string;
  phone: string;
  address: string;
  latitude?: number | null;
  longitude?: number | null;
  customerTier: "LE" | "SI";
  notes?: string;
}

export interface CustomerRegisterResponseData {
  token: string;
  expiresIn: number;
  user: {
    id: string;
    username: string;
    name: string;
    role: string;
    phone?: string;
  };
  customer: CustomerProfile;
}

export interface CustomerOrderItemPayload {
  inventoryId: string;
  quantity: number;
}

export interface CustomerOrderPayload {
  deliveryAddress: string;
  latitude?: number | null;
  longitude?: number | null;
  notes?: string;
  items: CustomerOrderItemPayload[];
}

export interface CustomerOrderItemResponse {
  id: string;
  inventoryId: string;
  containerType: string;
  quantity: number;
  unitPrice: number;
  subtotal: number;
}

export interface CustomerOrderResponse {
  id: string;
  orderCode: string;
  customerId?: string;
  customerName?: string;
  customerPhone?: string;
  customerTier?: string;
  deliveryAddress: string;
  latitude?: number | null;
  longitude?: number | null;
  notes?: string | null;
  status: string;
  statusLabel: string;
  totalAmount: number;
  assignedDriverId?: string | null;
  assignedDriverName?: string | null;
  cancelReason?: string | null;
  createdAt: string;
  updatedAt?: string;
  items: CustomerOrderItemResponse[];
}
