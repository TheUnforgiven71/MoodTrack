import tailwindcss from '@tailwindcss/vite';
import react from '@vitejs/plugin-react';
import fs from 'fs';
import path from 'path';
import {defineConfig} from 'vite';

function readGradleVersion(): { versionName: string; versionCode: number } {
  try {
    const gradle = fs.readFileSync(path.resolve(__dirname, 'app/build.gradle.kts'), 'utf8');
    const nameMatch = gradle.match(/versionName\s*=\s*"([^"]+)"/);
    const codeMatch = gradle.match(/versionCode\s*=\s*(\d+)/);
    return {
      versionName: nameMatch?.[1] ?? '1.1.0',
      versionCode: codeMatch ? Number(codeMatch[1]) : 11,
    };
  } catch {
    return { versionName: '1.1.0', versionCode: 11 };
  }
}

export default defineConfig(() => {
  const { versionName, versionCode } = readGradleVersion();
  return {
    plugins: [react(), tailwindcss()],
    define: {
      __APP_VERSION_NAME__: JSON.stringify(versionName),
      __APP_VERSION_CODE__: JSON.stringify(versionCode),
    },
    resolve: {
      alias: {
        '@': path.resolve(__dirname, '.'),
      },
    },
    server: {
      // HMR is disabled in AI Studio via DISABLE_HMR env var.
      // Do not modify—file watching is disabled to prevent flickering during agent edits.
      hmr: process.env.DISABLE_HMR !== 'true',
      // Disable file watching when DISABLE_HMR is true to save CPU during agent edits.
      watch: process.env.DISABLE_HMR === 'true' ? null : {},
    },
  };
});
