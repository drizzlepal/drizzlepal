# 工作流前端重构方案

## 一、架构设计

### 1.1 模块结构

```
app/(dashboard)/workflow/
├── page.tsx                          # 路由入口（Server Component）
├── workflow-client.tsx               # 主客户端组件
├── components/
│   ├── definition/
│   │   ├── definition-list.tsx       # 流程定义列表
│   │   ├── definition-card.tsx       # 定义卡片（表格行）
│   │   └── definition-actions.tsx    # 定义操作按钮
│   ├── editor/
│   │   ├── flowgram-editor.tsx       # 流程图编辑器
│   │   ├── node-config-panel.tsx     # 节点配置面板
│   │   ├── edge-config-panel.tsx     # 连线条件配置
│   │   └── mapping-panel.tsx         # 输入/输出映射配置
│   ├── instance/
│   │   ├── instance-list.tsx         # 运行记录列表
│   │   ├── instance-detail.tsx       # 实例详情对话框
│   │   ├── instance-timeline.tsx     # 事件时间线
│   │   └── node-execution-card.tsx   # 节点执行详情卡片
│   └── shared/
│       ├── status-badge.tsx          # 状态徽章
│       └── workflow-icons.tsx        # 节点图标
├── lib/
│   ├── workflow-api.ts               # API 调用封装
│   └── workflow-types.ts             # 类型定义
└── hooks/
    ├── use-workflow-definition.ts    # 定义相关逻辑
    └── use-workflow-instance.ts      # 实例相关逻辑
```

### 1.2 核心组件设计

#### 流程图编辑器增强
1. **条件路由配置**：在 edge 上添加条件编辑
2. **输入映射配置**：配置节点如何从上下文获取输入
3. **输出映射配置**：配置节点输出如何写回上下文
4. **变量面板**：查看和编辑流程变量

#### 实例详情增强
1. **时间线视图**：展示事件历史
2. **节点执行详情**：显示每个节点的输入/输出/耗时
3. **变量状态**：实时查看 variables/steps/system
4. **操作面板**：审批/取消/恢复按钮

---

## 二、API 对齐

### 2.1 现有 API

| API | 方法 | 说明 |
|-----|------|------|
| `/api/workflow/definitions` | GET | 分页查询定义 |
| `/api/workflow/definitions/{id}` | GET | 定义详情 |
| `/api/workflow/definitions` | POST | 创建定义 |
| `/api/workflow/definitions/{id}` | PUT | 更新定义 |
| `/api/workflow/definitions/{id}` | DELETE | 删除定义 |
| `/api/workflow/definitions/{id}/publish` | POST | 发布 |
| `/api/workflow/definitions/{id}/disable` | POST | 停用 |
| `/api/workflow/definitions/{id}/run` | POST | 触发运行 |
| `/api/workflow/instances` | GET | 分页查询实例 |
| `/api/workflow/instances/{id}` | GET | 实例详情 |
| `/api/workflow/instances/{id}/nodes/{nodeKey}/approve` | POST | 节点审批 |
| `/api/workflow/instances/{id}/cancel` | POST | 取消实例 |
| `/api/workflow/instances/{id}/resume` | POST | 恢复实例 |

### 2.2 前端需要的字段

#### WorkflowDefinition
```typescript
interface WorkflowDefinition {
  id: string;
  code: string;
  name: string;
  description?: string;
  status: 'DRAFT' | 'ENABLED' | 'DISABLED';
  graph: {
    nodes: WorkflowNodeSpec[];
    edges: WorkflowEdgeSpec[];
  };
  createdAt: string;
  updatedAt: string;
}
```

#### WorkflowNodeSpec
```typescript
interface WorkflowNodeSpec {
  key: string;
  name: string;
  type: 'AGENT' | 'MANUAL' | 'DELAY' | 'HTTP';
  config: WorkflowNodeConfig;
  inputMapping?: Record<string, string>;  // 新增：输入映射
  outputMapping?: Record<string, string>; // 新增：输出映射
  x?: number;
  y?: number;
}
```

#### WorkflowEdgeSpec
```typescript
interface WorkflowEdgeSpec {
  from: string;
  to: string;
  condition?: string;  // 新增：条件表达式
}
```

#### WorkflowInstance
```typescript
interface WorkflowInstance {
  id: string;
  code: string;
  name: string;
  status: WorkflowInstanceStatus;
  input?: Record<string, any>;
  variables?: Record<string, any>;
  steps?: Record<string, {
    status: WorkflowNodeStatus;
    output?: Record<string, any>;
    error?: string;
    attempts: number;
  }>;
  events?: WorkflowEvent[];
  nodes: WorkflowInstanceNode[];
  startedAt?: string;
  finishedAt?: string;
}
```

#### WorkflowEvent
```typescript
interface WorkflowEvent {
  type: string;
  nodeKey?: string;
  timestamp: string;
  detail?: Record<string, any>;
}
```

---

## 三、实现步骤

### Phase 1: 基础重构（1-2天）
1. 创建模块目录结构
2. 提取公共组件（status-badge、workflow-icons）
3. 重构类型定义
4. 重构 API 调用层

### Phase 2: 编辑器增强（2-3天）
1. 添加 edge 条件配置面板
2. 添加节点 inputMapping/outputMapping 配置
3. 优化节点配置面板
4. 添加变量预览功能

### Phase 3: 实例详情增强（1-2天）
1. 实现事件时间线组件
2. 实现节点执行详情卡片
3. 添加变量状态展示
4. 优化操作按钮逻辑

### Phase 4: 整体优化（1天）
1. 响应式布局优化
2. 加载状态优化
3. 错误处理优化
4. 测试和修复

---

## 四、关键设计决策

### 4.1 条件路由设计
- 条件使用 SpEL 表达式
- 在 edge 上添加配置按钮
- 提供简单的条件构建器

### 4.2 映射设计
- 使用键值对形式
- 支持 `#{variable}` 模板语法
- 提供变量自动补全

### 4.3 时间线设计
- 使用垂直时间线布局
- 展示事件类型、时间、详情
- 支持筛选和搜索

---

*设计时间: 2026-09-15*
