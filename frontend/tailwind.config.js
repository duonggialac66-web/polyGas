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
          orange: '#f37021',
          amber: '#f59e0b',
          emerald: '#10b981',
          rose: '#f43f5e',
        },
        // ===== Token semantic cho cổng khách hàng (/shop) =====
        // Ngôn ngữ công nghiệp cứng cáp: Cam FPT (#f37021 / #c2410c) + Thép Carbon (#0b0f17) + Nền thép sáng (#f3f5f8)
        shop: {
          canvas: '#f3f5f8',
          surface: '#ffffff',
          panel: '#ffffff',
          'panel-2': '#e7ecf2',
          cream: '#ffffff',
          ink: '#0b0f17',
          muted: '#334155',
          faint: '#475569',
          line: 'rgba(11, 15, 23, 0.14)',
          'line-strong': 'rgba(11, 15, 23, 0.34)',
          primary: '#c2410c',
          'primary-dark': '#9a3412',
          'primary-soft': 'rgba(243, 112, 33, 0.14)',
          accent: '#0056a8',
          'accent-dark': '#003e7a',
          'accent-soft': 'rgba(0, 86, 168, 0.12)',
          danger: '#b91c1c',
          success: '#047857',
          pop: '#f37021',
          sky: '#e2e8f0',
          sand: '#ff8a3d',
          lime: '#f59e0b',
          citrus: '#f37021',
          violet: '#0056a8',
        }
      },
      fontFamily: {
        sans: ['"Plus Jakarta Sans"', 'system-ui', '-apple-system', 'sans-serif'],
        // Type scale cổng khách hàng: Chakra Petch cứng cáp + Be Vietnam Pro sắc nét + JetBrains Mono thông số
        display: ['"Chakra Petch"', '"Be Vietnam Pro"', 'system-ui', 'sans-serif'],
        cond: ['"Chakra Petch"', '"Be Vietnam Pro"', 'system-ui', 'sans-serif'],
        body: ['"Be Vietnam Pro"', 'system-ui', '-apple-system', 'sans-serif'],
        studio: ['"JetBrains Mono"', 'monospace'],
      },
      borderRadius: {
        chunk: '4px',
      },
      transitionTimingFunction: {
        shop: 'cubic-bezier(0.16, 1, 0.3, 1)',
        camera: 'cubic-bezier(0.65, 0, 0.35, 1)',
      }
    },
  },
  plugins: [],
}
