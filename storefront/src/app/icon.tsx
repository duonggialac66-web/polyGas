import { ImageResponse } from "next/og";

export const size = {
  width: 48,
  height: 48,
};

export const contentType = "image/png";

export default function Icon() {
  return new ImageResponse(
    (
      <div
        style={{
          width: "100%",
          height: "100%",
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          borderRadius: 12,
          background: "#0f172a",
          border: "2px solid #c2410c",
        }}
      >
        <svg
          width="28"
          height="28"
          viewBox="0 0 24 24"
          fill="none"
          xmlns="http://www.w3.org/2000/svg"
        >
          <path
            d="M12 2C12 2 6.5 7.7 6.5 13.1C6.5 16.9 9 20.5 12 21.5C15 20.5 17.5 16.9 17.5 13.1C17.5 7.7 12 2 12 2Z"
            fill="#fb923c"
          />
          <path
            d="M12 10.5C12 10.5 9.6 13.1 9.6 15.6C9.6 17.3 10.7 18.8 12 19.3C13.3 18.8 14.4 17.3 14.4 15.6C14.4 13.1 12 10.5 12 10.5Z"
            fill="#ffffff"
          />
        </svg>
      </div>
    ),
    { ...size }
  );
}
