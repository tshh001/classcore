import { defineConfig, loadEnv } from 'vite'
import uniModule from '@dcloudio/vite-plugin-uni'

const uni = uniModule.default || uniModule

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  if (mode === 'production' && !env.VITE_API_BASE_URL && !process.env.VITE_API_BASE_URL) {
    throw new Error('VITE_API_BASE_URL must be set for production builds')
  }

  return {
    plugins: [uni()]
  }
})
