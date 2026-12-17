import type { Config } from "tailwindcss";

const config: Config = {
  content: ["./src/**/*.{js,ts,jsx,tsx,mdx}"],
  theme: {
    extend: {
      colors: {
        brand: {
          50: "#fff5f1",
          100: "#fde8e1",
          200: "#fbd0c2",
          500: "#d45531",
          600: "#b83b1d",
          700: "#942d15",
          950: "#3d1208",
        },
        espresso: {
          700: "#382b22",
          800: "#261d17",
          900: "#1c1510",
          950: "#140f0c",
        },
        cream: {
          50: "#faf7f2",
          100: "#f4ede2",
          200: "#e8dccb",
        },
      },
    },
  },
  plugins: [],
};

export default config;
