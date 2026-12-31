/**
 * 无限画布的数据模型与纯函数逻辑（不依赖 React / DOM，便于单测）。
 *
 * 坐标统一使用「世界坐标」：笔迹点、文字位置、图片位置与尺寸都不随视口
 * 平移/缩放变化；渲染时由外层 world 容器统一应用 translate + scale。
 */

export interface CanvasPoint {
  x: number;
  y: number;
}

/** 视口：世界坐标经 translate(view.x, view.y) + scale(view.zoom) 映射到屏幕。 */
export interface CanvasViewport {
  x: number;
  y: number;
  zoom: number;
}

export interface WorldRect {
  left: number;
  top: number;
  right: number;
  bottom: number;
}

export interface StrokeItem {
  id: string;
  kind: "stroke";
  points: CanvasPoint[];
  color: string;
  width: number;
}

export interface TextItem {
  id: string;
  kind: "text";
  x: number;
  y: number;
  text: string;
  color: string;
  fontSize: number;
}

export interface ImageItem {
  id: string;
  kind: "image";
  x: number;
  y: number;
  width: number;
  height: number;
  src: string;
}

export type CanvasItem = StrokeItem | TextItem | ImageItem;

export const MAX_HISTORY = 50;

export interface CanvasState {
  items: CanvasItem[];
  past: CanvasItem[][];
  future: CanvasItem[][];
  /** 手势开始时的快照：手势期间的连续 live 更新只在结束时合并成一步历史。 */
  gestureBase: CanvasItem[] | null;
  gestureChanged: boolean;
  /** 本次会话新增的项 ID。加载的共享画布项不在此列，仅本次会话新增的笔迹/文字/图片才会记录。
   * 橡皮擦仅擦除此列表中的项，避免误删共享画布已有内容。 */
  sessionItemIds: string[];
}

export type CanvasAction =
  | { type: "reset"; items: CanvasItem[] }
  | { type: "beginGesture" }
  | { type: "live"; updater: (items: CanvasItem[]) => CanvasItem[] }
  | { type: "endGesture" }
  | { type: "commit"; updater: (items: CanvasItem[]) => CanvasItem[] }
  | { type: "eraseAt"; x: number; y: number; radius: number }
  | { type: "undo" }
  | { type: "redo" }
  | { type: "restoreSessionItemIds"; ids: string[] };

export function createCanvasState(items: CanvasItem[] = []): CanvasState {
  return {
    items,
    past: [],
    future: [],
    gestureBase: null,
    gestureChanged: false,
    sessionItemIds: [],
  };
}

function pushPast(past: CanvasItem[][], snapshot: CanvasItem[]): CanvasItem[][] {
  return [...past, snapshot].slice(-MAX_HISTORY);
}

export function canvasReducer(state: CanvasState, action: CanvasAction): CanvasState {
  switch (action.type) {
    case "reset":
      // 重置画布内容时保留当前会话项 ID，避免页面刷新后 sessionItemIds 被清空
      return { ...createCanvasState(action.items), sessionItemIds: state.sessionItemIds };
    case "beginGesture": {
      if (state.gestureBase) return state;
      return { ...state, gestureBase: state.items, gestureChanged: false };
    }
    case "live": {
      const next = action.updater(state.items);
      if (next === state.items) return state;
      return { ...state, items: next, gestureChanged: state.gestureChanged || Boolean(state.gestureBase) };
    }
    case "endGesture": {
      if (!state.gestureBase) return state;
      if (!state.gestureChanged) {
        return { ...state, gestureBase: null, gestureChanged: false };
      }
      return {
        items: state.items,
        past: pushPast(state.past, state.gestureBase),
        future: [],
        gestureBase: null,
        gestureChanged: false,
        sessionItemIds: state.sessionItemIds,
      };
    }
    case "commit": {
      const next = action.updater(state.items);
      if (next === state.items) return state;
      // 将本次 commit 新增的项 ID 记入当前会话集合，供橡皮擦过滤使用
      const oldIds = new Set(state.items.map((item) => item.id));
      const newSessionIds = next
        .filter((item) => !oldIds.has(item.id))
        .map((item) => item.id);
      return {
        items: next,
        past: pushPast(state.past, state.items),
        future: [],
        gestureBase: null,
        gestureChanged: false,
        sessionItemIds: [...state.sessionItemIds, ...newSessionIds],
      };
    }
    case "eraseAt": {
      // 橡皮擦仅擦除本次会话新增的项，不得碰触共享画布已有内容
      const next = state.items.filter((item) => {
        if (!state.sessionItemIds.includes(item.id)) return true;
        return !itemHitsPoint(item, action.x, action.y, action.radius);
      });
      if (next.length === state.items.length) return state;
      return { ...state, items: next, gestureChanged: state.gestureBase ? true : state.gestureChanged };
    }
    case "undo": {
      if (state.gestureBase) return state;
      const previous = state.past[state.past.length - 1];
      if (!previous) return state;
      return {
        items: previous,
        past: state.past.slice(0, -1),
        future: [state.items, ...state.future].slice(0, MAX_HISTORY),
        gestureBase: null,
        gestureChanged: false,
        sessionItemIds: state.sessionItemIds.filter((id) => previous.some((item) => item.id === id)),
      };
    }
    case "redo": {
      if (state.gestureBase) return state;
      const next = state.future[0];
      if (!next) return state;
      return {
        items: next,
        past: pushPast(state.past, state.items),
        future: state.future.slice(1),
        gestureBase: null,
        gestureChanged: false,
        sessionItemIds: state.sessionItemIds.filter((id) => next.some((item) => item.id === id)),
      };
    }
    case "restoreSessionItemIds":
      return { ...state, sessionItemIds: action.ids };
    default:
      return state;
  }
}

/** 文字包围盒估算（不同字体略有误差，用于擦除命中判定）。 */
function textBounds(item: TextItem) {
  const lines = item.text.split("\n");
  const longest = lines.reduce((max, line) => Math.max(max, line.length), 0);
  const width = Math.max(24, longest * item.fontSize * 0.65);
  const height = Math.max(item.fontSize * 1.3, lines.length * item.fontSize * 1.3);
  return { x: item.x, y: item.y, width, height };
}

/** 文字渲染包围盒估算：中文接近 1em，取 1em 避免可见范围内文字被裁掉。 */
function textRenderBounds(item: TextItem) {
  const lines = item.text.split("\n");
  const longest = lines.reduce((max, line) => Math.max(max, line.length), 0);
  const width = Math.max(24, longest * item.fontSize);
  const height = Math.max(item.fontSize * 1.4, lines.length * item.fontSize * 1.35);
  return { x: item.x, y: item.y, width, height };
}

/** 元素世界坐标包围盒（含笔迹线宽）。 */
export function itemBounds(item: CanvasItem): WorldRect {
  if (item.kind === "stroke") {
    if (item.points.length === 0) {
      return { left: 0, top: 0, right: 0, bottom: 0 };
    }
    let minX = Infinity;
    let minY = Infinity;
    let maxX = -Infinity;
    let maxY = -Infinity;
    for (const point of item.points) {
      if (point.x < minX) minX = point.x;
      if (point.y < minY) minY = point.y;
      if (point.x > maxX) maxX = point.x;
      if (point.y > maxY) maxY = point.y;
    }
    const half = item.width / 2;
    return {
      left: minX - half,
      top: minY - half,
      right: maxX + half,
      bottom: maxY + half,
    };
  }
  const bounds = item.kind === "text" ? textRenderBounds(item) : item;
  return {
    left: bounds.x,
    top: bounds.y,
    right: bounds.x + bounds.width,
    bottom: bounds.y + bounds.height,
  };
}

/** 视口对应的世界坐标范围（外扩 screenMargin 像素，减少边缘元素闪烁）。 */
export function visibleWorldRect(
  viewport: CanvasViewport,
  width: number,
  height: number,
  screenMargin = 64,
): WorldRect {
  const zoom = viewport.zoom > 0 ? viewport.zoom : 1;
  const margin = screenMargin / zoom;
  return {
    left: -viewport.x / zoom - margin,
    top: -viewport.y / zoom - margin,
    right: (width - viewport.x) / zoom + margin,
    bottom: (height - viewport.y) / zoom + margin,
  };
}

function intersects(a: WorldRect, b: WorldRect): boolean {
  return a.left <= b.right && a.right >= b.left && a.top <= b.bottom && a.bottom >= b.top;
}

/**
 * 仅返回当前视口内可见的元素（图片/文字/笔迹）。
 * 不可见的图片不会挂载到 DOM，浏览器因此不会加载其图片资源。
 */
export function getVisibleItems(
  items: CanvasItem[],
  viewport: CanvasViewport,
  width: number,
  height: number,
  screenMargin = 64,
): CanvasItem[] {
  if (width <= 0 || height <= 0) return [];
  const viewRect = visibleWorldRect(viewport, width, height, screenMargin);
  return items.filter((item) => intersects(itemBounds(item), viewRect));
}

/** 全部元素的世界坐标包围盒；空画布返回 null。 */
export function computeWorldBounds(items: CanvasItem[]): WorldRect | null {
  if (items.length === 0) return null;
  let left = Infinity;
  let top = Infinity;
  let right = -Infinity;
  let bottom = -Infinity;
  for (const item of items) {
    const bounds = itemBounds(item);
    if (bounds.left < left) left = bounds.left;
    if (bounds.top < top) top = bounds.top;
    if (bounds.right > right) right = bounds.right;
    if (bounds.bottom > bottom) bottom = bounds.bottom;
  }
  return { left, top, right, bottom };
}

/** 世界坐标 → 小地图坐标的投影：mini = world * scale + offset。 */
export interface MinimapProjection {
  scale: number;
  offsetX: number;
  offsetY: number;
}

/**
 * 计算世界包围盒到小地图的投影：等比缩放并在容器内居中，四周留 padding 边距。
 * 包围盒退化为单点（宽高为 0）时按 1 个世界单位处理，避免除零产生 Infinity。
 */
export function computeMinimapProjection(
  bounds: WorldRect,
  width: number,
  height: number,
  padding = 8,
): MinimapProjection {
  const innerWidth = Math.max(width - padding * 2, 1);
  const innerHeight = Math.max(height - padding * 2, 1);
  const worldWidth = Math.max(bounds.right - bounds.left, 1);
  const worldHeight = Math.max(bounds.bottom - bounds.top, 1);
  const scale = Math.min(innerWidth / worldWidth, innerHeight / worldHeight);
  const offsetX = (width - worldWidth * scale) / 2 - bounds.left * scale;
  const offsetY = (height - worldHeight * scale) / 2 - bounds.top * scale;
  return { scale, offsetX, offsetY };
}

/** 小地图坐标 → 世界坐标（与 computeMinimapProjection 互逆）。 */
export function worldFromMinimapPoint(
  point: CanvasPoint,
  projection: MinimapProjection,
): CanvasPoint {
  return {
    x: (point.x - projection.offsetX) / projection.scale,
    y: (point.y - projection.offsetY) / projection.scale,
  };
}

export const MIN_ZOOM = 0.01;
export const MAX_ZOOM = 10;

/** 缩放比例限制在允许范围内。 */
export function clampZoom(zoom: number): number {
  return Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, zoom));
}

/** 双指捏合手势的起始快照：起始两指距离、起始缩放与中点的世界坐标。 */
export interface PinchState {
  startDist: number;
  startZoom: number;
  startMidWorld: CanvasPoint;
}

/** 缩放范围（可选自定义，默认使用 MIN_ZOOM/MAX_ZOOM）。 */
export interface ZoomLimits {
  minZoom: number;
  maxZoom: number;
}

/**
 * 开始一次双指捏合：记录两指距离与中点对应的世界坐标。
 * 两指几乎重合（距离趋近 0）时按 1px 处理，避免后续除零。
 */
export function beginPinch(
  p1: CanvasPoint,
  p2: CanvasPoint,
  viewport: CanvasViewport,
): PinchState {
  const zoom = viewport.zoom > 0 ? viewport.zoom : 1;
  const dist = Math.max(Math.hypot(p2.x - p1.x, p2.y - p1.y), 1);
  const midX = (p1.x + p2.x) / 2;
  const midY = (p1.y + p2.y) / 2;
  return {
    startDist: dist,
    startZoom: zoom,
    startMidWorld: { x: (midX - viewport.x) / zoom, y: (midY - viewport.y) / zoom },
  };
}

/**
 * 根据两指当前位置计算新视口：缩放按距离比例变化（限制在允许范围），
 * 并保持起始中点的世界坐标始终位于当前两指中点——即中点锚定缩放 + 双指平移。
 * limits 缺省时使用画布全局范围（MIN_ZOOM~MAX_ZOOM）。
 */
export function pinchToViewport(
  state: PinchState,
  p1: CanvasPoint,
  p2: CanvasPoint,
  limits?: ZoomLimits,
): CanvasViewport {
  const dist = Math.max(Math.hypot(p2.x - p1.x, p2.y - p1.y), 1);
  const raw = (state.startZoom * dist) / state.startDist;
  const zoom = limits
    ? Math.min(limits.maxZoom, Math.max(limits.minZoom, raw))
    : clampZoom(raw);
  const midX = (p1.x + p2.x) / 2;
  const midY = (p1.y + p2.y) / 2;
  return {
    zoom,
    x: midX - state.startMidWorld.x * zoom,
    y: midY - state.startMidWorld.y * zoom,
  };
}

/** 图片等比缩放的最小边长（与拖拽手柄一致），低于该值不再缩小。 */
export const MIN_IMAGE_SIZE = 24;

/**
 * 以图片中心为锚点等比缩放：宽高按 factor 变化，宽度低于 MIN_IMAGE_SIZE 时
 * 钳制到最小值并保持原宽高比，位置补偿使中心点不动。
 */
export function resizeImageAroundCenter(item: ImageItem, factor: number): ImageItem {
  const aspect = item.width > 0 && item.height > 0 ? item.width / item.height : 1;
  const width = Math.max(MIN_IMAGE_SIZE, item.width * factor);
  const height = width / aspect;
  const centerX = item.x + item.width / 2;
  const centerY = item.y + item.height / 2;
  return {
    ...item,
    width,
    height,
    x: centerX - width / 2,
    y: centerY - height / 2,
  };
}

/**
 * 图片在视口内 contain 适应的显示尺寸（等比、完整可见）。
 * margin 为四周留白比例（如 0.08 表示各留 8%）。
 */
export function fitImageToViewport(
  imageWidth: number,
  imageHeight: number,
  viewportWidth: number,
  viewportHeight: number,
  margin = 0.08,
): { width: number; height: number } {
  const safeWidth = Math.max(imageWidth, 1);
  const safeHeight = Math.max(imageHeight, 1);
  const availWidth = Math.max(viewportWidth * (1 - margin), 1);
  const availHeight = Math.max(viewportHeight * (1 - margin), 1);
  const scale = Math.min(availWidth / safeWidth, availHeight / safeHeight);
  return { width: safeWidth * scale, height: safeHeight * scale };
}

/** 将画布元素序列化为后端存储的场景 JSON。 */
export function serializeCanvasScene(items: CanvasItem[]): string {
  return JSON.stringify({ items });
}

function isFiniteNumber(value: unknown): value is number {
  return typeof value === "number" && Number.isFinite(value);
}

function isValidPoint(value: unknown): value is CanvasPoint {
  return (
    typeof value === "object" &&
    value !== null &&
    isFiniteNumber((value as { x?: unknown }).x) &&
    isFiniteNumber((value as { y?: unknown }).y)
  );
}

/** 校验并清洗反序列化得到的单个元素，非法数据直接丢弃。 */
function sanitizeCanvasItem(value: unknown): CanvasItem | null {
  if (typeof value !== "object" || value === null) return null;
  const raw = value as Record<string, unknown>;
  if (typeof raw.id !== "string" || !raw.id) return null;

  if (raw.kind === "stroke") {
    if (
      typeof raw.color !== "string" ||
      !isFiniteNumber(raw.width) ||
      !Array.isArray(raw.points) ||
      !raw.points.every(isValidPoint)
    ) {
      return null;
    }
    return {
      id: raw.id,
      kind: "stroke",
      points: raw.points.map((point) => ({ x: point.x, y: point.y })),
      color: raw.color,
      width: raw.width,
    };
  }

  if (raw.kind === "text") {
    if (
      typeof raw.text !== "string" ||
      typeof raw.color !== "string" ||
      !isFiniteNumber(raw.x) ||
      !isFiniteNumber(raw.y) ||
      !isFiniteNumber(raw.fontSize)
    ) {
      return null;
    }
    return {
      id: raw.id,
      kind: "text",
      x: raw.x,
      y: raw.y,
      text: raw.text,
      color: raw.color,
      fontSize: raw.fontSize,
    };
  }

  if (raw.kind === "image") {
    if (
      typeof raw.src !== "string" ||
      !isFiniteNumber(raw.x) ||
      !isFiniteNumber(raw.y) ||
      !isFiniteNumber(raw.width) ||
      !isFiniteNumber(raw.height)
    ) {
      return null;
    }
    return {
      id: raw.id,
      kind: "image",
      x: raw.x,
      y: raw.y,
      width: raw.width,
      height: raw.height,
      src: raw.src,
    };
  }

  return null;
}

/** 解析后端返回的场景 JSON；空场景或损坏数据降级为空画布。 */
export function parseCanvasScene(sceneJson: string | null | undefined): CanvasItem[] {
  if (!sceneJson) return [];
  try {
    const parsed: unknown = JSON.parse(sceneJson);
    if (typeof parsed !== "object" || parsed === null) return [];
    const items = (parsed as { items?: unknown }).items;
    if (!Array.isArray(items)) return [];
    const result: CanvasItem[] = [];
    for (const item of items) {
      const sanitized = sanitizeCanvasItem(item);
      if (sanitized) result.push(sanitized);
    }
    return result;
  } catch {
    return [];
  }
}

function distancePointToSegment(
  px: number,
  py: number,
  ax: number,
  ay: number,
  bx: number,
  by: number,
): number {
  const dx = bx - ax;
  const dy = by - ay;
  const lengthSq = dx * dx + dy * dy;
  if (lengthSq === 0) return Math.hypot(px - ax, py - ay);
  const t = Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / lengthSq));
  return Math.hypot(px - (ax + t * dx), py - (ay + t * dy));
}

export function strokeHitsPoint(stroke: StrokeItem, x: number, y: number, radius: number): boolean {
  const threshold = radius + stroke.width / 2;
  if (stroke.points.length === 0) return false;
  const first = stroke.points[0];
  if (!first) return false;
  if (stroke.points.length === 1) {
    return Math.hypot(x - first.x, y - first.y) <= threshold;
  }
  for (let i = 1; i < stroke.points.length; i += 1) {
    const a = stroke.points[i - 1];
    const b = stroke.points[i];
    if (!a || !b) continue;
    if (distancePointToSegment(x, y, a.x, a.y, b.x, b.y) <= threshold) {
      return true;
    }
  }
  return false;
}

export function itemHitsPoint(item: CanvasItem, x: number, y: number, radius: number): boolean {
  if (item.kind === "stroke") {
    return strokeHitsPoint(item, x, y, radius);
  }
  const bounds = item.kind === "text" ? textBounds(item) : item;
  return (
    x >= bounds.x - radius &&
    x <= bounds.x + bounds.width + radius &&
    y >= bounds.y - radius &&
    y <= bounds.y + bounds.height + radius
  );
}

/** 将点集转成 SVG path 数据；单点绘制成极短线段以配合 round linecap 渲染圆点。 */
export function pointsToPath(points: CanvasPoint[]): string {
  if (points.length === 0) return "";
  const round = (value: number) => Math.round(value * 100) / 100;
  if (points.length === 1) {
    const p = points[0];
    if (!p) return "";
    return `M ${round(p.x)} ${round(p.y)} L ${round(p.x + 0.01)} ${round(p.y)}`;
  }
  return points
    .map((point, index) => `${index === 0 ? "M" : "L"} ${round(point.x)} ${round(point.y)}`)
    .join(" ");
}
