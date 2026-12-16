import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // Las peticiones a /api/... se reenvían al backend (Spring Boot).
    // Así frontend y backend comparten origen: la cookie de sesión y el
    // token CSRF funcionan sin habilitar CORS.
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})