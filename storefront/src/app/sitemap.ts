import type { MetadataRoute } from "next";
import { FALLBACK_CATALOG, fetchServerCatalog } from "@/lib/catalog";
import { slugifyCylinder } from "@/lib/format";
import { SITE_URL } from "@/lib/seo";

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const { items } = await fetchServerCatalog().catch(() => ({
    items: FALLBACK_CATALOG,
    isLive: false,
  }));

  const catalogEntries: MetadataRoute.Sitemap = items.map((item) => ({
    url: `${SITE_URL}/san-pham/${slugifyCylinder(item.containerType)}`,
    lastModified: new Date(),
    changeFrequency: "daily",
    priority: 0.85,
  }));

  return [
    {
      url: SITE_URL,
      lastModified: new Date(),
      changeFrequency: "daily",
      priority: 1,
    },
    {
      url: `${SITE_URL}/an-toan-su-dung-gas`,
      lastModified: new Date(),
      changeFrequency: "weekly",
      priority: 0.8,
    },
    ...catalogEntries,
  ];
}
