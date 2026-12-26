import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  base: './', // relative paths: works on GitHub Pages under /<repo>/
  plugins: [react()],
});
