import animate from 'tailwindcss-animate';

/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        jit: {
          red: '#A51E17',
          'red-hover': '#8B1812',
          'red-light': '#FDF2F2',
          'red-subtle': '#F8D7DA',
        },
        academic: {
          bg: '#F7F7F4',
          surface: '#FFFFFF',
          'surface-subtle': '#E5E5E2',
          border: '#E2E2DE',
          text: '#454746',
          'text-muted': '#737775',
          'text-heading': '#1E1F20',
          green: '#88BD2F',
          'green-dark': '#285B36',
          'green-light': '#F0F7E6',
        }
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'sans-serif'],
        heading: ['Outfit', 'Inter', 'sans-serif'],
      },
      boxShadow: {
        // The UI was written with these Tailwind v4 names; v3 has no such utilities, so the
        // shadows silently did not render until they were defined here.
        '2xs': '0 1px 0 0 rgb(0 0 0 / 0.05)',
        'xs': '0 1px 2px 0 rgb(0 0 0 / 0.05)',
        'card': '0 1px 3px 0 rgba(0, 0, 0, 0.04), 0 1px 2px -1px rgba(0, 0, 0, 0.04)',
        'card-hover': '0 4px 6px -1px rgba(0, 0, 0, 0.07), 0 2px 4px -2px rgba(0, 0, 0, 0.05)',
        'pop': '0 12px 32px -8px rgba(30, 31, 32, 0.18), 0 4px 10px -4px rgba(30, 31, 32, 0.08)',
      },
      borderWidth: {
        3: '3px',
      },
      backdropBlur: {
        xs: '2px',
      },
    },
  },
  // Powers the `animate-in fade-in zoom-in-95 slide-in-from-*` classes used across the UI.
  plugins: [animate],
}
