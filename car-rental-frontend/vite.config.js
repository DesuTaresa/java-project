import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    // Matches FRONTEND_ORIGIN=http://localhost:5173 configured on Tomcat CorsFilter
    port: 5173,
    strictPort: true,
  },
});
