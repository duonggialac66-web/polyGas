"use client";

import React, { useState } from "react";
import {
  AlertCircle,
  CheckCircle2,
  Clock,
  LogIn,
  PackageCheck,
  RefreshCw,
  Truck,
  XCircle,
} from "lucide-react";
import { cancelMyOrderClient } from "@/lib/api";
import { formatCurrencyVnd, formatDateTimeVi } from "@/lib/format";
import type { AuthSession, CustomerOrderResponse } from "@/lib/types";

interface CustomerOrdersPanelProps {
  session: AuthSession | null;
  orders: CustomerOrderResponse[];
  loading: boolean;
  error: string | null;
  onRefresh: () => void;
  onOrderUpdated: (updated: CustomerOrderResponse) => void;
  onSwitchToLogin: () => void;
}

function getStatusBadge(status: string, statusLabel?: string) {
  switch (status) {
    case "COMPLETED":
      return {
        label: statusLabel || "Hoàn thành",
        classes: "border-emerald-200 bg-[#ecfdf5] text-[#065f46]",
        Icon: CheckCircle2,
      };
    case "DELIVERING":
      return {
        label: statusLabel || "Đang giao",
        classes: "border-orange-200 bg-[#fff7ed] text-[#9a3412]",
        Icon: Truck,
      };
    case "ASSIGNED":
      return {
        label: statusLabel || "Đã điều phối",
        classes: "border-sky-200 bg-[#f0f9ff] text-[#0369a1]",
        Icon: PackageCheck,
      };
    case "CANCELLED":
      return {
        label: statusLabel || "Đã hủy",
        classes: "border-red-200 bg-[#fef2f2] text-[#b91c1c]",
        Icon: XCircle,
      };
    default:
      return {
        label: statusLabel || "Chờ điều phối",
        classes: "border-slate-300 bg-slate-100 text-slate-800",
        Icon: Clock,
      };
  }
}

export function CustomerOrdersPanel({
  session,
  orders,
  loading,
  error,
  onRefresh,
  onOrderUpdated,
  onSwitchToLogin,
}: CustomerOrdersPanelProps) {
  const [cancellingId, setCancellingId] = useState<string | null>(null);
  const [cancelReason, setCancelReason] = useState("");
  const [cancelError, setCancelError] = useState<string | null>(null);
  const [submittingCancel, setSubmittingCancel] = useState(false);

  async function handleConfirmCancel(orderId: string) {
    if (!session?.token) return;
    const trimmed = cancelReason.trim();
    if (trimmed.length < 5) {
      setCancelError("Vui lòng nhập lý do hủy tối thiểu 5 ký tự.");
      return;
    }
    setSubmittingCancel(true);
    setCancelError(null);
    try {
      const updated = await cancelMyOrderClient(session.token, orderId, trimmed);
      onOrderUpdated(updated);
      setCancellingId(null);
      setCancelReason("");
    } catch (err) {
      setCancelError(
        err instanceof Error ? err.message : "Không thể hủy đơn hàng này."
      );
    } finally {
      setSubmittingCancel(false);
    }
  }

  return (
    <aside
      id="theo-doi-don"
      aria-labelledby="orders-panel-heading"
      className="flex flex-col rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-7"
    >
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 pb-4">
        <div>
          <span className="font-mono text-xs font-bold uppercase tracking-wider text-[#0369a1]">
            Theo dõi trực tuyến
          </span>
          <h3
            id="orders-panel-heading"
            className="mt-1 text-xl font-extrabold text-[#0f172a]"
          >
            Lịch sử &amp; Trạng thái đơn gas
          </h3>
        </div>
        {session && (
          <button
            type="button"
            onClick={onRefresh}
            disabled={loading}
            className="inline-flex min-h-10 items-center gap-1.5 rounded-xl border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-bold text-[#0f172a] transition-colors hover:bg-slate-100 disabled:opacity-60"
          >
            <RefreshCw
              className={`h-3.5 w-3.5 ${loading ? "animate-spin" : ""}`}
              aria-hidden="true"
            />
            <span>Làm mới</span>
          </button>
        )}
      </div>

      {!session ? (
        <div className="mt-6 flex flex-1 flex-col justify-between rounded-2xl border border-dashed border-slate-300 bg-[#f8fafc] p-6">
          <div className="space-y-3">
            <h4 className="text-base font-bold text-[#0f172a]">
              Đăng nhập để xem đơn hàng &amp; bảng giá ưu đãi riêng
            </h4>
            <p className="text-sm leading-relaxed text-slate-600">
              Ngay sau khi hoàn tất biểu mẫu đặt gas bên cạnh, hệ thống tự động
              đăng nhập tài khoản Khách Hàng của bạn để theo dõi hành trình
              shipper, tên tài xế phụ trách và chi tiết từng đơn.
            </p>
            <ul className="space-y-1.5 text-sm text-slate-700">
              <li>• Theo dõi trạng thái: Chờ điều phối → Đang giao → Hoàn tất</li>
              <li>• Tự động áp dụng giá khách quen / giá sỉ khi đăng nhập</li>
              <li>• Cho phép hủy đơn trực tuyến khi đơn còn ở trạng thái Chờ điều phối</li>
            </ul>
          </div>
          <button
            type="button"
            onClick={onSwitchToLogin}
            className="mt-6 inline-flex min-h-11 items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-bold text-[#0f172a] transition-colors hover:bg-slate-100"
          >
            <LogIn className="h-4 w-4 text-[#0369a1]" aria-hidden="true" />
            <span>Đã có tài khoản? Đăng nhập ngay</span>
          </button>
        </div>
      ) : (
        <div className="mt-5 space-y-4">
          {error && (
            <div
              role="alert"
              className="flex items-start gap-2.5 rounded-xl border border-red-200 bg-[#fef2f2] p-3.5 text-sm text-[#b91c1c]"
            >
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
              <span>{error}</span>
            </div>
          )}

          {loading && orders.length === 0 ? (
            <div className="space-y-3" aria-busy="true" aria-label="Đang tải đơn hàng">
              <div className="h-28 animate-pulse rounded-2xl bg-slate-100" />
              <div className="h-28 animate-pulse rounded-2xl bg-slate-100" />
            </div>
          ) : orders.length === 0 ? (
            <div className="rounded-2xl border border-slate-200 bg-[#f8fafc] p-6 text-center">
              <p className="text-base font-bold text-[#0f172a]">
                Bạn chưa có đơn đặt gas nào
              </p>
              <p className="mt-1 text-sm text-slate-600">
                Chọn loại bình gas ở bảng giá phía trên và nhấn &ldquo;Xác nhận đặt
                gas&rdquo; để nhận giao tận bếp sau 15–30 phút.
              </p>
            </div>
          ) : (
            <div className="max-h-[34rem] space-y-3.5 overflow-y-auto pr-1">
              {orders.map((order) => {
                const badge = getStatusBadge(order.status, order.statusLabel);
                const BadgeIcon = badge.Icon;
                const isPending = order.status === "PENDING";
                const isCancellingThis = cancellingId === order.id;

                return (
                  <article
                    key={order.id}
                    className="rounded-2xl border border-slate-200 bg-[#f8fafc] p-4"
                  >
                    <div className="flex flex-wrap items-start justify-between gap-2">
                      <div>
                        <p className="font-mono text-sm font-extrabold text-[#0f172a]">
                          #{order.orderCode}
                        </p>
                        <p className="text-xs text-slate-600">
                          {formatDateTimeVi(order.createdAt)}
                        </p>
                      </div>
                      <span
                        className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-xs font-bold ${badge.classes}`}
                      >
                        <BadgeIcon className="h-3.5 w-3.5" aria-hidden="true" />
                        <span>{badge.label}</span>
                      </span>
                    </div>

                    <ul className="mt-3 space-y-1 border-t border-slate-200 pt-2.5 text-sm text-slate-700">
                      {order.items?.map((item) => (
                        <li
                          key={item.id || `${item.inventoryId}-${item.containerType}`}
                          className="flex items-center justify-between gap-2"
                        >
                          <span>
                            {item.containerType} × <strong>{item.quantity}</strong>
                          </span>
                          <span className="font-mono font-semibold tabular-nums text-[#0f172a]">
                            {formatCurrencyVnd(item.subtotal)}
                          </span>
                        </li>
                      ))}
                    </ul>

                    <div className="mt-3 flex flex-wrap items-center justify-between gap-2 border-t border-slate-200 pt-2.5 text-xs text-slate-600">
                      <span className="min-w-0 flex-1 truncate">
                        Giao tới: {order.deliveryAddress}
                      </span>
                      <span className="font-mono text-sm font-extrabold tabular-nums text-[#0f172a]">
                        {formatCurrencyVnd(order.totalAmount)}
                      </span>
                    </div>

                    {order.assignedDriverName && (
                      <p className="mt-2 text-xs font-semibold text-[#0369a1]">
                        Shipper phụ trách: {order.assignedDriverName}
                      </p>
                    )}

                    {order.cancelReason && (
                      <p className="mt-2 text-xs text-[#b91c1c]">
                        Lý do hủy: {order.cancelReason}
                      </p>
                    )}

                    {isPending && !isCancellingThis && (
                      <div className="mt-3">
                        <button
                          type="button"
                          onClick={() => {
                            setCancellingId(order.id);
                            setCancelReason("");
                            setCancelError(null);
                          }}
                          className="inline-flex min-h-9 items-center rounded-lg border border-red-200 bg-white px-3 py-1.5 text-xs font-bold text-[#b91c1c] transition-colors hover:bg-red-50"
                        >
                          Hủy đơn hàng này
                        </button>
                      </div>
                    )}

                    {isPending && isCancellingThis && (
                      <div className="mt-3 space-y-2 rounded-xl border border-red-200 bg-white p-3">
                        <label
                          htmlFor={`cancel-reason-${order.id}`}
                          className="block text-xs font-bold text-[#0f172a]"
                        >
                          Nhập lý do hủy đơn (*)
                        </label>
                        <input
                          id={`cancel-reason-${order.id}`}
                          type="text"
                          value={cancelReason}
                          onChange={(e) => setCancelReason(e.target.value)}
                          placeholder="Ví dụ: Đặt nhầm loại bình 12kg"
                          className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-[#0f172a]"
                        />
                        {cancelError && (
                          <p role="alert" className="text-xs font-semibold text-[#b91c1c]">
                            {cancelError}
                          </p>
                        )}
                        <div className="flex flex-wrap gap-2">
                          <button
                            type="button"
                            disabled={submittingCancel}
                            onClick={() => handleConfirmCancel(order.id)}
                            className="inline-flex min-h-9 items-center rounded-lg bg-[#b91c1c] px-3 py-1.5 text-xs font-bold text-white hover:bg-red-800 disabled:opacity-60"
                          >
                            {submittingCancel ? "Đang hủy..." : "Xác nhận hủy đơn"}
                          </button>
                          <button
                            type="button"
                            disabled={submittingCancel}
                            onClick={() => setCancellingId(null)}
                            className="inline-flex min-h-9 items-center rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-100"
                          >
                            Giữ lại đơn
                          </button>
                        </div>
                      </div>
                    )}
                  </article>
                );
              })}
            </div>
          )}
        </div>
      )}
    </aside>
  );
}
