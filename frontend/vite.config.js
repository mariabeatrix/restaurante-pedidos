import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
import { resolve } from "node:path";
import { fileURLToPath } from "node:url";

const raiz = fileURLToPath(new URL(".", import.meta.url));

export default defineConfig({
  plugins: [react()],
  server: { host: true, port: 3000 },
  build: {
    rollupOptions: {
      input: {
        cliente: resolve(raiz, "index.html"),
        funcionario: resolve(raiz, "funcionario.html"),
      },
    },
  },
});