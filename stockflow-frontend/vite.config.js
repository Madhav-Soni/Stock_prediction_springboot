import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const authTarget = env.AUTH_PROXY_TARGET || 'http://localhost:8081';
  const inventoryTarget = env.INVENTORY_PROXY_TARGET || 'http://localhost:8082';
  const predictionTarget = env.PREDICTION_PROXY_TARGET || 'http://localhost:8083';

  return {
    plugins: [react()],
    server: {
      port: 5173,
      proxy: {
        '/auth-api': {
          target: authTarget,
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/auth-api/, '')
        },
        '/inventory-api': {
          target: inventoryTarget,
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/inventory-api/, '')
        },
        '/prediction-api': {
          target: predictionTarget,
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/prediction-api/, '')
        }
      }
    }
  };
});
