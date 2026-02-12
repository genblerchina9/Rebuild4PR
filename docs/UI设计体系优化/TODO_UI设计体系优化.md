# TODO - UI设计体系优化后续事项

> 本文档列出了项目完成后的可选优化项和待办事项

---

## 1. 立即可执行（启动项目验证）

### 1.1 启动前端开发服务器
```bash
cd D:\Rebuild4PR\frontend
npm run dev
```

访问 http://localhost:3001 查看效果

### 1.2 验证检查清单
- [ ] 登录页显示正常（左右分栏布局）
- [ ] 登录功能正常工作
- [ ] 主布局侧边栏深蓝背景
- [ ] 菜单激活态为铜金色
- [ ] 顶部导航白色背景+分隔线
- [ ] 图标正常显示（Lucide Icons）
- [ ] 字体加载正常（Noto Sans SC + DIN）

---

## 2. 可选优化项

### 2.1 图标迁移（低优先级）
- [ ] 将剩余页面的 Element Plus Icons 逐步替换为 Lucide Icons
- [ ] 统一图标命名规范

### 2.2 样式迁移（中优先级）
- [ ] 将其他页面组件迁移到使用新的工具类
- [ ] 统一按钮和表单组件的样式

### 2.3 性能优化（低优先级）
- [ ] Google Fonts 预加载优化
- [ ] 图标按需加载（当前已全局注册常用图标）
- [ ] CSS 代码分割优化

### 2.4 浏览器测试（推荐）
- [ ] Chrome 最新版测试
- [ ] Edge 最新版测试
- [ ] Firefox 最新版测试
- [ ] Safari 最新版测试（如有 Mac）
- [ ] 移动端浏览器测试

---

## 3. 配置说明

### 3.1 已添加的依赖
```json
{
  "dependencies": {
    "lucide-vue-next": "^0.563.0"
  }
}
```

### 3.2 样式导入顺序（main.js）
```javascript
import './assets/styles/theme.scss'                    // 1. CSS变量
import 'element-plus/dist/index.css'                    // 2. Element Plus默认
import './assets/styles/element-plus-override.scss'     // 3. Element Plus覆盖
import './assets/styles/index.scss'                     // 4. 全局样式+工具类
```

### 3.3 图标使用方式
```vue
<!-- 推荐：使用Icon组件 -->
<Icon name="User" :size="20" />
<Icon name="Settings" color="#409EFF" />

<!-- 或者直接导入 -->
<script setup>
import { User, Settings } from 'lucide-vue-next'
</script>
```

---

## 4. 故障排查

### 4.1 图标不显示
- 检查 `lucide-vue-next` 是否正确安装
- 检查 main.js 中的图标注册
- 查看浏览器控制台是否有错误

### 4.2 字体未加载
- 检查网络连接（Google Fonts需要外网）
- 检查 index.html 中的 Google Fonts 链接
- 查看浏览器网络面板的字体加载状态

### 4.3 样式未生效
- 检查样式导入顺序
- 清除浏览器缓存
- 检查 CSS 变量是否正确定义

### 4.4 侧边栏样式异常
- 检查 element-plus-override.scss 是否正确导入
- 检查侧边栏背景色变量 `--bg-sidebar`
- 检查菜单激活态变量 `--accent`

---

## 5. 快速命令参考

### 5.1 启动服务
```bash
# 前端开发服务器
cd frontend && npm run dev

# 后端服务（如需要）
cd backend && npm run dev
```

### 5.2 构建
```bash
# 生产环境构建
cd frontend && npm run build
```

### 5.3 依赖管理
```bash
# 安装新依赖
cd frontend && npm install [package-name]

# 更新依赖
cd frontend && npm update
```

---

## 6. 设计规范速查

### 6.1 主要配色
```scss
--primary: #1A365D      // 主色（深海军蓝）
--primary-dark: #0F2440 // 侧边栏背景
--accent: #C49A6C       // 强调色（铜金色）
```

### 6.2 功能色
```scss
--success: #2D8A56
--warning: #D4840A
--danger: #C53030
--info: #64748B
```

### 6.3 圆角规范
```scss
--radius-sm: 4px   // 按钮、输入框
--radius-base: 6px // 下拉菜单
--radius-lg: 8px  // 卡片、对话框
```

### 6.4 布局参数
```scss
--sidebar-width: 220px
--header-height: 56px
--content-padding: 20px
```

---

## 7. 联系和支持

### 7.1 官方设计规范（必读）

**⚠️ 重要**：以下文档为项目官方UI设计规范，所有开发必须遵照执行：

| 文档 | 位置 | 说明 |
|------|------|------|
| **官方设计规范** | `docs/UI_DESIGN_STANDARD.md` | ⭐ 完整的设计规范标准 |
| **快速参考** | `docs/UI_DESIGN_QUICK_REFERENCE.md` | ⭐ 日常开发速查手册 |

### 7.2 项目文档位置
```
D:\Rebuild4PR\docs\
├── UI_DESIGN_STANDARD.md                    # ⭐ 官方设计规范（必读）
├── UI_DESIGN_QUICK_REFERENCE.md            # ⭐ 快速参考（日常使用）
└── UI设计体系优化/
    ├── SCHEME_A_商务精致风.md              # 详细设计方案
    ├── ALIGNMENT_UI设计体系优化.md          # 需求对齐
    ├── CONSENSUS_UI设计体系优化.md          # 技术共识
    ├── TASK_UI设计体系优化.md               # 任务分解
    ├── ACCEPTANCE_UI设计体系优化.md         # 验收记录
    ├── FINAL_UI设计体系优化.md              # 项目总结
    └── TODO_UI设计体系优化.md               # 本文档
```

### 7.2 关键文件位置
```
frontend/src/
├── assets/styles/
│   ├── theme.scss                  (CSS变量系统)
│   ├── element-plus-override.scss  (组件样式覆盖)
│   └── index.scss                  (全局样式)
├── components/Icon/
│   ├── index.vue                   (图标组件)
│   └── README.md                   (使用文档)
├── views/login/index.vue           (登录页)
└── layouts/index.vue               (主布局)
```

---

**文档版本**: v1.0
**创建时间**: 2026-02-09
**项目状态**: ✅ 完成
