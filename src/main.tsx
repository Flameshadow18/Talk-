import React from 'react';
import ReactDOM from 'react-dom/client';
import App from './App';
import './styles.css';

// Enregistrement du Service Worker PWA (chemin compatible GitHub Pages via BASE_URL)
if ('serviceWorker' in navigator && import.meta.env.PROD) {
  window.addEventListener('load', () => {
    const swUrl = `${import.meta.env.BASE_URL}sw.js`;
    navigator.serviceWorker.register(swUrl, { scope: import.meta.env.BASE_URL }).catch(() => {
      // Ignorer les erreurs d'enregistrement hors contexte HTTPS/localhost
    });
  });
}

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
);
