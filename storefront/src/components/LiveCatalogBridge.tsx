import React from "react";
import { fetchServerCatalog } from "@/lib/catalog";
import { StorefrontWorkspace } from "@/components/StorefrontWorkspace";

export async function LiveCatalogBridge() {
  const { items, isLive } = await fetchServerCatalog();
  return <StorefrontWorkspace initialItems={items} initialIsLive={isLive} />;
}

export function CatalogWorkspaceSkeleton() {
  return (
    <section
      aria-busy="true"
      aria-label="Đang tải bảng giá gas chính hãng"
      className="bg-[#f8fafc] py-16 sm:py-20"
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="h-8 w-80 animate-pulse rounded-xl bg-slate-200" />
        <div className="mt-3 h-5 w-96 max-w-full animate-pulse rounded-lg bg-slate-200" />
        <div className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {[1, 2, 3, 4].map((slot) => (
            <div
              key={slot}
              className="h-96 animate-pulse rounded-3xl border border-slate-200 bg-white p-5"
            />
          ))}
        </div>
      </div>
    </section>
  );
}
