import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Nom du dépôt GitHub pour le déploiement GitHub Pages.
const GITHUB_PAGES_BASE = '/Talk-/';

export default defineConfig({
  base: GITHUB_PAGES_BASE,
  plugins: [react()],
  build: {
    outDir: 'dist',
    sourcemap: false,
  },
});
