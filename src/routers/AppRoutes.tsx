
import { Route, Routes } from 'react-router-dom';
import { RequireAuth } from '../features/auth/RequireAuth';
import { AppLayout } from '../layouts/AppLayout';
import { PublicLayout } from '../layouts/PublicLayout';
import { LoginPage } from '../pages/LoginPage';
import { PanelPage } from '../pages/PanelPage';
import { WelcomePage } from '../pages/WelcomePage';
import { CatalogPage } from '../pages/CatalogPage';
import { RequestsPage } from '../pages/RequestsPage';

export function AppRoutes() {
  return (
    <Routes>
      <Route element={<PublicLayout />}>
        <Route index element={<WelcomePage />} />
        <Route path="login" element={<LoginPage />} />
      </Route>

      <Route element={<RequireAuth />}>
        <Route element={<AppLayout />}>
          <Route path="panel" element={<PanelPage />} />
          <Route path="catalogo" element={<CatalogPage />} />
          <Route path="solicitudes" element={<RequestsPage />} />
        </Route>
      </Route>
    </Routes>
  );
}
