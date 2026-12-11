import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";

// Le client n'appelle que la Gateway ; son adresse est fixée à la construction (VITE_API_URL)
export default defineConfig({
  plugins: [react()],
  server: { port: 3000, strictPort: true },
  test: {
    environment: "jsdom",
    setupFiles: "./src/test/setup.js",
    globals: true,
    css: false,
  },
});
