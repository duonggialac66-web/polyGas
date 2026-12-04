import React from "react";

export function PolyGasLogo({ className = "h-9 w-9" }: { className?: string }) {
  return (
    <svg
      className={className}
      viewBox="0 0 40 40"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <rect width="40" height="40" rx="10" fill="#0F172A" />
      <rect
        x="1"
        y="1"
        width="38"
        height="38"
        rx="9"
        stroke="#C2410C"
        strokeWidth="1.5"
      />
      <path
        d="M20 7.5C20 7.5 11.5 16.1 11.5 23.6C11.5 29.1 15.2 33 20 33C24.8 33 28.5 29.1 28.5 23.6C28.5 16.1 20 7.5 20 7.5Z"
        fill="#FB923C"
      />
      <path
        d="M20 17.2C20 17.2 16 21.6 16 25.4C16 28.1 17.8 30.2 20 30.2C22.2 30.2 24 28.1 24 25.4C24 21.6 20 17.2 20 17.2Z"
        fill="#FFFFFF"
      />
    </svg>
  );
}

export function CylinderIllustration({
  containerType,
  className = "h-28 w-24",
}: {
  containerType: string;
  className?: string;
}) {
  const lower = containerType.toLowerCase();

  if (lower.includes("mini") || lower.includes("lon")) {
    return (
      <svg
        className={className}
        viewBox="0 0 96 112"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-hidden="true"
      >
        <ellipse cx="48" cy="100" rx="22" ry="5" fill="#CBD5E1" />
        <rect x="30" y="34" width="36" height="62" rx="6" fill="#047857" />
        <rect x="30" y="34" width="12" height="62" rx="4" fill="#059669" />
        <path
          d="M32 34C32 25 38 22 48 22C58 22 64 25 64 34H32Z"
          fill="#065F46"
        />
        <rect x="44" y="13" width="8" height="10" rx="2" fill="#94A3B8" />
        <rect x="40" y="10" width="16" height="4" rx="1.5" fill="#C2410C" />
        <rect x="35" y="48" width="26" height="16" rx="3" fill="#FFFFFF" />
        <path
          d="M48 51C48 51 44 55.2 44 58C44 60.2 45.8 62 48 62C50.2 62 52 60.2 52 58C52 55.2 48 51 48 51Z"
          fill="#C2410C"
        />
      </svg>
    );
  }

  if (lower.includes("45")) {
    return (
      <svg
        className={className}
        viewBox="0 0 96 112"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-hidden="true"
      >
        <ellipse cx="48" cy="103" rx="26" ry="5.5" fill="#CBD5E1" />
        <rect x="27" y="95" width="42" height="7" rx="3" fill="#0F172A" />
        <rect x="24" y="24" width="48" height="72" rx="14" fill="#0369A1" />
        <rect x="24" y="24" width="17" height="72" rx="10" fill="#0284C7" />
        <path
          d="M33 24V15C33 12 36 10 40 10H56C60 10 63 12 63 15V24"
          stroke="#0F172A"
          strokeWidth="4.5"
          strokeLinecap="round"
        />
        <rect x="44" y="14" width="8" height="10" rx="2" fill="#F59E0B" />
        <circle cx="48" cy="14" r="4" fill="#C2410C" />
        <rect x="31" y="44" width="34" height="22" rx="4" fill="#FFFFFF" />
        <text
          x="48"
          y="59"
          textAnchor="middle"
          fill="#0F172A"
          fontSize="11"
          fontWeight="800"
          fontFamily="sans-serif"
        >
          45 KG
        </text>
      </svg>
    );
  }

  const isRed = lower.includes("đỏ") || lower.includes("do");
  const bodyColor = isRed ? "#B91C1C" : "#475569";
  const highlightColor = isRed ? "#DC2626" : "#64748B";
  const baseColor = isRed ? "#7F1D1D" : "#1E293B";

  return (
    <svg
      className={className}
      viewBox="0 0 96 112"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <ellipse cx="48" cy="102" rx="27" ry="5.5" fill="#CBD5E1" />
      <rect x="27" y="92" width="42" height="8" rx="3.5" fill={baseColor} />
      <rect x="21" y="30" width="54" height="64" rx="18" fill={bodyColor} />
      <rect x="21" y="30" width="20" height="64" rx="12" fill={highlightColor} />
      <path
        d="M32 30V18C32 14.5 35 12 39 12H57C61 12 64 14.5 64 18V30"
        stroke="#0F172A"
        strokeWidth="5"
        strokeLinecap="round"
      />
      <rect x="44" y="19" width="8" height="11" rx="2" fill="#D97706" />
      <rect x="40" y="17" width="16" height="4" rx="2" fill="#047857" />
      <rect x="31" y="47" width="34" height="22" rx="4" fill="#FFFFFF" />
      <text
        x="48"
        y="62"
        textAnchor="middle"
        fill="#0F172A"
        fontSize="11"
        fontWeight="800"
        fontFamily="sans-serif"
      >
        12 KG
      </text>
    </svg>
  );
}
