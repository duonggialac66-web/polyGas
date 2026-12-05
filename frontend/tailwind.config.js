/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{vue,js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        brand: {
          50: '#f0f9ff',
          100: '#e0f2fe',
          200: '#bae6fd',
          500: '#0ea5e9',
          600: '#0284c7',
          700: '#0369a1',
          800: '#075985',
          900: '#0c4a6e',
        },
        gas: {
          orange: '#f97316',
          amber: '#f59e0b',
          emerald: '#10b981',
          rose: '#f43f5e',
        },
        // ===== Token semantic cho cổng khách hàng (storefront) =====
        // Nguồn: design skill ui-ux-pro-max - palette "Logistics/Delivery"
        // (tracking blue + delivery orange), map về màu thương hiệu hiện có.
        shop: {
          primary: '#0284c7',
          'primary-dark': '#0369a1',
          'primary-soft': '#e0f2fe',
          accent: '#ea580c',
          'accent-dark': '#c2410c',
          'accent-soft': '#ffedd5',
          canvas: '#f8fafc',
          surface: '#eff6ff',
          ink: '#0f172a',
          muted: '#64748b',
          line: '#e2e8f0',
          'line-strong': '#bfdbfe',
          danger: '#dc2626',
          success: '#10b981',
        }
      },
      fontFamily: {
        sans: ['"Plus Jakarta Sans"', 'system-ui', '-apple-system', 'sans-serif'],
      }
    },
  },
  plugins: [],
}

