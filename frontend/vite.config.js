import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'
import { readFileSync } from 'fs'

// https://vitejs.dev/config/
export default defineConfig(({ command, mode }) => {
  const env = loadEnv(mode, process.cwd())
  const isProduction = mode === 'production'

  return {
    plugins: [
      vue(),
      // 自动导入Vue相关函数，如：ref, reactive, toRef 等
      AutoImport({
        imports: ['vue', 'vue-router', 'pinia'],
        resolvers: [ElementPlusResolver({ importStyle: false })],
        eslintrc: {
          enabled: false
        }
      }),
      // 自动导入组件（关闭按需CSS，因为main.js已全量导入element-plus/dist/index.css）
      Components({
        resolvers: [ElementPlusResolver({ importStyle: false })],
        dts: false
      }),
      // 调试插件：捕获触发服务器重启的文件变化
      {
        name: 'debug-restart',
        configureServer(server) {
          server.watcher.on('change', (file) => {
            console.log('[DEBUG-FILE-CHANGE]', file)
          })
          server.watcher.on('add', (file) => {
            console.log('[DEBUG-FILE-ADD]', file)
          })
        }
      }
    ],
    resolve: {
      alias: {
        '@': resolve(__dirname, 'src')
      }
    },
    css: {
      preprocessorOptions: {
        scss: {
          additionalData: `@use "@/assets/styles/variables.scss" as *;`
        }
      }
    },
    server: {
      host: '0.0.0.0',
      port: 5001,
      open: true,
      cors: true,
      proxy: {
        '/api': {
          target: 'http://localhost:9092',
          changeOrigin: true,
          ws: true,
          configure: (proxy) => {
            proxy.on('proxyRes', (proxyRes, req) => {
              // SSE 响应禁用缓冲和压缩，确保事件即时转发
              const ct = proxyRes.headers['content-type'] || ''
              if (ct.includes('text/event-stream')) {
                proxyRes.headers['cache-control'] = 'no-cache, no-transform'
                proxyRes.headers['x-accel-buffering'] = 'no'
                delete proxyRes.headers['content-encoding']
              }
            })
          }
        },
        '/uploads': {
          target: 'http://localhost:9092',
          changeOrigin: true
        }
      },
      watch: {
        // 排除非前端文件，防止后端日志/编译等触发 Vite HMR 整页刷新
        ignored: [
          '**/backend/**',
          '**/database/**',
          '**/deploy/**',
          '**/docs/**',
          '**/logs/**',
          '**/db/**',
          '**/sql/**',
          '**/scripts/**',
          '**/*.log',
          '**/*.sql',
          '**/*.zip',
          '**/BOOT-INF/**',
          '**/node_modules/**',
          // 插件自动生成的文件，避免触发全量刷新
          '**/.eslintrc-auto-import.json',
          '**/components.d.ts',
          '**/auto-imports.d.ts'
        ]
      }
    },
    build: {
      target: 'es2015',
      outDir: 'dist',
      assetsDir: 'assets',
      sourcemap: !isProduction,
      minify: 'esbuild',
      rollupOptions: {
        output: {
          chunkFileNames: 'assets/js/[name]-[hash].js',
          entryFileNames: 'assets/js/[name]-[hash].js',
          assetFileNames: 'assets/[ext]/[name]-[hash].[ext]'
        }
      },
      chunkSizeWarningLimit: 2000
    },
    optimizeDeps: {
      include: [
        // === 核心框架 ===
        'vue',
        'vue-router',
        'pinia',
        'vue-i18n',
        // === UI 组件库 ===
        'element-plus',
        'element-plus/dist/locale/zh-cn.mjs',
        'element-plus/dist/locale/en.mjs',
        '@element-plus/icons-vue',
        // === 工具库 ===
        'axios',
        'dayjs',
        'lodash-es',
        'js-cookie',
        // === 图表 ===
        'echarts',
        'vue-echarts',
        // === 表格 ===
        'vxe-table',
        'vxe-pc-ui',
        'vxe-pc-ui/lib/language/zh-CN.js',
        'vxe-pc-ui/lib/language/en-US.js',
        '@vxe-ui/plugin-render-element',
        // === 图标 ===
        'lucide-vue-next',
        // === 其他 UI ===
        'jquery',
        'fabric',
        'vue-print-next',
        'vuedraggable',
        'vue-plugin-hiprint',
        'xlsx',
        '@vueuse/core',
        // === 工作流设计器 ===
        '@logicflow/core',
        '@logicflow/extension',
        // === 进度条 ===
        'nprogress'
      ]
    },
    define: {
      // 用 readFileSync 替代 require，避免 Vite 追踪 package.json 依赖并监视它
      __APP_INFO__: JSON.stringify({
        pkg: JSON.parse(readFileSync(resolve(__dirname, 'package.json'), 'utf-8')),
        lastBuildTime: new Date().toLocaleString()
      })
    }
  }
})