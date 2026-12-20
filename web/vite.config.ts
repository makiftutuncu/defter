import tailwindcss from "@tailwindcss/vite"
import react from "@vitejs/plugin-react"
import { playwright } from "@vitest/browser-playwright"
import { defineConfig } from "vitest/config"

export default defineConfig({
  plugins: [react(), tailwindcss()],
  optimizeDeps: { include: ["i18next", "react-i18next", "@tanstack/react-router", "react-dom/client"] },
  server: {
    proxy: { "/api": "http://127.0.0.1:8080" },
    fs: { allow: [".", "../shared"] },
  },
  test: {
    browser: {
      enabled: true,
      provider: playwright(),
      headless: true,
      instances: [{ browser: "chromium" }],
    },
  },
})
