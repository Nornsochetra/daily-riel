import type { Config } from "tailwindcss";

export default {
  content: ["./src/**/*.{js,ts,jsx,tsx,mdx}"],
  theme: {
    extend: {
      colors: {
        primary: {
          50: "#edf8f2",
          100: "#d4efe0",
          200: "#a9dfc6",
          300: "#76c9a8",
          400: "#46ac88",
          500: "#298f71",
          600: "#1b715a",
          700: "#165b49",
          800: "#16493d",
          900: "#10382f",
        },
      },
      fontFamily: {
        sans: ["Inter", "Noto Sans Khmer", "system-ui", "sans-serif"],
      },
    },
  },
  plugins: [],
} satisfies Config;
