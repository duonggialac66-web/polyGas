import type { Metadata } from "next";
import React, { Suspense } from "react";
import Link from "next/link";
import { notFound } from "next/navigation";
import {
  ArrowLeft,
  CheckCircle2,
  Flame,
  Package,
  PhoneCall,
  QrCode,
  Scale,
  ShieldCheck,
  Wallet,
} from "lucide-react";
import { Navbar } from "@/components/Navbar";
import { Footer } from "@/components/Footer";
import { CylinderIllustration } from "@/components/CylinderGraphic";
import {
  FALLBACK_CATALOG,
  fetchServerCatalog,
  findCatalogItemBySlugOrId,
} from "@/lib/catalog";
import {
  formatCurrencyVnd,
  getCylinderSpecs,
  slugifyCylinder,
} from "@/lib/format";
import { BRAND_HOTLINE, BRAND_HOTLINE_TEL, SITE_URL } from "@/lib/seo";

export async function generateStaticParams() {
  return FALLBACK_CATALOG.map((item) => ({
    slug: slugifyCylinder(item.containerType),
  }));
}

export async function generateMetadata({
  params,
}: {
  params: Promise<{ slug: string }>;
}): Promise<Metadata> {
  const { slug } = await params;
  const fallbackMatch = findCatalogItemBySlugOrId(FALLBACK_CATALOG, slug);
  const titleName = fallbackMatch ? fallbackMatch.containerType : "Sản phẩm Gas Chính Hãng";
  const priceText = fallbackMatch
    ? formatCurrencyVnd(fallbackMatch.effectivePrice)
    : "Giá cạnh tranh";

  return {
    title: `${titleName} — Giá Tham Khảo ${priceText} | Giao 15–30 Phút`,
    description: fallbackMatch
      ? `${fallbackMatch.containerType} chính hãng PolyGas (${fallbackMatch.description}). Giao lắp tận bếp 15–30 phút, cân đủ ký tại nhà, 0đ thanh toán trước.`
      : "Đặt bình gas chính hãng PolyGas — tem QR niêm phong, cân đối chứng tận nhà, thử rò rỉ miễn phí.",
    alternates: {
      canonical: `/san-pham/${slug}`,
    },
    openGraph: {
      title: `${titleName} Chính Hãng PolyGas`,
      description: `Giá tham khảo từ ${priceText}. Giao lắp tận nơi 15–30 phút, trả tiền mặt hoặc VietQR sau khi kiểm tra đủ ký.`,
      url: `${SITE_URL}/san-pham/${slug}`,
    },
  };
}

async function ProductDetailContent({ slug }: { slug: string }) {
  const { items, isLive } = await fetchServerCatalog();
  const product = findCatalogItemBySlugOrId(items, slug);

  if (!product) {
    notFound();
  }

  const specs = getCylinderSpecs(product.containerType);
  const canonicalSlug = slugifyCylinder(product.containerType);
  const related = items.filter((i) => i.inventoryId !== product.inventoryId);

  const productJsonLd = {
    "@context": "https://schema.org",
    "@graph": [
      {
        "@type": "BreadcrumbList",
        itemListElement: [
          {
            "@type": "ListItem",
            position: 1,
            name: "Trang chủ PolyGas",
            item: SITE_URL,
          },
          {
            "@type": "ListItem",
            position: 2,
            name: product.containerType,
            item: `${SITE_URL}/san-pham/${canonicalSlug}`,
          },
        ],
      },
      {
        "@type": "Product",
        name: `${product.containerType} Chính Hãng PolyGas`,
        description: product.description || specs.suitableFor,
        brand: {
          "@type": "Brand",
          name: "PolyGas",
        },
        sku: canonicalSlug,
        offers: {
          "@type": "Offer",
          url: `${SITE_URL}/san-pham/${canonicalSlug}`,
          priceCurrency: "VND",
          price: Math.round(product.effectivePrice),
          availability: product.inStock
            ? "https://schema.org/InStock"
            : "https://schema.org/OutOfStock",
        },
      },
    ],
  };

  return (
    <>
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(productJsonLd) }}
      />

      <section className="bg-[#0f172a] py-10 text-white sm:py-14">
        <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
          <nav aria-label="Breadcrumb" className="text-xs text-slate-300">
            <ol className="flex flex-wrap items-center gap-2">
              <li>
                <Link href="/" className="hover:text-white hover:underline">
                  Trang chủ
                </Link>
              </li>
              <li aria-hidden="true">/</li>
              <li>
                <Link
                  href="/#bang-gia"
                  className="hover:text-white hover:underline"
                >
                  Bảng giá gas
                </Link>
              </li>
              <li aria-hidden="true">/</li>
              <li className="font-bold text-white">{product.containerType}</li>
            </ol>
          </nav>

          <Link
            href="/#bang-gia"
            className="mt-4 inline-flex items-center gap-2 text-sm font-semibold text-emerald-300 hover:text-emerald-200"
          >
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            Xem lại toàn bộ bảng giá gas
          </Link>
        </div>
      </section>

      <section className="py-12 sm:py-16">
        <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
          <div className="grid gap-8 rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-10 lg:grid-cols-12">
            <div className="flex flex-col items-center justify-center rounded-2xl border border-slate-100 bg-[#f8fafc] p-8 lg:col-span-5">
              <CylinderIllustration
                containerType={product.containerType}
                className="h-56 w-48"
              />
              <span
                className={`mt-6 inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-xs font-bold ${
                  product.inStock
                    ? "bg-[#ecfdf5] text-[#065f46]"
                    : "bg-red-50 text-[#b91c1c]"
                }`}
              >
                <Package className="h-3.5 w-3.5" aria-hidden="true" />
                {isLive
                  ? product.inStock
                    ? `Kho PolyGas sẵn sàng ${product.availableFullQuantity} bình`
                    : "Tạm hết hàng tại kho"
                  : "Trạng thái kho cập nhật trực tiếp khi đặt đơn"}
              </span>
            </div>

            <div className="space-y-6 lg:col-span-7">
              <div>
                <p className="text-xs font-bold uppercase tracking-wider text-[#0369a1]">
                  Bình gas kiểm định an toàn PolyGas
                </p>
                <h1 className="mt-1 text-3xl font-extrabold text-[#0f172a] sm:text-4xl">
                  {product.containerType}
                </h1>
                <p className="mt-3 text-base leading-relaxed text-slate-600">
                  {product.description || specs.suitableFor}
                </p>
              </div>

              <div className="rounded-2xl border border-slate-200 bg-[#f8fafc] p-5">
                <span className="text-xs font-bold uppercase tracking-wide text-slate-600">
                  Giá tham khảo bán lẻ từ
                </span>
                <div className="mt-1 flex flex-wrap items-baseline gap-3">
                  <span className="font-mono text-3xl font-extrabold tabular-nums text-[#0f172a] sm:text-4xl">
                    {formatCurrencyVnd(product.effectivePrice)}
                  </span>
                  <span className="rounded-lg bg-[#fff7ed] px-2.5 py-1 text-xs font-bold text-[#9a3412]">
                    0đ trả trước — VietQR / Tiền mặt
                  </span>
                </div>
                <p className="mt-2 text-xs text-slate-600">
                  Khách quen hộ gia đình và Quán ăn/Nhà hàng khi đăng nhập sẽ
                  được áp dụng bảng giá ưu đãi riêng.
                </p>
              </div>

              <dl className="grid gap-3 border-t border-slate-200 pt-5 text-sm sm:grid-cols-2">
                <div>
                  <dt className="font-semibold text-slate-500">Trọng lượng &amp; Quy cách</dt>
                  <dd className="mt-0.5 font-bold text-[#0f172a]">
                    {specs.weightLabel}
                  </dd>
                </div>
                <div>
                  <dt className="font-semibold text-slate-500">Chuẩn đầu van</dt>
                  <dd className="mt-0.5 font-bold text-[#0f172a]">
                    {specs.valveType}
                  </dd>
                </div>
                <div>
                  <dt className="font-semibold text-slate-500">Đối tượng phù hợp</dt>
                  <dd className="mt-0.5 font-bold text-[#0f172a]">
                    {specs.suitableFor}
                  </dd>
                </div>
                <div>
                  <dt className="font-semibold text-slate-500">Thời gian giao lắp</dt>
                  <dd className="mt-0.5 font-bold text-[#047857]">
                    {specs.deliverySla}
                  </dd>
                </div>
              </dl>

              <div className="grid gap-3 pt-2 sm:grid-cols-3">
                <div className="flex items-center gap-2 rounded-xl border border-slate-200 p-3 text-xs font-semibold text-slate-700">
                  <QrCode className="h-4 w-4 shrink-0 text-[#0369a1]" aria-hidden="true" />
                  <span>Nguyên tem màng co &amp; QR</span>
                </div>
                <div className="flex items-center gap-2 rounded-xl border border-slate-200 p-3 text-xs font-semibold text-slate-700">
                  <Scale className="h-4 w-4 shrink-0 text-[#047857]" aria-hidden="true" />
                  <span>Cân đối chứng đủ ký</span>
                </div>
                <div className="flex items-center gap-2 rounded-xl border border-slate-200 p-3 text-xs font-semibold text-slate-700">
                  <Wallet className="h-4 w-4 shrink-0 text-[#c2410c]" aria-hidden="true" />
                  <span>Kiểm tra rò rỉ miễn phí</span>
                </div>
              </div>

              <div className="flex flex-col gap-3 pt-2 sm:flex-row">
                <Link
                  href={`/?chon=${canonicalSlug}#dat-gas`}
                  className="inline-flex min-h-13 flex-1 items-center justify-center gap-2 rounded-xl bg-[#c2410c] px-6 py-3 text-base font-bold text-white shadow-sm transition-colors hover:bg-[#9a3412]"
                >
                  <Flame className="h-5 w-5" aria-hidden="true" />
                  <span>Đặt {product.containerType} ngay</span>
                </Link>
                <a
                  href={BRAND_HOTLINE_TEL}
                  className="inline-flex min-h-13 items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-5 py-3 text-sm font-bold text-[#0f172a] hover:bg-slate-100"
                >
                  <PhoneCall className="h-4 w-4 text-[#c2410c]" aria-hidden="true" />
                  <span>Tư vấn: {BRAND_HOTLINE}</span>
                </a>
              </div>
            </div>
          </div>

          {/* Safety highlights */}
          <div className="mt-10 rounded-3xl border border-slate-200 bg-white p-6 sm:p-8">
            <h2 className="flex items-center gap-2 text-xl font-extrabold text-[#0f172a]">
              <ShieldCheck className="h-6 w-6 text-[#047857]" aria-hidden="true" />
              Cam kết 100% khi giao {product.containerType} tận nhà
            </h2>
            <ul className="mt-4 grid gap-3 text-sm text-slate-700 sm:grid-cols-2">
              {[
                "Cân lại trực tiếp tại nhà bằng cân điện tử của shipper để đối chiếu đủ kg.",
                "Kiểm tra hạn kiểm định vỏ bình còn hiệu lực và tem màng co chống sang chiết.",
                "Vệ sinh họng bếp, thay gioăng cao su miễn phí nếu có dấu hiệu lão hóa.",
                "Thử kín van và dây dẫn an toàn trước khi xuất phiếu & nhận tiền.",
              ].map((line) => (
                <li key={line} className="flex items-start gap-2.5">
                  <CheckCircle2
                    className="mt-0.5 h-5 w-5 shrink-0 text-[#047857]"
                    aria-hidden="true"
                  />
                  <span>{line}</span>
                </li>
              ))}
            </ul>
          </div>

          {/* Related cylinders */}
          {related.length > 0 && (
            <div className="mt-12">
              <h2 className="text-xl font-extrabold text-[#0f172a]">
                Các loại bình gas khác tại kho PolyGas
              </h2>
              <div className="mt-5 grid gap-5 sm:grid-cols-3">
                {related.map((item) => (
                  <Link
                    key={item.inventoryId}
                    href={`/san-pham/${slugifyCylinder(item.containerType)}`}
                    className="flex items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-4 transition-colors hover:border-slate-300"
                  >
                    <div>
                      <p className="font-bold text-[#0f172a]">
                        {item.containerType}
                      </p>
                      <p className="mt-1 font-mono text-sm font-extrabold text-[#c2410c]">
                        {formatCurrencyVnd(item.effectivePrice)}
                      </p>
                    </div>
                    <span className="rounded-lg bg-slate-100 px-3 py-1.5 text-xs font-bold text-[#0f172a]">
                      Xem chi tiết
                    </span>
                  </Link>
                ))}
              </div>
            </div>
          )}
        </div>
      </section>
    </>
  );
}

export default async function ProductDetailPage({
  params,
}: {
  params: Promise<{ slug: string }>;
}) {
  const { slug } = await params;

  return (
    <div className="flex min-h-dvh flex-col bg-[#f8fafc]">
      <Navbar />
      <main id="main-content" className="flex-1">
        <Suspense
          fallback={
            <div className="mx-auto max-w-6xl px-4 py-16">
              <div className="h-96 animate-pulse rounded-3xl bg-white" />
            </div>
          }
        >
          <ProductDetailContent slug={slug} />
        </Suspense>
      </main>
      <Footer />
    </div>
  );
}
