import { defineConfig } from 'vite';

export default defineConfig({
  server: {
    proxy: {
      '/api': process.env.BANK_GATEWAY_URL || 'http://127.0.0.1:8080',
    },
  },
  esbuild: { jsx: 'automatic' },
});
