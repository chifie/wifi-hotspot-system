import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  base: '/admin/',
  plugins: [react(), tailwindcss()],
  server: {
    port: 5174,
    strictPort: true,
    // During development the backend runs separately on port 8080.
    proxy: { '/api': 'http://localhost:8080' },
  },
  test: { environment: 'jsdom', restoreMocks: true },
})
