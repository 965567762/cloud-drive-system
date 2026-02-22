/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{vue,js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        primary: {
          DEFAULT: '#1890ff',
          dark: '#096dd9',
          light: '#40a9ff',
        },
        background: {
          DEFAULT: '#f5f7fa',
          card: '#ffffff',
        },
        text: {
          DEFAULT: '#303133',
          secondary: '#606266',
          muted: '#909399',
        },
        success: '#67c23a',
        warning: '#e6a23c',
        danger: '#f56c6c',
      },
      fontFamily: {
        sans: ['PingFang-SC', 'Microsoft YaHei', 'sans-serif'],
      },
    },
  },
  plugins: [
    require('tailwindcss-animate'),
  ],
}
