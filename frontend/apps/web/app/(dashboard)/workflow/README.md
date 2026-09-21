# 工作流模块重构

## 重构内容

### 1. 目录结构重构

```
workflow/
├── page.tsx                          # 路由入口（Server Component）
├── workflow-client.tsx               # 主客户端组件
├── definition-dialog.tsx             # 定义编辑对话框
├── flowgram-editor.tsx               # 流程图编辑器
├── flowgram-editor.css               # 编辑器样式
├── components/
│   ├── index.ts                      # 组件导出
│   ├── definition/
│   │   └── definition-list.tsx       # 流程定义列表
│   ├── instance/
│   │   ├── instance-list.tsx         # 运行记录列表
│   │   ├── instance-detail.tsx       # 实例详情对话框
│   │   ├── instance-timeline.tsx     # 事件时间线
│   │   └── node-execution-card.tsx   # 节点执行详情卡片
│   └── shared/
│       ├── status-badge.tsx          # 状态徽章
│       └── workflow-icons.tsx        # 节点图标
├── lib/
│   └── workflow-types.ts             # 类型定义
└── hooks/
    └── (预留)
```

### 2. 类型定义完善

新增 `workflow-types.ts`，与后端 domain 层保持一致：

- `WorkflowNodeSpec`: 增加 `inputMapping`、`outputMapping`
- `WorkflowEdgeSpec`: 增加 `condition`
- `WorkflowInstance`: 增加 `variables`、`steps`、`events`
- `WorkflowEvent`: 新增事件类型定义

### 3. 组件重构

#### 共享组件
- `StatusBadge`: 统一的状态徽章组件
- `WorkflowIcons`: 节点类型图标和颜色定义

#### 定义列表
- 优化表格布局
- 增加搜索防抖
- 完善操作按钮逻辑

#### 实例列表
- 增加节点进度条展示
- 优化定时刷新逻辑
- 增加状态统计

#### 实例详情（新增）
- 多 Tab 展示：节点执行、事件时间线、变量状态
- 完整的节点执行卡片
- 支持审批操作
- 支持取消/恢复操作

#### 事件时间线（新增）
- 垂直时间线布局
- 展示事件类型、时间、详情

### 4. API 层完善

新增 `resumeWorkflowInstance` 函数，支持恢复实例操作。

---

## 待完成项

### Phase 2: 编辑器增强
- [ ] 添加 edge 条件配置面板
- [ ] 添加节点 inputMapping/outputMapping 配置
- [ ] 优化节点配置面板
- [ ] 添加变量预览功能

### Phase 3: 整体优化
- [ ] 响应式布局优化
- [ ] 加载状态优化
- [ ] 错误处理优化

---

*重构时间: 2026-09-15*
