import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Nom du dépôt GitHub (GitHub remplace automatiquement les espaces par des tirets : "Orateur mind" -> "Orateur-mind").
const GITHUB_PAGES_BASE = '/Orateur-mind/';

export default defineConfig({
  base: GITHUB_PAGES_BASE,
  plugins: [react()],
  build: {
    outDir: 'dist',
    sourcemap: false,
  },
});
