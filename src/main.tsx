import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import './styles/index.css'
import { AuthProvider } from './features/auth/AuthProvider'
import { AppRoutes } from './routers/AppRoutes'
import { httpAuthService } from './services/http/HttpAuthService'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter>
      <AuthProvider service={httpAuthService}>
        <AppRoutes />
      </AuthProvider>
    </BrowserRouter>
  </StrictMode>,
)