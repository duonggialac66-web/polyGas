"use client";

import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import Link from "next/link";
import {
  AlertCircle,
  BadgeCheck,
  CheckCircle2,
  Eye,
  EyeOff,
  Flame,
  Info,
  Loader2,
  LocateFixed,
  LogOut,
  Minus,
  Package,
  Plus,
  RefreshCw,
  Search,
  ShieldCheck,
  ShoppingCart,
  Trash2,
  UserCheck,
  Wallet,
} from "lucide-react";
import {
  createCustomerOrderClient,
  fetchMyOrdersClient,
  fetchPublicCatalogClient,
  loginCustomerClient,
  PUBLIC_API_BASE_URL,
  registerCustomerClient,
  saveStoredSession,
  loadStoredSession,
} from "@/lib/api";
import {
  detectCylinderSegment,
  formatCurrencyVnd,
  getCylinderSpecs,
  slugifyCylinder,
  type CylinderSegment,
} from "@/lib/format";
import { CylinderIllustration } from "@/components/CylinderGraphic";
import { CustomerOrdersPanel } from "@/components/CustomerOrdersPanel";
import type {
  AuthSession,
  CatalogItem,
  CustomerOrderResponse,
} from "@/lib/types";

interface StorefrontWorkspaceProps {
  initialItems: CatalogItem[];
  initialIsLive: boolean;
}

type SegmentFilter = "all" | CylinderSegment;
type GuestAuthMode = "register" | "login";

const SEGMENT_FILTERS: { id: SegmentFilter; label: string }[] = [
  { id: "all", label: "Tất cả sản phẩm" },
  { id: "household", label: "Gia đình 12kg" },
  { id: "commercial", label: "Nhà hàng 45kg" },
  { id: "mini", label: "Gas Mini du lịch" },
];

const PHONE_REGEX = /^0[35789][0-9]{8}$/;

export function StorefrontWorkspace({
  initialItems,
  initialIsLive,
}: StorefrontWorkspaceProps) {
  const [catalog, setCatalog] = useState<CatalogItem[]>(initialItems);
  const [isLive, setIsLive] = useState<boolean>(initialIsLive);
  const [syncingCatalog, setSyncingCatalog] = useState<boolean>(false);

  const [segmentFilter, setSegmentFilter] = useState<SegmentFilter>("all");
  const [searchKeyword, setSearchKeyword] = useState<string>("");

  const [cart, setCart] = useState<Record<string, number>>(() => {
    const firstInStock = initialItems.find((item) => item.inStock);
    return firstInStock ? { [firstInStock.inventoryId]: 1 } : {};
  });
  const [liveStatusMessage, setLiveStatusMessage] = useState<string>("");

  const [session, setSession] = useState<AuthSession | null>(null);
  const [authMode, setAuthMode] = useState<GuestAuthMode>("register");

  const [myOrders, setMyOrders] = useState<CustomerOrderResponse[]>([]);
  const [loadingOrders, setLoadingOrders] = useState<boolean>(false);
  const [ordersError, setOrdersError] = useState<string | null>(null);

  // Guest registration / delivery form fields
  const [regName, setRegName] = useState("");
  const [regPhone, setRegPhone] = useState("");
  const [regTier, setRegTier] = useState<"LE" | "SI">("LE");
  const [regUsername, setRegUsername] = useState("");
  const [regPassword, setRegPassword] = useState("");
  const [showRegPassword, setShowRegPassword] = useState(false);

  // Shared delivery & order fields
  const [deliveryAddress, setDeliveryAddress] = useState("");
  const [latitude, setLatitude] = useState<number | null>(null);
  const [longitude, setLongitude] = useState<number | null>(null);
  const [gpsNotice, setGpsNotice] = useState<string | null>(null);
  const [orderNotes, setOrderNotes] = useState("");

  // Login form fields
  const [loginUsername, setLoginUsername] = useState("");
  const [loginPassword, setLoginPassword] = useState("");
  const [showLoginPassword, setShowLoginPassword] = useState(false);

  // Submission states & field errors
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState<boolean>(false);
  const [createdOrder, setCreatedOrder] =
    useState<CustomerOrderResponse | null>(null);

  const orderSectionRef = useRef<HTMLElement | null>(null);
  const errorSummaryRef = useRef<HTMLDivElement | null>(null);

  const refreshLiveCatalog = useCallback(async (token?: string | null) => {
    setSyncingCatalog(true);
    try {
      const liveItems = await fetchPublicCatalogClient(token);
      if (liveItems.length > 0) {
        setCatalog(liveItems);
        setIsLive(true);
        setCart((prev) => {
          const next: Record<string, number> = {};
          for (const [key, qty] of Object.entries(prev)) {
            if (qty <= 0) continue;
            const exact = liveItems.find((i) => i.inventoryId === key);
            if (exact) {
              next[exact.inventoryId] = qty;
            } else {
              // Remap fallback id to real backend UUID by slug
              const fallbackItem = initialItems.find((i) => i.inventoryId === key);
              const matched = fallbackItem
                ? liveItems.find(
                    (i) =>
                      slugifyCylinder(i.containerType) ===
                      slugifyCylinder(fallbackItem.containerType)
                  )
                : null;
              if (matched) {
                next[matched.inventoryId] = qty;
              }
            }
          }
          if (Object.keys(next).length === 0) {
            const firstAvail = liveItems.find((i) => i.inStock);
            if (firstAvail) next[firstAvail.inventoryId] = 1;
          }
          return next;
        });
      }
      return liveItems;
    } catch {
      setIsLive(false);
      return null;
    } finally {
      setSyncingCatalog(false);
    }
  }, [initialItems]);

  const loadOrders = useCallback(async (activeSession: AuthSession | null) => {
    if (!activeSession?.token) {
      setMyOrders([]);
      return;
    }
    setLoadingOrders(true);
    setOrdersError(null);
    try {
      const orders = await fetchMyOrdersClient(activeSession.token);
      setMyOrders(orders);
    } catch (err) {
      setOrdersError(
        err instanceof Error ? err.message : "Không thể tải danh sách đơn hàng."
      );
    } finally {
      setLoadingOrders(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    async function hydrateClientState() {
      await Promise.resolve();
      if (!active) return;

      const stored = loadStoredSession();
      if (stored) {
        setSession(stored);
        if (stored.address) {
          setDeliveryAddress(stored.address);
        }
      }

      const [liveItems] = await Promise.all([
        refreshLiveCatalog(stored?.token ?? null),
        stored ? loadOrders(stored) : Promise.resolve(),
      ]);

      if (!active || typeof window === "undefined") return;
      const selectedSlug = new URLSearchParams(window.location.search).get("chon");
      if (!selectedSlug) return;

      const targetItems =
        liveItems && liveItems.length > 0 ? liveItems : initialItems;
      const match = targetItems.find(
        (item) =>
          item.inventoryId === selectedSlug ||
          slugifyCylinder(item.containerType) === slugifyCylinder(selectedSlug)
      );
      if (match && match.inStock) {
        setCart({ [match.inventoryId]: 1 });
        setLiveStatusMessage(`Đã chọn ${match.containerType} vào giỏ đặt hàng.`);
      }
    }

    void hydrateClientState();
    return () => {
      active = false;
    };
  }, [initialItems, loadOrders, refreshLiveCatalog]);

  const filteredCatalog = useMemo(() => {
    return catalog.filter((item) => {
      const segMatch =
        segmentFilter === "all" ||
        detectCylinderSegment(item.containerType) === segmentFilter;
      const kw = searchKeyword.trim().toLowerCase();
      const kwMatch =
        !kw ||
        item.containerType.toLowerCase().includes(kw) ||
        (item.description || "").toLowerCase().includes(kw);
      return segMatch && kwMatch;
    });
  }, [catalog, searchKeyword, segmentFilter]);

  const cartLines = useMemo(() => {
    return Object.entries(cart)
      .filter(([, qty]) => qty > 0)
      .map(([inventoryId, qty]) => {
        const product = catalog.find((item) => item.inventoryId === inventoryId);
        if (!product) return null;
        return {
          product,
          quantity: qty,
          subtotal: product.effectivePrice * qty,
        };
      })
      .filter((line): line is NonNullable<typeof line> => line !== null);
  }, [cart, catalog]);

  const totalCartItems = useMemo(
    () => cartLines.reduce((sum, l) => sum + l.quantity, 0),
    [cartLines]
  );

  const totalAmount = useMemo(
    () => cartLines.reduce((sum, l) => sum + l.subtotal, 0),
    [cartLines]
  );

  function addItemToCart(item: CatalogItem, scrollToForm = false) {
    if (!item.inStock) return;
    setCart((prev) => {
      const current = prev[item.inventoryId] || 0;
      const maxQty = Math.max(1, item.availableFullQuantity);
      const nextQty = Math.min(maxQty, current + 1);
      return { ...prev, [item.inventoryId]: nextQty };
    });
    setLiveStatusMessage(`Đã thêm 1 × ${item.containerType} vào đơn đặt gas.`);
    setCreatedOrder(null);
    if (scrollToForm && orderSectionRef.current) {
      orderSectionRef.current.scrollIntoView({ behavior: "smooth" });
    }
  }

  function updateItemQuantity(inventoryId: string, delta: number, maxStock: number) {
    setCart((prev) => {
      const current = prev[inventoryId] || 0;
      const nextQty = current + delta;
      if (nextQty <= 0) {
        const copy = { ...prev };
        delete copy[inventoryId];
        return copy;
      }
      return { ...prev, [inventoryId]: Math.min(maxStock, nextQty) };
    });
  }

  function handleDetectGps() {
    if (typeof navigator === "undefined" || !navigator.geolocation) {
      setGpsNotice("Trình duyệt không hỗ trợ định vị GPS. Bạn vẫn nhập địa chỉ bình thường.");
      return;
    }
    setGpsNotice("Đang xác định tọa độ gần đúng...");
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setLatitude(Number(pos.coords.latitude.toFixed(6)));
        setLongitude(Number(pos.coords.longitude.toFixed(6)));
        setGpsNotice(
          `Đã gắn tọa độ GPS (${pos.coords.latitude.toFixed(4)}, ${pos.coords.longitude.toFixed(4)}) giúp shipper tìm đường nhanh hơn.`
        );
      },
      () => {
        setGpsNotice("Không lấy được GPS (bạn có thể bỏ qua và chỉ nhập địa chỉ chi tiết).");
      },
      { enableHighAccuracy: true, timeout: 6000 }
    );
  }

  async function handleLoginSubmit(e: React.FormEvent) {
    e.preventDefault();
    const errors: Record<string, string> = {};
    if (loginUsername.trim().length < 3) {
      errors.loginUsername = "Vui lòng nhập tên đăng nhập.";
    }
    if (loginPassword.length < 4) {
      errors.loginPassword = "Vui lòng nhập mật khẩu.";
    }
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      setSubmitError("Vui lòng kiểm tra thông tin đăng nhập.");
      errorSummaryRef.current?.focus();
      return;
    }

    setSubmitting(true);
    setSubmitError(null);
    setFieldErrors({});
    try {
      const newSession = await loginCustomerClient({
        username: loginUsername.trim(),
        password: loginPassword,
      });
      saveStoredSession(newSession);
      setSession(newSession);
      setLiveStatusMessage(`Đã đăng nhập tài khoản ${newSession.name}.`);
      await Promise.all([
        refreshLiveCatalog(newSession.token),
        loadOrders(newSession),
      ]);
    } catch (err) {
      setSubmitError(
        err instanceof Error ? err.message : "Đăng nhập không thành công."
      );
      errorSummaryRef.current?.focus();
    } finally {
      setSubmitting(false);
    }
  }

  function handleLogout() {
    saveStoredSession(null);
    setSession(null);
    setMyOrders([]);
    setCreatedOrder(null);
    setSubmitError(null);
    setOrdersError(null);
    setLiveStatusMessage("Đã đăng xuất tài khoản khách hàng.");
    void refreshLiveCatalog(null);
  }

  async function handleGuestRegisterAndOrder(e: React.FormEvent) {
    e.preventDefault();
    setCreatedOrder(null);

    const errors: Record<string, string> = {};
    if (cartLines.length === 0) {
      errors.cart = "Vui lòng chọn ít nhất 1 bình gas trước khi đặt hàng.";
    }
    if (regName.trim().length < 2) {
      errors.regName = "Vui lòng nhập họ tên hoặc tên quán (tối thiểu 2 ký tự).";
    }
    if (!PHONE_REGEX.test(regPhone.trim())) {
      errors.regPhone =
        "Số điện thoại không hợp lệ (gồm 10 số Việt Nam bắt đầu bằng 03, 05, 07, 08 hoặc 09).";
    }
    if (deliveryAddress.trim().length < 5) {
      errors.deliveryAddress =
        "Vui lòng nhập địa chỉ giao hàng chi tiết (số nhà, đường, phường/xã).";
    }
    const effectiveUsername = (regUsername.trim() || regPhone.trim()).trim();
    if (effectiveUsername.length < 4 || /\s/.test(effectiveUsername)) {
      errors.regUsername =
        "Tên đăng nhập tối thiểu 4 ký tự liền nhau không khoảng trắng.";
    }
    if (regPassword.length < 6) {
      errors.regPassword = "Mật khẩu cần tối thiểu 6 ký tự để bảo vệ tài khoản.";
    }

    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      setSubmitError("Vui lòng kiểm tra các trường thông tin được đánh dấu bên dưới.");
      errorSummaryRef.current?.focus();
      return;
    }

    setSubmitting(true);
    setSubmitError(null);
    setFieldErrors({});

    try {
      // Ensure live backend UUIDs exist before sending order
      let currentCatalog = catalog;
      const hasFallbackItem = cartLines.some((l) =>
        l.product.inventoryId.startsWith("fallback-")
      );
      if (hasFallbackItem) {
        const refreshed = await refreshLiveCatalog(null);
        if (!refreshed || refreshed.length === 0) {
          throw new Error(
            "Chưa kết nối được máy chủ kho PolyGas (:8080). Vui lòng kiểm tra backend hoặc gọi hotline 1900 6868."
          );
        }
        currentCatalog = refreshed;
      }

      const newSession = await registerCustomerClient({
        username: effectiveUsername,
        password: regPassword,
        name: regName.trim(),
        phone: regPhone.trim(),
        address: deliveryAddress.trim(),
        latitude,
        longitude,
        customerTier: regTier,
        notes: orderNotes.trim() || undefined,
      });

      saveStoredSession(newSession);
      setSession(newSession);

      // Re-resolve selected items against live catalog
      const orderItems = cartLines
        .map((line) => {
          if (!line.product.inventoryId.startsWith("fallback-")) {
            return {
              inventoryId: line.product.inventoryId,
              quantity: line.quantity,
            };
          }
          const matched = currentCatalog.find(
            (i) =>
              slugifyCylinder(i.containerType) ===
              slugifyCylinder(line.product.containerType)
          );
          return matched
            ? { inventoryId: matched.inventoryId, quantity: line.quantity }
            : null;
        })
        .filter((x): x is { inventoryId: string; quantity: number } => x !== null);

      if (orderItems.length === 0) {
        throw new Error("Không ánh xạ được mã kho bình gas thực tế từ máy chủ.");
      }

      const placedOrder = await createCustomerOrderClient(newSession.token, {
        deliveryAddress: deliveryAddress.trim(),
        latitude,
        longitude,
        notes: orderNotes.trim() || undefined,
        items: orderItems,
      });

      setCreatedOrder(placedOrder);
      setLiveStatusMessage(
        `Đặt đơn thành công! Mã đơn #${placedOrder.orderCode}.`
      );
      await Promise.all([
        refreshLiveCatalog(newSession.token),
        loadOrders(newSession),
      ]);
    } catch (err) {
      setSubmitError(
        err instanceof Error ? err.message : "Đã xảy ra lỗi khi gửi đơn đặt gas."
      );
      errorSummaryRef.current?.focus();
    } finally {
      setSubmitting(false);
    }
  }

  async function handleSignedInOrder(e: React.FormEvent) {
    e.preventDefault();
    if (!session?.token) return;
    setCreatedOrder(null);

    const errors: Record<string, string> = {};
    if (cartLines.length === 0) {
      errors.cart = "Vui lòng chọn ít nhất 1 bình gas trước khi đặt hàng.";
    }
    if (deliveryAddress.trim().length < 5) {
      errors.deliveryAddress =
        "Vui lòng nhập địa chỉ giao hàng chi tiết (tối thiểu 5 ký tự).";
    }
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      setSubmitError("Vui lòng kiểm tra lại thông tin giao hàng.");
      errorSummaryRef.current?.focus();
      return;
    }

    setSubmitting(true);
    setSubmitError(null);
    setFieldErrors({});

    try {
      let currentCatalog = catalog;
      const hasFallbackItem = cartLines.some((l) =>
        l.product.inventoryId.startsWith("fallback-")
      );
      if (hasFallbackItem) {
        const refreshed = await refreshLiveCatalog(session.token);
        if (!refreshed || refreshed.length === 0) {
          throw new Error(
            "Chưa kết nối được máy chủ kho PolyGas (:8080) để xác nhận tồn kho."
          );
        }
        currentCatalog = refreshed;
      }

      const orderItems = cartLines
        .map((line) => {
          if (!line.product.inventoryId.startsWith("fallback-")) {
            return {
              inventoryId: line.product.inventoryId,
              quantity: line.quantity,
            };
          }
          const matched = currentCatalog.find(
            (i) =>
              slugifyCylinder(i.containerType) ===
              slugifyCylinder(line.product.containerType)
          );
          return matched
            ? { inventoryId: matched.inventoryId, quantity: line.quantity }
            : null;
        })
        .filter((x): x is { inventoryId: string; quantity: number } => x !== null);

      const placedOrder = await createCustomerOrderClient(session.token, {
        deliveryAddress: deliveryAddress.trim(),
        latitude,
        longitude,
        notes: orderNotes.trim() || undefined,
        items: orderItems,
      });

      setCreatedOrder(placedOrder);
      setLiveStatusMessage(
        `Đặt đơn thành công! Mã đơn #${placedOrder.orderCode}.`
      );
      await Promise.all([
        refreshLiveCatalog(session.token),
        loadOrders(session),
      ]);
    } catch (err) {
      setSubmitError(
        err instanceof Error ? err.message : "Không thể gửi đơn đặt gas."
      );
      errorSummaryRef.current?.focus();
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <>
      {/* Live Atomic Announcement Region for screen readers */}
      <div className="sr-only" role="status" aria-atomic="true">
        {liveStatusMessage}
      </div>

      {/* SECTION 1: LIVE CATALOG & PRICING */}
      <section
        id="bang-gia"
        aria-labelledby="catalog-heading"
        className="border-b border-slate-200 bg-[#f8fafc] py-16 sm:py-20"
      >
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="flex flex-col justify-between gap-6 lg:flex-row lg:items-end">
            <div className="max-w-2xl space-y-3">
              <div className="flex flex-wrap items-center gap-2">
                <span
                  className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-xs font-bold uppercase tracking-wider ${
                    isLive
                      ? "bg-[#ecfdf5] text-[#065f46] ring-1 ring-emerald-300"
                      : "bg-amber-50 text-amber-900 ring-1 ring-amber-300"
                  }`}
                >
                  <span
                    aria-hidden="true"
                    className={`h-2 w-2 rounded-full ${
                      isLive ? "bg-[#047857]" : "bg-amber-600"
                    }`}
                  />
                  {isLive
                    ? "Đang đồng bộ tồn kho & giá trực tiếp từ PolyGas"
                    : "Bảng giá tham khảo (chưa kết nối máy chủ :8080)"}
                </span>
                {!isLive && (
                  <button
                    type="button"
                    onClick={() => refreshLiveCatalog(session?.token)}
                    disabled={syncingCatalog}
                    className="inline-flex min-h-8 items-center gap-1 rounded-full border border-slate-300 bg-white px-3 py-1 text-xs font-bold text-[#0f172a] hover:bg-slate-100"
                  >
                    <RefreshCw
                      className={`h-3 w-3 ${syncingCatalog ? "animate-spin" : ""}`}
                      aria-hidden="true"
                    />
                    Thử kết nối kho
                  </button>
                )}
              </div>

              <h2
                id="catalog-heading"
                className="text-2xl font-extrabold tracking-tight text-[#0f172a] sm:text-4xl"
              >
                Bảng giá các dòng bình gas chính hãng hôm nay
              </h2>
              <p className="text-base text-slate-600">
                {session
                  ? `Đang hiển thị bảng giá ưu đãi riêng cho tài khoản ${session.name}.`
                  : "Hiển thị giá tham khảo cho khách đặt mới. Khách quen và quán ăn đăng nhập tài khoản để xem bảng giá ưu đãi riêng."}
              </p>
            </div>

            {session ? (
              <div className="flex flex-wrap items-center gap-3 rounded-2xl border border-emerald-200 bg-[#ecfdf5] px-4 py-3 text-sm text-[#065f46]">
                <UserCheck className="h-5 w-5 shrink-0" aria-hidden="true" />
                <div>
                  <p className="font-bold">{session.name}</p>
                  <p className="text-xs">
                    Tài khoản: <span className="font-mono">{session.username}</span>{" "}
                    ({session.role})
                  </p>
                </div>
                <button
                  type="button"
                  onClick={handleLogout}
                  className="ml-2 inline-flex min-h-9 items-center gap-1 rounded-xl border border-emerald-300 bg-white px-3 py-1.5 text-xs font-bold text-[#065f46] hover:bg-emerald-50"
                >
                  <LogOut className="h-3.5 w-3.5" aria-hidden="true" />
                  Đăng xuất
                </button>
              </div>
            ) : (
              <div className="flex items-center gap-2 rounded-2xl border border-slate-200 bg-white px-4 py-3 text-xs font-medium text-slate-600">
                <Info className="h-4 w-4 shrink-0 text-[#0369a1]" aria-hidden="true" />
                <span>
                  Đã có tài khoản khách?{" "}
                  <a
                    href="#dat-gas"
                    onClick={() => setAuthMode("login")}
                    className="font-bold text-[#0369a1] underline underline-offset-2"
                  >
                    Đăng nhập để áp giá riêng
                  </a>
                </span>
              </div>
            )}
          </div>

          {/* Filter pills + search */}
          <div className="mt-8 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
            <div className="flex flex-wrap gap-2" role="group" aria-label="Lọc theo dòng bình gas">
              {SEGMENT_FILTERS.map((tab) => {
                const pressed = segmentFilter === tab.id;
                return (
                  <button
                    key={tab.id}
                    type="button"
                    aria-pressed={pressed}
                    onClick={() => setSegmentFilter(tab.id)}
                    className={`min-h-11 rounded-xl px-4 py-2 text-sm font-bold transition-colors ${
                      pressed
                        ? "bg-[#0f172a] text-white shadow-sm"
                        : "border border-slate-300 bg-white text-slate-700 hover:bg-slate-100"
                    }`}
                  >
                    {tab.label}
                  </button>
                );
              })}
            </div>

            <div className="relative w-full sm:max-w-xs">
              <label htmlFor="catalog-search" className="sr-only">
                Tìm nhanh loại bình gas
              </label>
              <Search
                className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-500"
                aria-hidden="true"
              />
              <input
                id="catalog-search"
                type="search"
                value={searchKeyword}
                onChange={(e) => setSearchKeyword(e.target.value)}
                placeholder="Tìm bình 12kg, 45kg, mini..."
                className="min-h-11 w-full rounded-xl border border-slate-300 bg-white pl-10 pr-4 text-sm text-[#0f172a] placeholder:text-slate-500"
              />
            </div>
          </div>

          {/* Product Grid */}
          {filteredCatalog.length === 0 ? (
            <div className="mt-8 rounded-2xl border border-slate-200 bg-white p-10 text-center">
              <p className="text-base font-bold text-[#0f172a]">
                Không tìm thấy dòng bình phù hợp từ khóa &ldquo;{searchKeyword}&rdquo;
              </p>
              <button
                type="button"
                onClick={() => {
                  setSegmentFilter("all");
                  setSearchKeyword("");
                }}
                className="mt-4 inline-flex min-h-10 items-center rounded-xl bg-[#0f172a] px-4 py-2 text-sm font-bold text-white"
              >
                Xem toàn bộ bình gas
              </button>
            </div>
          ) : (
            <div className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
              {filteredCatalog.map((item) => {
                const specs = getCylinderSpecs(item.containerType);
                const slug = slugifyCylinder(item.containerType);
                const qtyInCart = cart[item.inventoryId] || 0;
                const hasPersonalPrice = item.customerPrice != null;
                const resolvedImgSrc =
                  item.imageUrl && item.imageUrl.startsWith("/uploads/")
                    ? `${PUBLIC_API_BASE_URL}${item.imageUrl}`
                    : item.imageUrl;

                return (
                  <article
                    key={item.inventoryId}
                    className="flex flex-col justify-between rounded-3xl border border-slate-200 bg-white p-5 shadow-sm transition-all hover:border-slate-300 hover:shadow-md"
                  >
                    <div>
                      <div className="flex items-center justify-between gap-2">
                        <span
                          className={`inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-xs font-bold ${
                            item.inStock
                              ? "bg-[#ecfdf5] text-[#065f46]"
                              : "bg-red-50 text-[#b91c1c]"
                          }`}
                        >
                          <Package className="h-3.5 w-3.5" aria-hidden="true" />
                          {item.inStock
                            ? `Còn ${item.availableFullQuantity} bình`
                            : "Tạm hết hàng"}
                        </span>

                        {qtyInCart > 0 && (
                          <span className="rounded-full bg-[#fff7ed] px-2.5 py-1 font-mono text-xs font-bold text-[#9a3412] ring-1 ring-orange-200">
                            Trong đơn: {qtyInCart}
                          </span>
                        )}
                      </div>

                      <div className="mt-4 flex h-32 items-center justify-center rounded-2xl bg-[#f8fafc] p-3">
                        {resolvedImgSrc ? (
                          // eslint-disable-next-line @next/next/no-img-element
                          <img
                            src={resolvedImgSrc}
                            alt={`Hình ảnh ${item.containerType} chính hãng PolyGas`}
                            className="h-28 w-auto object-contain"
                          />
                        ) : (
                          <CylinderIllustration
                            containerType={item.containerType}
                            className="h-28 w-24"
                          />
                        )}
                      </div>

                      <h3 className="mt-4 text-lg font-extrabold text-[#0f172a]">
                        <Link
                          href={`/san-pham/${slug}`}
                          className="hover:text-[#c2410c] hover:underline"
                        >
                          {item.containerType}
                        </Link>
                      </h3>

                      <p className="mt-1.5 text-sm leading-relaxed text-slate-600">
                        {item.description || specs.suitableFor}
                      </p>

                      <dl className="mt-3 space-y-1 border-t border-slate-100 pt-3 text-xs text-slate-600">
                        <div className="flex justify-between gap-2">
                          <dt className="font-semibold text-slate-500">Quy cách:</dt>
                          <dd className="text-right font-medium text-[#0f172a]">
                            {specs.weightLabel}
                          </dd>
                        </div>
                        <div className="flex justify-between gap-2">
                          <dt className="font-semibold text-slate-500">Giao lắp:</dt>
                          <dd className="text-right font-medium text-[#0f172a]">
                            {specs.deliverySla}
                          </dd>
                        </div>
                      </dl>
                    </div>

                    <div className="mt-5 border-t border-slate-100 pt-4">
                      <div className="flex items-baseline justify-between gap-2">
                        <span className="text-xs font-bold uppercase tracking-wide text-slate-600">
                          {hasPersonalPrice
                            ? "Giá ưu đãi của bạn"
                            : "Giá tham khảo từ"}
                        </span>
                        {hasPersonalPrice && (
                          <span className="rounded bg-[#f0f9ff] px-1.5 py-0.5 text-[11px] font-bold text-[#0369a1]">
                            Tài khoản riêng
                          </span>
                        )}
                      </div>

                      <div className="mt-1 flex items-baseline gap-2">
                        <span className="font-mono text-2xl font-extrabold tabular-nums text-[#0f172a]">
                          {formatCurrencyVnd(item.effectivePrice)}
                        </span>
                        {hasPersonalPrice &&
                          item.customerPrice !== item.defaultMinPrice && (
                            <span className="font-mono text-xs tabular-nums text-slate-500 line-through">
                              {formatCurrencyVnd(item.defaultMinPrice)}
                            </span>
                          )}
                      </div>

                      <div className="mt-4 flex flex-col gap-2">
                        <button
                          type="button"
                          disabled={!item.inStock}
                          onClick={() => addItemToCart(item, true)}
                          className="inline-flex min-h-11 w-full items-center justify-center gap-2 rounded-xl bg-[#c2410c] px-4 py-2.5 text-sm font-bold text-white transition-colors hover:bg-[#9a3412] disabled:cursor-not-allowed disabled:bg-slate-300 disabled:text-slate-600"
                        >
                          <ShoppingCart className="h-4 w-4" aria-hidden="true" />
                          <span>
                            {item.inStock ? "Chọn đặt bình này" : "Tạm hết hàng"}
                          </span>
                        </button>

                        <Link
                          href={`/san-pham/${slug}`}
                          className="inline-flex min-h-10 w-full items-center justify-center rounded-xl border border-slate-200 px-3 py-2 text-xs font-bold text-slate-700 transition-colors hover:bg-slate-100 hover:text-[#0f172a]"
                        >
                          Thông số &amp; kiểm định an toàn
                        </Link>
                      </div>
                    </div>
                  </article>
                );
              })}
            </div>
          )}
        </div>
      </section>

      {/* SECTION 2: ORDER FORM + TRACKING WORKBENCH */}
      <section
        id="dat-gas"
        ref={orderSectionRef}
        aria-labelledby="order-workbench-heading"
        className="bg-white py-16 sm:py-20"
      >
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="max-w-2xl space-y-2">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-[#fff7ed] px-3 py-1 text-xs font-bold uppercase tracking-wider text-[#9a3412]">
              <Flame className="h-4 w-4" aria-hidden="true" />
              Đặt gas trực tuyến • Điều phối tức thì
            </span>
            <h2
              id="order-workbench-heading"
              className="text-2xl font-extrabold tracking-tight text-[#0f172a] sm:text-4xl"
            >
              Xác nhận đơn giao gas &amp; Theo dõi trạng thái
            </h2>
            <p className="text-base text-slate-600">
              Không thu tiền trực tuyến trước. Bạn kiểm tra tem QR, cân đủ ký và
              thử kín mối nối an toàn rồi mới thanh toán với nhân viên giao hàng.
            </p>
          </div>

          <div className="mt-10 grid gap-8 lg:grid-cols-12 lg:items-start">
            {/* LEFT: CART + CHECKOUT / AUTH FORM */}
            <div className="space-y-6 rounded-3xl border border-slate-200 bg-[#f8fafc] p-6 shadow-sm sm:p-7 lg:col-span-7">
              {/* Cart Summary */}
              <div className="rounded-2xl border border-slate-200 bg-white p-5">
                <div className="flex items-center justify-between gap-3">
                  <h3 className="flex items-center gap-2 text-base font-extrabold text-[#0f172a]">
                    <ShoppingCart
                      className="h-5 w-5 text-[#c2410c]"
                      aria-hidden="true"
                    />
                    <span>Bình gas bạn đã chọn ({totalCartItems})</span>
                  </h3>
                  <span className="font-mono text-lg font-extrabold tabular-nums text-[#0f172a]">
                    {formatCurrencyVnd(totalAmount)}
                  </span>
                </div>

                {cartLines.length === 0 ? (
                  <div className="mt-4 space-y-3 rounded-xl border border-dashed border-slate-300 bg-slate-50 p-4 text-sm text-slate-600">
                    <p>Chưa có bình gas nào trong đơn. Chọn nhanh bên dưới:</p>
                    <div className="flex flex-wrap gap-2">
                      {catalog
                        .filter((i) => i.inStock)
                        .slice(0, 3)
                        .map((item) => (
                          <button
                            key={item.inventoryId}
                            type="button"
                            onClick={() => addItemToCart(item, false)}
                            className="inline-flex min-h-10 items-center gap-1 rounded-xl border border-slate-300 bg-white px-3 py-1.5 text-xs font-bold text-[#0f172a] hover:bg-slate-100"
                          >
                            <Plus className="h-3.5 w-3.5 text-[#c2410c]" aria-hidden="true" />
                            <span>{item.containerType}</span>
                          </button>
                        ))}
                    </div>
                  </div>
                ) : (
                  <ul className="mt-4 space-y-3">
                    {cartLines.map(({ product, quantity, subtotal }) => (
                      <li
                        key={product.inventoryId}
                        className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 bg-[#f8fafc] p-3"
                      >
                        <div className="min-w-0 flex-1">
                          <p className="font-bold text-[#0f172a]">
                            {product.containerType}
                          </p>
                          <p className="font-mono text-xs text-slate-600">
                            Đơn giá:{" "}
                            {formatCurrencyVnd(product.effectivePrice)}
                            {product.customerPrice != null
                              ? " (giá riêng)"
                              : " (tham khảo)"}
                          </p>
                        </div>

                        <div className="flex items-center gap-2">
                          <button
                            type="button"
                            aria-label={`Giảm số lượng ${product.containerType}`}
                            onClick={() =>
                              updateItemQuantity(
                                product.inventoryId,
                                -1,
                                product.availableFullQuantity
                              )
                            }
                            className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-slate-300 bg-white text-[#0f172a] hover:bg-slate-100"
                          >
                            <Minus className="h-4 w-4" aria-hidden="true" />
                          </button>
                          <span className="w-8 text-center font-mono text-sm font-bold tabular-nums text-[#0f172a]">
                            {quantity}
                          </span>
                          <button
                            type="button"
                            aria-label={`Tăng số lượng ${product.containerType}`}
                            onClick={() =>
                              updateItemQuantity(
                                product.inventoryId,
                                1,
                                product.availableFullQuantity
                              )
                            }
                            className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-slate-300 bg-white text-[#0f172a] hover:bg-slate-100"
                          >
                            <Plus className="h-4 w-4" aria-hidden="true" />
                          </button>
                          <span className="ml-2 w-24 text-right font-mono text-sm font-bold tabular-nums text-[#0f172a]">
                            {formatCurrencyVnd(subtotal)}
                          </span>
                          <button
                            type="button"
                            aria-label={`Xóa ${product.containerType} khỏi đơn`}
                            onClick={() =>
                              updateItemQuantity(
                                product.inventoryId,
                                -quantity,
                                product.availableFullQuantity
                              )
                            }
                            className="inline-flex h-10 w-10 items-center justify-center rounded-xl text-slate-500 hover:bg-red-50 hover:text-[#b91c1c]"
                          >
                            <Trash2 className="h-4 w-4" aria-hidden="true" />
                          </button>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}

                <div className="mt-4 flex items-start gap-2.5 rounded-xl bg-[#ecfdf5] p-3 text-xs font-medium text-[#065f46]">
                  <Wallet className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
                  <span>
                    <strong>0đ thanh toán trước:</strong> Tiền mặt hoặc quét
                    VietQR trực tiếp với shipper sau khi cân đủ ký và thử kín an
                    toàn.
                  </span>
                </div>
              </div>

              {/* Order Confirmation Success Banner */}
              {createdOrder && (
                <div
                  role="status"
                  className="rounded-2xl border-2 border-emerald-300 bg-[#ecfdf5] p-5 text-[#065f46]"
                >
                  <div className="flex items-start gap-3">
                    <CheckCircle2
                      className="mt-0.5 h-6 w-6 shrink-0 text-[#047857]"
                      aria-hidden="true"
                    />
                    <div className="space-y-1.5">
                      <h4 className="text-base font-extrabold">
                        Đặt gas thành công! Mã đơn #{createdOrder.orderCode}
                      </h4>
                      <p className="text-sm">
                        Trạng thái hiện tại:{" "}
                        <strong>{createdOrder.statusLabel}</strong>. Tổng thanh
                        toán khi nhận &amp; kiểm tra xong:{" "}
                        <strong className="font-mono">
                          {formatCurrencyVnd(createdOrder.totalAmount)}
                        </strong>
                        .
                      </p>
                      <p className="text-xs">
                        Theo dõi tiến độ giao hàng và tên tài xế phụ trách ở cột
                        &ldquo;Lịch sử &amp; Trạng thái đơn gas&rdquo; bên cạnh.
                      </p>
                    </div>
                  </div>
                </div>
              )}

              {/* Focusable Error Summary */}
              {submitError && (
                <div
                  ref={errorSummaryRef}
                  role="alert"
                  tabIndex={-1}
                  className="rounded-2xl border border-red-300 bg-[#fef2f2] p-4 text-sm text-[#b91c1c]"
                >
                  <div className="flex items-start gap-2.5 font-bold">
                    <AlertCircle className="mt-0.5 h-5 w-5 shrink-0" aria-hidden="true" />
                    <span>{submitError}</span>
                  </div>
                  {fieldErrors.cart && (
                    <p className="mt-1.5 pl-7 text-xs font-medium">
                      • {fieldErrors.cart}
                    </p>
                  )}
                </div>
              )}

              {/* If Logged In */}
              {session ? (
                session.role !== "CUSTOMER" ? (
                  <div className="rounded-2xl border border-amber-300 bg-amber-50 p-5 text-sm text-amber-950">
                    <p className="font-bold">
                      Bạn đang đăng nhập bằng tài khoản nội bộ ({session.role})
                    </p>
                    <p className="mt-1">
                      Cổng đặt gas trực tuyến chỉ áp dụng cho tài khoản Khách
                      Hàng. Vui lòng đăng xuất để đăng nhập hoặc đăng ký tài khoản
                      Khách Hàng.
                    </p>
                    <button
                      type="button"
                      onClick={handleLogout}
                      className="mt-4 inline-flex min-h-10 items-center rounded-xl bg-[#0f172a] px-4 py-2 text-xs font-bold text-white"
                    >
                      Đăng xuất tài khoản hiện tại
                    </button>
                  </div>
                ) : (
                  <form onSubmit={handleSignedInOrder} className="space-y-4" noValidate>
                    <div className="flex items-center justify-between rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm">
                      <div className="flex items-center gap-2 text-[#0f172a]">
                        <BadgeCheck
                          className="h-5 w-5 text-[#047857]"
                          aria-hidden="true"
                        />
                        <span>
                          Đang đặt với tư cách{" "}
                          <strong>{session.name}</strong>
                        </span>
                      </div>
                      <button
                        type="button"
                        onClick={handleLogout}
                        className="text-xs font-bold text-slate-600 underline hover:text-[#0f172a]"
                      >
                        Đổi tài khoản
                      </button>
                    </div>

                    <div>
                      <div className="flex items-center justify-between gap-2">
                        <label
                          htmlFor="signed-address"
                          className="block text-sm font-bold text-[#0f172a]"
                        >
                          Địa chỉ giao &amp; lắp đặt tận bếp (*)
                        </label>
                        <button
                          type="button"
                          onClick={handleDetectGps}
                          className="inline-flex min-h-9 items-center gap-1 rounded-lg border border-slate-300 bg-white px-2.5 py-1 text-xs font-bold text-[#0369a1] hover:bg-sky-50"
                        >
                          <LocateFixed className="h-3.5 w-3.5" aria-hidden="true" />
                          Lấy tọa độ GPS
                        </button>
                      </div>
                      <input
                        id="signed-address"
                        type="text"
                        required
                        autoComplete="street-address"
                        value={deliveryAddress}
                        onChange={(e) => setDeliveryAddress(e.target.value)}
                        aria-describedby={
                          fieldErrors.deliveryAddress
                            ? "signed-address-error"
                            : undefined
                        }
                        placeholder="Ví dụ: Số 123 Lê Lợi, Phường Bến Thành, Quận 1"
                        className="mt-1.5 min-h-12 w-full rounded-xl border border-slate-300 bg-white px-4 text-sm text-[#0f172a]"
                      />
                      {gpsNotice && (
                        <p className="mt-1 text-xs font-medium text-[#0369a1]">
                          {gpsNotice}
                        </p>
                      )}
                      {fieldErrors.deliveryAddress && (
                        <p
                          id="signed-address-error"
                          className="mt-1 text-xs font-semibold text-[#b91c1c]"
                        >
                          {fieldErrors.deliveryAddress}
                        </p>
                      )}
                    </div>

                    <div>
                      <label
                        htmlFor="signed-notes"
                        className="block text-sm font-bold text-[#0f172a]"
                      >
                        Ghi chú cho shipper (không bắt buộc)
                      </label>
                      <textarea
                        id="signed-notes"
                        rows={2}
                        value={orderNotes}
                        onChange={(e) => setOrderNotes(e.target.value)}
                        placeholder="Ví dụ: Giao giúp tầng 3 có thang máy, kiểm tra giúp van dây dẫn..."
                        className="mt-1.5 w-full rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm text-[#0f172a]"
                      />
                    </div>

                    <button
                      type="submit"
                      disabled={submitting}
                      aria-busy={submitting}
                      className="inline-flex min-h-13 w-full items-center justify-center gap-2 rounded-xl bg-[#c2410c] px-6 py-3.5 text-base font-bold text-white shadow-sm transition-colors hover:bg-[#9a3412] disabled:opacity-60"
                    >
                      {submitting ? (
                        <>
                          <Loader2
                            className="h-5 w-5 animate-spin"
                            aria-hidden="true"
                          />
                          <span>Đang gửi đơn điều phối...</span>
                        </>
                      ) : (
                        <>
                          <ShieldCheck className="h-5 w-5" aria-hidden="true" />
                          <span>
                            Xác Nhận Đặt Gas Ngay (
                            {formatCurrencyVnd(totalAmount)})
                          </span>
                        </>
                      )}
                    </button>
                  </form>
                )
              ) : (
                /* Guest Mode Tabs: Quick Register+Order vs Login */
                <div>
                  <div
                    role="tablist"
                    aria-label="Chọn hình thức đặt hàng"
                    className="grid grid-cols-2 gap-2 rounded-2xl bg-slate-200/80 p-1"
                  >
                    <button
                      type="button"
                      role="tab"
                      aria-selected={authMode === "register"}
                      onClick={() => {
                        setAuthMode("register");
                        setSubmitError(null);
                        setFieldErrors({});
                      }}
                      className={`min-h-11 rounded-xl px-3 py-2 text-sm font-bold transition-colors ${
                        authMode === "register"
                          ? "bg-white text-[#0f172a] shadow-sm"
                          : "text-slate-700 hover:text-[#0f172a]"
                      }`}
                    >
                      Khách mới — Đặt &amp; Tạo TK
                    </button>
                    <button
                      type="button"
                      role="tab"
                      aria-selected={authMode === "login"}
                      onClick={() => {
                        setAuthMode("login");
                        setSubmitError(null);
                        setFieldErrors({});
                      }}
                      className={`min-h-11 rounded-xl px-3 py-2 text-sm font-bold transition-colors ${
                        authMode === "login"
                          ? "bg-white text-[#0f172a] shadow-sm"
                          : "text-slate-700 hover:text-[#0f172a]"
                      }`}
                    >
                      Đã có tài khoản — Đăng nhập
                    </button>
                  </div>

                  {authMode === "register" ? (
                    <form
                      onSubmit={handleGuestRegisterAndOrder}
                      className="mt-5 space-y-4"
                      noValidate
                    >
                      <div className="grid gap-4 sm:grid-cols-2">
                        <div>
                          <label
                            htmlFor="reg-name"
                            className="block text-sm font-bold text-[#0f172a]"
                          >
                            Họ tên / Tên quán ăn (*)
                          </label>
                          <input
                            id="reg-name"
                            type="text"
                            required
                            autoComplete="name"
                            value={regName}
                            onChange={(e) => setRegName(e.target.value)}
                            aria-describedby={
                              fieldErrors.regName ? "reg-name-error" : undefined
                            }
                            placeholder="Nguyễn Thị Lan"
                            className="mt-1.5 min-h-12 w-full rounded-xl border border-slate-300 bg-white px-4 text-sm text-[#0f172a]"
                          />
                          {fieldErrors.regName && (
                            <p
                              id="reg-name-error"
                              className="mt-1 text-xs font-semibold text-[#b91c1c]"
                            >
                              {fieldErrors.regName}
                            </p>
                          )}
                        </div>

                        <div>
                          <label
                            htmlFor="reg-phone"
                            className="block text-sm font-bold text-[#0f172a]"
                          >
                            Số điện thoại nhận gas (*)
                          </label>
                          <input
                            id="reg-phone"
                            type="tel"
                            inputMode="tel"
                            required
                            autoComplete="tel"
                            value={regPhone}
                            onChange={(e) => setRegPhone(e.target.value)}
                            aria-describedby={
                              fieldErrors.regPhone ? "reg-phone-error" : undefined
                            }
                            placeholder="0912345678"
                            className="mt-1.5 min-h-12 w-full rounded-xl border border-slate-300 bg-white px-4 font-mono text-sm text-[#0f172a]"
                          />
                          {fieldErrors.regPhone && (
                            <p
                              id="reg-phone-error"
                              className="mt-1 text-xs font-semibold text-[#b91c1c]"
                            >
                              {fieldErrors.regPhone}
                            </p>
                          )}
                        </div>
                      </div>

                      <div>
                        <span className="block text-sm font-bold text-[#0f172a]">
                          Nhóm khách hàng (*)
                        </span>
                        <div className="mt-1.5 grid grid-cols-2 gap-3">
                          <button
                            type="button"
                            aria-pressed={regTier === "LE"}
                            onClick={() => setRegTier("LE")}
                            className={`min-h-12 rounded-xl border px-3 py-2 text-left text-sm transition-colors ${
                              regTier === "LE"
                                ? "border-[#0f172a] bg-[#0f172a] text-white"
                                : "border-slate-300 bg-white text-[#0f172a] hover:bg-slate-100"
                            }`}
                          >
                            <span className="block font-bold">Hộ gia đình (Lẻ)</span>
                            <span
                              className={`block text-xs ${
                                regTier === "LE" ? "text-slate-200" : "text-slate-600"
                              }`}
                            >
                              Bình 12kg / Mini tận nhà
                            </span>
                          </button>

                          <button
                            type="button"
                            aria-pressed={regTier === "SI"}
                            onClick={() => setRegTier("SI")}
                            className={`min-h-12 rounded-xl border px-3 py-2 text-left text-sm transition-colors ${
                              regTier === "SI"
                                ? "border-[#0369a1] bg-[#0369a1] text-white"
                                : "border-slate-300 bg-white text-[#0f172a] hover:bg-slate-100"
                            }`}
                          >
                            <span className="block font-bold">Quán ăn / Nhà hàng (Sỉ)</span>
                            <span
                              className={`block text-xs ${
                                regTier === "SI" ? "text-sky-100" : "text-slate-600"
                              }`}
                            >
                              Bình 45kg &amp; giá sỉ định kỳ
                            </span>
                          </button>
                        </div>
                      </div>

                      <div>
                        <div className="flex items-center justify-between gap-2">
                          <label
                            htmlFor="reg-address"
                            className="block text-sm font-bold text-[#0f172a]"
                          >
                            Địa chỉ giao &amp; lắp tận bếp (*)
                          </label>
                          <button
                            type="button"
                            onClick={handleDetectGps}
                            className="inline-flex min-h-9 items-center gap-1 rounded-lg border border-slate-300 bg-white px-2.5 py-1 text-xs font-bold text-[#0369a1] hover:bg-sky-50"
                          >
                            <LocateFixed className="h-3.5 w-3.5" aria-hidden="true" />
                            Lấy tọa độ GPS
                          </button>
                        </div>
                        <input
                          id="reg-address"
                          type="text"
                          required
                          autoComplete="street-address"
                          value={deliveryAddress}
                          onChange={(e) => setDeliveryAddress(e.target.value)}
                          aria-describedby={
                            fieldErrors.deliveryAddress
                              ? "reg-address-error"
                              : undefined
                          }
                          placeholder="Số nhà, ngõ/hẻm, đường, phường/xã..."
                          className="mt-1.5 min-h-12 w-full rounded-xl border border-slate-300 bg-white px-4 text-sm text-[#0f172a]"
                        />
                        {gpsNotice && (
                          <p className="mt-1 text-xs font-medium text-[#0369a1]">
                            {gpsNotice}
                          </p>
                        )}
                        {fieldErrors.deliveryAddress && (
                          <p
                            id="reg-address-error"
                            className="mt-1 text-xs font-semibold text-[#b91c1c]"
                          >
                            {fieldErrors.deliveryAddress}
                          </p>
                        )}
                      </div>

                      <div className="grid gap-4 rounded-2xl border border-slate-200 bg-white p-4 sm:grid-cols-2">
                        <div className="sm:col-span-2">
                          <p className="text-xs font-semibold text-slate-600">
                            Tạo nhanh tài khoản Khách Hàng để theo dõi trạng thái
                            shipper &amp; nhận bảng giá riêng lần sau:
                          </p>
                        </div>

                        <div>
                          <label
                            htmlFor="reg-username"
                            className="block text-xs font-bold text-[#0f172a]"
                          >
                            Tên đăng nhập (có thể để trống = dùng SĐT)
                          </label>
                          <input
                            id="reg-username"
                            type="text"
                            autoComplete="username"
                            value={regUsername}
                            onChange={(e) => setRegUsername(e.target.value)}
                            aria-describedby={
                              fieldErrors.regUsername
                                ? "reg-username-error"
                                : undefined
                            }
                            placeholder={regPhone || "Ví dụ: nguyenlan99"}
                            className="mt-1 min-h-11 w-full rounded-xl border border-slate-300 bg-white px-3.5 text-sm text-[#0f172a]"
                          />
                          {fieldErrors.regUsername && (
                            <p
                              id="reg-username-error"
                              className="mt-1 text-xs font-semibold text-[#b91c1c]"
                            >
                              {fieldErrors.regUsername}
                            </p>
                          )}
                        </div>

                        <div>
                          <label
                            htmlFor="reg-password"
                            className="block text-xs font-bold text-[#0f172a]"
                          >
                            Mật khẩu theo dõi đơn (≥ 6 ký tự) (*)
                          </label>
                          <div className="relative mt-1">
                            <input
                              id="reg-password"
                              type={showRegPassword ? "text" : "password"}
                              required
                              autoComplete="new-password"
                              value={regPassword}
                              onChange={(e) => setRegPassword(e.target.value)}
                              aria-describedby={
                                fieldErrors.regPassword
                                  ? "reg-password-error"
                                  : undefined
                              }
                              placeholder="Tối thiểu 6 ký tự"
                              className="min-h-11 w-full rounded-xl border border-slate-300 bg-white pl-3.5 pr-11 text-sm text-[#0f172a]"
                            />
                            <button
                              type="button"
                              aria-label={
                                showRegPassword ? "Ẩn mật khẩu" : "Hiện mật khẩu"
                              }
                              onClick={() => setShowRegPassword((v) => !v)}
                              className="absolute right-1.5 top-1/2 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-lg text-slate-600 hover:bg-slate-100"
                            >
                              {showRegPassword ? (
                                <EyeOff className="h-4 w-4" aria-hidden="true" />
                              ) : (
                                <Eye className="h-4 w-4" aria-hidden="true" />
                              )}
                            </button>
                          </div>
                          {fieldErrors.regPassword && (
                            <p
                              id="reg-password-error"
                              className="mt-1 text-xs font-semibold text-[#b91c1c]"
                            >
                              {fieldErrors.regPassword}
                            </p>
                          )}
                        </div>
                      </div>

                      <div>
                        <label
                          htmlFor="reg-notes"
                          className="block text-sm font-bold text-[#0f172a]"
                        >
                          Ghi chú cho nhân viên giao lắp (tùy chọn)
                        </label>
                        <textarea
                          id="reg-notes"
                          rows={2}
                          value={orderNotes}
                          onChange={(e) => setOrderNotes(e.target.value)}
                          placeholder="Ví dụ: Chưa có vỏ bình, hoặc nhà chung cư cần gọi trước 5 phút..."
                          className="mt-1.5 w-full rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm text-[#0f172a]"
                        />
                      </div>

                      <button
                        type="submit"
                        disabled={submitting}
                        aria-busy={submitting}
                        className="inline-flex min-h-13 w-full items-center justify-center gap-2 rounded-xl bg-[#c2410c] px-6 py-3.5 text-base font-bold text-white shadow-sm transition-colors hover:bg-[#9a3412] disabled:opacity-60"
                      >
                        {submitting ? (
                          <>
                            <Loader2
                              className="h-5 w-5 animate-spin"
                              aria-hidden="true"
                            />
                            <span>Đang tạo tài khoản &amp; đặt đơn...</span>
                          </>
                        ) : (
                          <>
                            <ShieldCheck className="h-5 w-5" aria-hidden="true" />
                            <span>
                              Hoàn Tất Đặt Gas ({formatCurrencyVnd(totalAmount)})
                            </span>
                          </>
                        )}
                      </button>
                    </form>
                  ) : (
                    <form
                      onSubmit={handleLoginSubmit}
                      className="mt-5 space-y-4 rounded-2xl border border-slate-200 bg-white p-5"
                      noValidate
                    >
                      <p className="text-sm text-slate-600">
                        Đăng nhập bằng tài khoản Khách Hàng để áp dụng ngay{" "}
                        <strong>bảng giá ưu đãi riêng</strong> và đặt gas chỉ với
                        1 bước.
                      </p>

                      <div>
                        <label
                          htmlFor="login-username"
                          className="block text-sm font-bold text-[#0f172a]"
                        >
                          Tên đăng nhập (*)
                        </label>
                        <input
                          id="login-username"
                          type="text"
                          required
                          autoComplete="username"
                          value={loginUsername}
                          onChange={(e) => setLoginUsername(e.target.value)}
                          aria-describedby={
                            fieldErrors.loginUsername
                              ? "login-username-error"
                              : undefined
                          }
                          placeholder="Ví dụ: customer01"
                          className="mt-1.5 min-h-12 w-full rounded-xl border border-slate-300 bg-white px-4 text-sm text-[#0f172a]"
                        />
                        {fieldErrors.loginUsername && (
                          <p
                            id="login-username-error"
                            className="mt-1 text-xs font-semibold text-[#b91c1c]"
                          >
                            {fieldErrors.loginUsername}
                          </p>
                        )}
                      </div>

                      <div>
                        <label
                          htmlFor="login-password"
                          className="block text-sm font-bold text-[#0f172a]"
                        >
                          Mật khẩu (*)
                        </label>
                        <div className="relative mt-1.5">
                          <input
                            id="login-password"
                            type={showLoginPassword ? "text" : "password"}
                            required
                            autoComplete="current-password"
                            value={loginPassword}
                            onChange={(e) => setLoginPassword(e.target.value)}
                            aria-describedby={
                              fieldErrors.loginPassword
                                ? "login-password-error"
                                : undefined
                            }
                            placeholder="Nhập mật khẩu"
                            className="min-h-12 w-full rounded-xl border border-slate-300 bg-white pl-4 pr-11 text-sm text-[#0f172a]"
                          />
                          <button
                            type="button"
                            aria-label={
                              showLoginPassword ? "Ẩn mật khẩu" : "Hiện mật khẩu"
                            }
                            onClick={() => setShowLoginPassword((v) => !v)}
                            className="absolute right-1.5 top-1/2 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-lg text-slate-600 hover:bg-slate-100"
                          >
                            {showLoginPassword ? (
                              <EyeOff className="h-4 w-4" aria-hidden="true" />
                            ) : (
                              <Eye className="h-4 w-4" aria-hidden="true" />
                            )}
                          </button>
                        </div>
                        {fieldErrors.loginPassword && (
                          <p
                            id="login-password-error"
                            className="mt-1 text-xs font-semibold text-[#b91c1c]"
                          >
                            {fieldErrors.loginPassword}
                          </p>
                        )}
                      </div>

                      <button
                        type="submit"
                        disabled={submitting}
                        aria-busy={submitting}
                        className="inline-flex min-h-12 w-full items-center justify-center gap-2 rounded-xl bg-[#0f172a] px-5 py-3 text-sm font-bold text-white transition-colors hover:bg-slate-800 disabled:opacity-60"
                      >
                        {submitting ? (
                          <>
                            <Loader2
                              className="h-4 w-4 animate-spin"
                              aria-hidden="true"
                            />
                            <span>Đang đăng nhập...</span>
                          </>
                        ) : (
                          <span>Đăng nhập &amp; Cập nhật giá riêng</span>
                        )}
                      </button>
                    </form>
                  )}
                </div>
              )}
            </div>

            {/* RIGHT: CUSTOMER ORDER TRACKING PANEL */}
            <div className="lg:col-span-5">
              <CustomerOrdersPanel
                session={session}
                orders={myOrders}
                loading={loadingOrders}
                error={ordersError}
                onRefresh={() => loadOrders(session)}
                onOrderUpdated={(updated) =>
                  setMyOrders((prev) =>
                    prev.map((o) => (o.id === updated.id ? updated : o))
                  )
                }
                onSwitchToLogin={() => {
                  setAuthMode("login");
                  orderSectionRef.current?.scrollIntoView({ behavior: "smooth" });
                }}
              />
            </div>
          </div>
        </div>
      </section>
    </>
  );
}
