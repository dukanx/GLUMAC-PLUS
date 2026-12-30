import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { CartProvider } from './context/CartContext';
import { KarticaProvider } from './context/KarticaContext';
import { AktivnaPorudzbinaProvider } from './context/AktivnaPorudzbinaContext';
import App from './App';
import './index.css';

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter>
      <AuthProvider>
        <CartProvider>
          <KarticaProvider>
            <AktivnaPorudzbinaProvider>
              <App />
            </AktivnaPorudzbinaProvider>
          </KarticaProvider>
        </CartProvider>
      </AuthProvider>
    </BrowserRouter>
  </StrictMode>
);