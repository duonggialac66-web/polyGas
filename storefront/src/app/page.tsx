import React, { Suspense } from "react";
import { Navbar } from "@/components/Navbar";
import { HeroSection } from "@/components/HeroSection";
import {
  CatalogWorkspaceSkeleton,
  LiveCatalogBridge,
} from "@/components/LiveCatalogBridge";
import { SafetyGuaranteeSection } from "@/components/SafetyGuaranteeSection";
import { SocialProofAndFaq } from "@/components/SocialProofAndFaq";
import { Footer } from "@/components/Footer";

export default function HomePage() {
  return (
    <div className="flex min-h-dvh flex-col">
      <Navbar />
      <main id="main-content" className="flex-1">
        <HeroSection />
        <Suspense fallback={<CatalogWorkspaceSkeleton />}>
          <LiveCatalogBridge />
        </Suspense>
        <SafetyGuaranteeSection />
        <SocialProofAndFaq />
      </main>
      <Footer />
    </div>
  );
}
