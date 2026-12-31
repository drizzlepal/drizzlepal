"use client";

import * as React from "react";
import {
  Eraser,
  Hand,
  ImagePlus,
  Maximize2,
  Minus,
  MousePointer2,
  Pencil,
  Plus,
  Redo2,
  RotateCcw,
  Type as TypeIcon,
  Undo2,
  type LucideIcon,
} from "lucide-react";

import { cn } from "@workspace/ui/lib/utils";
import {
  CanvasApiError,
  fetchSharedCanvas,
  saveSharedCanvas,
  uploadCanvasAsset,
} from "@/lib/client/apis/canvas-api";
import { CanvasImageViewer } from "./canvas-image-viewer";
import { CanvasMinimap } from "./canvas-minimap";
import {
  beginPinch,
  canvasReducer,
  clampZoom,
  createCanvasState,
  getVisibleItems,
  parseCanvasScene,
  pinchToViewport,
  pointsToPath,
  resizeImageAroundCenter,
  serializeCanvasScene,
  type CanvasPoint,
  type CanvasViewport,
  type ImageItem,
  type PinchState,
  type StrokeItem,
  type TextItem,
} from "@/lib/models/canvas-model";

type Tool = "select" | "pan" | "pen" | "text" | "eraser";

type SyncStatus = "loading" | "saved" | "saving" | "error";

const SAVE_DEBOUNCE_MS = 600;

type Gesture =
  | { type: "pan"; startX: number; startY: number; originX: number; originY: number }
  | { type: "draw"; strokeId: string }
  | {
      type: "move";
      itemId: string;
      startWorld: CanvasPoint;
      originX: number;
      originY: number;
    }
  | {
      type: "resize";
      itemId: string;
      startWorld: CanvasPoint;
      originWidth: number;
      originHeight: number;
      aspect: number;
    }
  | { type: "erase" };

const TOOL_DEFINITIONS: {
  id: Tool;
  label: string;
  shortcut: string;
  icon: LucideIcon;
}[] = [
  { id: "select", label: "选择/移动", shortcut: "V", icon: MousePointer2 },
  { id: "pan", label: "抓手（平移）", shortcut: "H", icon: Hand },
  { id: "pen", label: "画笔", shortcut: "P", icon: Pencil },
  { id: "text", label: "文字", shortcut: "T", icon: TypeIcon },
  { id: "eraser", label: "橡皮擦", shortcut: "E", icon: Eraser },
];

function createId(): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  return `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
}

function isEditableTarget(target: EventTarget | null): boolean {
  if (!(target instanceof HTMLElement)) return false;
  if (target.isContentEditable) return true;
  return target.tagName === "INPUT" || target.tagName === "TEXTAREA" || target.tagName === "SELECT";
}

/** 文字编辑态：textarea 跟随内容近似自适应宽高。 */
function TextItemEditor({
  item,
  onChange,
  onFinish,
}: {
  item: TextItem;
  onChange: (value: string) => void;
  onFinish: (value: string) => void;
}) {
  const ref = React.useRef<HTMLTextAreaElement>(null);

  React.useEffect(() => {
    const el = ref.current;
    if (!el) return;
    // 延后一帧再聚焦：新建文字时是 pointerdown 同步渲染出 textarea，
    // 浏览器对 pointerdown 默认的焦点处理会把焦点抢回 body，导致立刻 blur。
    const frame = requestAnimationFrame(() => {
      el.focus();
      el.setSelectionRange(el.value.length, el.value.length);
    });
    return () => cancelAnimationFrame(frame);
  }, []);

  const lines = item.text.split("\n");
  const longest = lines.reduce((max, line) => Math.max(max, line.length), 0);
  const width = Math.max(120, longest * item.fontSize * 0.95 + 24);
  const height = Math.max(item.fontSize * 1.4, lines.length * item.fontSize * 1.35 + 8);

  return (
    <textarea
      ref={ref}
      data-canvas-editor
      wrap="off"
      value={item.text}
      placeholder="输入文字"
      onChange={(event) => onChange(event.target.value)}
      onBlur={() => onFinish(item.text)}
      onPointerDown={(event) => event.stopPropagation()}
      onDoubleClick={(event) => event.stopPropagation()}
      onKeyDown={(event) => {
        event.stopPropagation();
        if (event.key === "Escape") {
          event.preventDefault();
          event.currentTarget.blur();
        }
      }}
      className="absolute z-20 resize-none overflow-hidden rounded-sm bg-background/75 p-0 text-inherit outline-none ring-2 ring-primary/60 placeholder:text-muted-foreground/70"
      style={{
        left: item.x,
        top: item.y,
        width,
        height,
        color: item.color,
        fontSize: item.fontSize,
        lineHeight: 1.35,
        fontFamily: "inherit",
      }}
    />
  );
}

export function InfiniteCanvas() {
  const containerRef = React.useRef<HTMLElement | null>(null);
  const fileInputRef = React.useRef<HTMLInputElement | null>(null);
  const [state, dispatch] = React.useReducer(canvasReducer, undefined, () => createCanvasState());
  const { items, sessionItemIds } = state;

  const [tool, setTool] = React.useState<Tool>("select");
  const [color, setColor] = React.useState("#2563eb");
  const [brushSize, setBrushSize] = React.useState(4);
  const [view, setView] = React.useState<CanvasViewport>({ x: 0, y: 0, zoom: 1 });
  const [canvasSize, setCanvasSize] = React.useState({ width: 0, height: 0 });
  const [selectedId, setSelectedId] = React.useState<string | null>(null);
  const [editingId, setEditingId] = React.useState<string | null>(null);
  const [drawingStroke, setDrawingStroke] = React.useState<StrokeItem | null>(null);
  const [spaceHeld, setSpaceHeld] = React.useState(false);
  const [dragActive, setDragActive] = React.useState(false);
  const [syncStatus, setSyncStatus] = React.useState<SyncStatus>("loading");
  /** 全屏查看中的图片（null 表示查看器关闭）。 */
  const [viewerImage, setViewerImage] = React.useState<ImageItem | null>(null);
  const [syncMessage, setSyncMessage] = React.useState("正在加载共享画布…");

  const viewRef = React.useRef(view);
  const spaceRef = React.useRef(false);
  const gestureRef = React.useRef<Gesture | null>(null);
  const drawingRef = React.useRef<StrokeItem | null>(null);
  const toolRef = React.useRef(tool);
  /** 触摸指针追踪（容器内坐标），仅 pointerType === "touch"。 */
  const touchPointersRef = React.useRef(new Map<number, CanvasPoint>());
  /** 双指捏合状态与参与捏合的两根手指 ID。 */
  const pinchRef = React.useRef<{ state: PinchState; ids: [number, number] } | null>(null);
  /** 全屏查看器是否打开：打开时屏蔽主画布全部快捷键（键盘监听里短路）。 */
  const viewerOpenRef = React.useRef(false);

  React.useEffect(() => {
    viewerOpenRef.current = viewerImage !== null;
  }, [viewerImage]);
  const itemsRef = React.useRef(items);
  const versionRef = React.useRef(0);
  const loadedRef = React.useRef(false);
  const lastSyncedSceneRef = React.useRef<string | null>(null);
  const savingRef = React.useRef(false);
  const saveTimerRef = React.useRef<number | null>(null);
  const flushSaveRef = React.useRef<() => Promise<void>>(async () => {});

  React.useEffect(() => {
    viewRef.current = view;
  }, [view]);

  React.useEffect(() => {
    toolRef.current = tool;
  }, [tool]);

  // 持久化 sessionItemIds：页面刷新后仍可擦除自己新增的内容
  React.useEffect(() => {
    try {
      sessionStorage.setItem("canvas-session-item-ids", JSON.stringify(sessionItemIds));
    } catch {
      // 浏览器禁用 sessionStorage 时忽略
    }
  }, [sessionItemIds]);

  // 页面挂载时恢复 sessionItemIds
  React.useEffect(() => {
    try {
      const saved = sessionStorage.getItem("canvas-session-item-ids");
      if (saved) {
        const ids = JSON.parse(saved);
        if (Array.isArray(ids)) {
          dispatch({ type: "restoreSessionItemIds", ids });
        }
      }
    } catch {
      // 浏览器禁用 sessionStorage 时忽略
    }
  }, [dispatch]);

  React.useEffect(() => {
    const el = containerRef.current;
    if (!el) return;
    const updateSize = () => {
      const rect = el.getBoundingClientRect();
      setCanvasSize((prev) =>
        prev.width === rect.width && prev.height === rect.height
          ? prev
          : { width: rect.width, height: rect.height },
      );
    };
    updateSize();
    const observer = new ResizeObserver(updateSize);
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  const queueSave = React.useCallback((delay = SAVE_DEBOUNCE_MS) => {
    if (saveTimerRef.current !== null) {
      window.clearTimeout(saveTimerRef.current);
    }
    saveTimerRef.current = window.setTimeout(() => {
      saveTimerRef.current = null;
      void flushSaveRef.current();
    }, delay);
  }, []);

  const flushSave = React.useCallback(async () => {
    if (savingRef.current) return;
    const sceneJson = serializeCanvasScene(itemsRef.current);
    if (sceneJson === lastSyncedSceneRef.current) return;
    savingRef.current = true;
    setSyncStatus("saving");
    setSyncMessage("正在保存到共享画布…");
    try {
      const saved = await saveSharedCanvas(sceneJson, versionRef.current);
      versionRef.current = saved.version;
      lastSyncedSceneRef.current = sceneJson;
      setSyncStatus("saved");
      setSyncMessage(`已保存 · 版本 ${saved.version}`);
    } catch (error) {
      if (error instanceof CanvasApiError && error.status === 400 && error.message.includes("版本冲突")) {
        try {
          const latest = await fetchSharedCanvas();
          const latestItems = parseCanvasScene(latest.sceneJson);
          versionRef.current = latest.version;
          lastSyncedSceneRef.current = serializeCanvasScene(latestItems);
          itemsRef.current = latestItems;
          dispatch({ type: "reset", items: latestItems });
          setSelectedId(null);
          setEditingId(null);
          setSyncStatus("saved");
          setSyncMessage(`画布已被其他用户更新，已加载最新内容 · 版本 ${latest.version}`);
          return;
        } catch (reloadError) {
          const message =
            reloadError instanceof Error ? reloadError.message : "重新加载共享画布失败";
          setSyncStatus("error");
          setSyncMessage(`保存失败：${message}`);
          return;
        }
      }
      const message = error instanceof Error ? error.message : "保存失败";
      setSyncStatus("error");
      setSyncMessage(`保存失败：${message}`);
    } finally {
      savingRef.current = false;
      if (serializeCanvasScene(itemsRef.current) !== lastSyncedSceneRef.current) {
        queueSave();
      }
    }
  }, [queueSave]);

  flushSaveRef.current = flushSave;

  // 首次进入加载全局共享画布
  React.useEffect(() => {
    let cancelled = false;
    void (async () => {
      try {
        const document = await fetchSharedCanvas();
        if (cancelled) return;
        const loadedItems = parseCanvasScene(document.sceneJson);
        versionRef.current = document.version;
        lastSyncedSceneRef.current = serializeCanvasScene(loadedItems);
        itemsRef.current = loadedItems;
        loadedRef.current = true;
        dispatch({ type: "reset", items: loadedItems });
        setSyncStatus("saved");
        setSyncMessage(`已加载 · 版本 ${document.version}`);
      } catch (error) {
        if (cancelled) return;
        loadedRef.current = true;
        const message = error instanceof Error ? error.message : "加载失败";
        setSyncStatus("error");
        setSyncMessage(`加载共享画布失败：${message}`);
      }
    })();
    const timer = saveTimerRef;
    return () => {
      cancelled = true;
      if (timer.current !== null) {
        window.clearTimeout(timer.current);
        timer.current = null;
      }
    };
  }, []);

  // 本地内容变化后防抖写入共享画布
  React.useEffect(() => {
    itemsRef.current = items;
    if (!loadedRef.current) return;
    if (serializeCanvasScene(items) === lastSyncedSceneRef.current) return;
    queueSave();
  }, [items, queueSave]);

  const chooseTool = React.useCallback((next: Tool) => {
    setTool(next);
    if (next !== "select") {
      setSelectedId(null);
    }
  }, []);

  const toWorldPoint = React.useCallback((clientX: number, clientY: number): CanvasPoint => {
    const rect = containerRef.current?.getBoundingClientRect();
    const current = viewRef.current;
    if (!rect) return { x: 0, y: 0 };
    return {
      x: (clientX - rect.left - current.x) / current.zoom,
      y: (clientY - rect.top - current.y) / current.zoom,
    };
  }, []);

  const capturePointer = React.useCallback((pointerId: number) => {
    try {
      containerRef.current?.setPointerCapture(pointerId);
    } catch {
      // 指针捕获失败不影响主流程（如指针已释放）
    }
  }, []);

  const releasePointer = React.useCallback((pointerId: number) => {
    try {
      if (containerRef.current?.hasPointerCapture(pointerId)) {
        containerRef.current.releasePointerCapture(pointerId);
      }
    } catch {
      // 忽略已释放的情况
    }
  }, []);

  // 滚轮：默认平移；Ctrl/⌘ + 滚轮以鼠标位置为锚点缩放
  React.useEffect(() => {
    const el = containerRef.current;
    if (!el) return;
    const onWheel = (event: WheelEvent) => {
      event.preventDefault();
      const rect = el.getBoundingClientRect();
      const cursorX = event.clientX - rect.left;
      const cursorY = event.clientY - rect.top;
      if (event.ctrlKey || event.metaKey) {
        const factor = Math.exp(-event.deltaY * 0.002);
        setView((prev) => {
          const zoom = clampZoom(prev.zoom * factor);
          const ratio = zoom / prev.zoom;
          return {
            zoom,
            x: cursorX - (cursorX - prev.x) * ratio,
            y: cursorY - (cursorY - prev.y) * ratio,
          };
        });
      } else {
        setView((prev) => ({
          ...prev,
          x: prev.x - event.deltaX,
          y: prev.y - event.deltaY,
        }));
      }
    };
    el.addEventListener("wheel", onWheel, { passive: false });
    return () => el.removeEventListener("wheel", onWheel);
  }, []);

  const zoomAroundCenter = React.useCallback((factor: number) => {
    const rect = containerRef.current?.getBoundingClientRect();
    const centerX = (rect?.width ?? 0) / 2;
    const centerY = (rect?.height ?? 0) / 2;
    setView((prev) => {
      const zoom = clampZoom(prev.zoom * factor);
      const ratio = zoom / prev.zoom;
      return {
        zoom,
        x: centerX - (centerX - prev.x) * ratio,
        y: centerY - (centerY - prev.y) * ratio,
      };
    });
  }, []);

  // 小地图点击/拖拽：把视口中心平移到指定世界坐标（zoom 不变）
  const centerViewportAt = React.useCallback((worldPoint: CanvasPoint) => {
    const rect = containerRef.current?.getBoundingClientRect();
    const width = rect?.width ?? 0;
    const height = rect?.height ?? 0;
    setView((prev) => ({
      ...prev,
      x: width / 2 - worldPoint.x * prev.zoom,
      y: height / 2 - worldPoint.y * prev.zoom,
    }));
  }, []);

  const addImageFiles = React.useCallback(
    (files: File[]) => {
      const imageFiles = files.filter((file) => file.type.startsWith("image/"));
      imageFiles.forEach((file, index) => {
        void (async () => {
          const objectUrl = URL.createObjectURL(file);
          try {
            const size = await new Promise<{ width: number; height: number }>(
              (resolve, reject) => {
                const probe = new window.Image();
                probe.onload = () => {
                  resolve({
                    width: probe.naturalWidth || 320,
                    height: probe.naturalHeight || 240,
                  });
                };
                probe.onerror = () => reject(new Error("无法读取图片"));
                probe.src = objectUrl;
              },
            );
            const asset = await uploadCanvasAsset(file);
            const maxDimension = 480;
            const scale = Math.min(
              1,
              maxDimension / Math.max(size.width, size.height, 1),
            );
            const width = Math.max(24, size.width * scale);
            const height = Math.max(24, size.height * scale);
            const rect = containerRef.current?.getBoundingClientRect();
            const current = viewRef.current;
            const viewWidth = rect?.width ?? 800;
            const viewHeight = rect?.height ?? 600;
            const centerX = (viewWidth / 2 - current.x) / current.zoom;
            const centerY = (viewHeight / 2 - current.y) / current.zoom;
            const offset = index * 28;
            const item: ImageItem = {
              id: createId(),
              kind: "image",
              x: centerX - width / 2 + offset,
              y: centerY - height / 2 + offset,
              width,
              height,
              src: asset.url,
            };
            dispatch({ type: "commit", updater: (currentItems) => [...currentItems, item] });
          } catch (error) {
            const message = error instanceof Error ? error.message : "上传失败";
            setSyncStatus("error");
            setSyncMessage(`图片上传失败：${message}`);
          } finally {
            URL.revokeObjectURL(objectUrl);
          }
        })();
      });
    },
    [],
  );

  // 支持 Ctrl/⌘+V 粘贴剪贴板图片
  React.useEffect(() => {
    const onPaste = (event: ClipboardEvent) => {
      if (isEditableTarget(event.target)) return;
      const files = Array.from(event.clipboardData?.files ?? []).filter((file) =>
        file.type.startsWith("image/"),
      );
      if (files.length === 0) return;
      event.preventDefault();
      addImageFiles(files);
    };
    window.addEventListener("paste", onPaste);
    return () => window.removeEventListener("paste", onPaste);
  }, [addImageFiles]);

  // 键盘：工具切换、撤销重做、删除、空格抓手（全屏查看器打开时全部失效）
  React.useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if (viewerOpenRef.current) return;
      if (event.code === "Space" && !isEditableTarget(event.target)) {
        event.preventDefault();
        if (!spaceRef.current) {
          spaceRef.current = true;
          setSpaceHeld(true);
        }
        return;
      }
      if (isEditableTarget(event.target)) return;

      const mod = event.metaKey || event.ctrlKey;
      const key = event.key.toLowerCase();
      if (mod && key === "z") {
        event.preventDefault();
        dispatch({ type: event.shiftKey ? "redo" : "undo" });
        return;
      }
      if (mod && key === "y") {
        event.preventDefault();
        dispatch({ type: "redo" });
        return;
      }
      if ((event.key === "Delete" || event.key === "Backspace") && selectedId) {
        // 只能删除本次会话新增的项，不得碰触共享画布已有内容
        if (!sessionItemIds.includes(selectedId)) return;
        event.preventDefault();
        dispatch({
          type: "commit",
          updater: (currentItems) => currentItems.filter((item) => item.id !== selectedId),
        });
        setSelectedId(null);
        return;
      }
      if (event.key === "Escape") {
        setSelectedId(null);
        return;
      }
      if (mod || event.altKey) return;
      if (key === "v") chooseTool("select");
      else if (key === "h") chooseTool("pan");
      else if (key === "p" || key === "b") chooseTool("pen");
      else if (key === "t") chooseTool("text");
      else if (key === "e") chooseTool("eraser");
    };
    const onKeyUp = (event: KeyboardEvent) => {
      if (event.code === "Space") {
        spaceRef.current = false;
        setSpaceHeld(false);
      }
    };
    const onBlur = () => {
      spaceRef.current = false;
      setSpaceHeld(false);
    };
    window.addEventListener("keydown", onKeyDown);
    window.addEventListener("keyup", onKeyUp);
    window.addEventListener("blur", onBlur);
    return () => {
      window.removeEventListener("keydown", onKeyDown);
      window.removeEventListener("keyup", onKeyUp);
      window.removeEventListener("blur", onBlur);
    };
  }, [selectedId, chooseTool]);

  const finishGesture = React.useCallback(
    (pointerId?: number) => {
      const gesture = gestureRef.current;
      if (!gesture) return;
      gestureRef.current = null;

      if (gesture.type === "draw") {
        const stroke = drawingRef.current;
        drawingRef.current = null;
        setDrawingStroke(null);
        if (stroke) {
          dispatch({
            type: "commit",
            updater: (currentItems) => [...currentItems, stroke],
          });
        }
      } else if (
        gesture.type === "erase" ||
        gesture.type === "move" ||
        gesture.type === "resize"
      ) {
        dispatch({ type: "endGesture" });
      }

      if (pointerId !== undefined) {
        releasePointer(pointerId);
      }
    },
    [dispatch, releasePointer],
  );

  // ---- 双指捏合（移动端缩放/平移）----
  // 触摸指针在 capture 阶段统一追踪：第二根手指按下即接管为捏合手势，
  // 正在进行的画笔/拖动/擦除手势被取消（画笔丢弃笔画，其余按历史规则收尾）。

  /** 取消进行中的单指手势：draw 丢弃笔画，erase/move/resize 结束并保留已发生的修改。 */
  const cancelActiveGesture = React.useCallback(() => {
    const gesture = gestureRef.current;
    gestureRef.current = null;
    if (!gesture) return;
    if (gesture.type === "draw") {
      drawingRef.current = null;
      setDrawingStroke(null);
    } else if (
      gesture.type === "erase" ||
      gesture.type === "move" ||
      gesture.type === "resize"
    ) {
      dispatch({ type: "endGesture" });
    }
    // pan 无历史与副作用，直接丢弃
  }, [dispatch]);

  /** 容器内坐标（client − 容器左上角）。 */
  const toContainerPoint = React.useCallback((clientX: number, clientY: number): CanvasPoint => {
    const rect = containerRef.current?.getBoundingClientRect();
    return { x: clientX - (rect?.left ?? 0), y: clientY - (rect?.top ?? 0) };
  }, []);

  /** 取触摸追踪中按按下顺序的前两根手指坐标。 */
  const firstTwoTouchPoints = React.useCallback((): [CanvasPoint, CanvasPoint] | null => {
    const points = [...touchPointersRef.current.values()];
    if (points.length < 2) return null;
    return [points[0]!, points[1]!];
  }, []);

  const beginPinchFromTouch = React.useCallback(() => {
    const pair = firstTwoTouchPoints();
    if (!pair) return false;
    pinchRef.current = {
      state: beginPinch(pair[0], pair[1], viewRef.current),
      ids: [[...touchPointersRef.current.keys()][0]!, [...touchPointersRef.current.keys()][1]!],
    };
    return true;
  }, [firstTwoTouchPoints]);

  const handlePointerDownCapture = (event: React.PointerEvent<HTMLElement>) => {
    if (event.pointerType !== "touch") return;
    touchPointersRef.current.set(event.pointerId, toContainerPoint(event.clientX, event.clientY));
    // 捏合进行中：忽略后续手指，也不让任何元素响应
    if (pinchRef.current) {
      event.stopPropagation();
      event.preventDefault();
      return;
    }
    if (touchPointersRef.current.size === 2) {
      cancelActiveGesture();
      if (beginPinchFromTouch()) {
        event.stopPropagation();
        event.preventDefault();
        return;
      }
    }
    // 单指：放行给原有工具/手势逻辑
  };

  const handlePointerMoveCapture = (event: React.PointerEvent<HTMLElement>) => {
    if (!touchPointersRef.current.has(event.pointerId)) return;
    touchPointersRef.current.set(event.pointerId, toContainerPoint(event.clientX, event.clientY));
    if (!pinchRef.current) return;
    const pair = firstTwoTouchPoints();
    if (!pair) return;
    const next = pinchToViewport(pinchRef.current.state, pair[0], pair[1]);
    // 同步 viewRef：捏合结束转单指平移时需要最新的原点
    viewRef.current = next;
    setView(next);
    event.stopPropagation();
    event.preventDefault();
  };

  const handlePointerUpCapture = (event: React.PointerEvent<HTMLElement>) => {
    if (!touchPointersRef.current.has(event.pointerId)) return;
    touchPointersRef.current.delete(event.pointerId);
    if (!pinchRef.current) return;
    const { ids } = pinchRef.current;
    if (event.pointerId !== ids[0] && event.pointerId !== ids[1]) {
      // 第三根手指抬起：不影响捏合
      event.stopPropagation();
      return;
    }
    const remaining = [...touchPointersRef.current.keys()];
    if (remaining.length >= 2) {
      // 剩余手指仍够两根：无缝重建捏合
      beginPinchFromTouch();
    } else if (remaining.length === 1) {
      // 剩单指：转为平移手势，抬起后继续拖动
      pinchRef.current = null;
      const rect = containerRef.current?.getBoundingClientRect();
      const rest = touchPointersRef.current.get(remaining[0]!);
      gestureRef.current = {
        type: "pan",
        startX: (rest?.x ?? 0) + (rect?.left ?? 0),
        startY: (rest?.y ?? 0) + (rect?.top ?? 0),
        originX: viewRef.current.x,
        originY: viewRef.current.y,
      };
      try {
        containerRef.current?.setPointerCapture(remaining[0]!);
      } catch {
        // 指针已释放时捕获失败不影响主流程
      }
    } else {
      pinchRef.current = null;
    }
    event.stopPropagation();
  };

  const handleCanvasPointerDown = (event: React.PointerEvent<HTMLElement>) => {
    if (event.button === 1 || tool === "pan" || spaceRef.current) {
      event.preventDefault();
      gestureRef.current = {
        type: "pan",
        startX: event.clientX,
        startY: event.clientY,
        originX: viewRef.current.x,
        originY: viewRef.current.y,
      };
      capturePointer(event.pointerId);
      return;
    }
    if (event.button !== 0) return;

    const point = toWorldPoint(event.clientX, event.clientY);

    if (tool === "pen") {
      const stroke: StrokeItem = {
        id: createId(),
        kind: "stroke",
        points: [point],
        color,
        width: brushSize,
      };
      drawingRef.current = stroke;
      setDrawingStroke(stroke);
      gestureRef.current = { type: "draw", strokeId: stroke.id };
      capturePointer(event.pointerId);
      return;
    }

    if (tool === "text") {
      event.preventDefault();
      const item: TextItem = {
        id: createId(),
        kind: "text",
        x: point.x,
        y: point.y,
        text: "",
        color,
        fontSize: 24,
      };
      dispatch({ type: "commit", updater: (currentItems) => [...currentItems, item] });
      dispatch({ type: "beginGesture" });
      setSelectedId(item.id);
      setEditingId(item.id);
      setTool("select");
      return;
    }

    if (tool === "eraser") {
      dispatch({ type: "beginGesture" });
      dispatch({
        type: "eraseAt",
        x: point.x,
        y: point.y,
        radius: Math.max(12, brushSize) / viewRef.current.zoom,
      });
      gestureRef.current = { type: "erase" };
      capturePointer(event.pointerId);
      return;
    }

    setSelectedId(null);
  };

  const handleItemPointerDown = (
    event: React.PointerEvent<HTMLElement>,
    item: TextItem | ImageItem,
  ) => {
    if (toolRef.current !== "select") return;
    if (spaceRef.current || event.button === 1) return;
    if (event.button !== 0) return;
    event.stopPropagation();
    setSelectedId(item.id);
    dispatch({ type: "beginGesture" });
    gestureRef.current = {
      type: "move",
      itemId: item.id,
      startWorld: toWorldPoint(event.clientX, event.clientY),
      originX: item.x,
      originY: item.y,
    };
    capturePointer(event.pointerId);
  };

  const handleResizePointerDown = (
    event: React.PointerEvent<HTMLButtonElement>,
    item: ImageItem,
  ) => {
    if (event.button !== 0) return;
    event.stopPropagation();
    event.preventDefault();
    setSelectedId(item.id);
    dispatch({ type: "beginGesture" });
    gestureRef.current = {
      type: "resize",
      itemId: item.id,
      startWorld: toWorldPoint(event.clientX, event.clientY),
      originWidth: item.width,
      originHeight: item.height,
      aspect: item.width / item.height,
    };
    capturePointer(event.pointerId);
  };

  const handlePointerMove = (event: React.PointerEvent<HTMLElement>) => {
    const gesture = gestureRef.current;
    if (!gesture) return;

    if (gesture.type === "pan") {
      setView((prev) => ({
        ...prev,
        x: gesture.originX + (event.clientX - gesture.startX),
        y: gesture.originY + (event.clientY - gesture.startY),
      }));
      return;
    }

    const point = toWorldPoint(event.clientX, event.clientY);

    if (gesture.type === "draw") {
      const current = drawingRef.current;
      if (!current) return;
      const last = current.points[current.points.length - 1];
      if (
        last &&
        Math.hypot(point.x - last.x, point.y - last.y) <
          0.5 / viewRef.current.zoom
      ) {
        return;
      }
      const next: StrokeItem = { ...current, points: [...current.points, point] };
      drawingRef.current = next;
      setDrawingStroke(next);
      return;
    }

    if (gesture.type === "move") {
      const dx = point.x - gesture.startWorld.x;
      const dy = point.y - gesture.startWorld.y;
      dispatch({
        type: "live",
        updater: (currentItems) =>
          currentItems.map((item) =>
            item.id === gesture.itemId && (item.kind === "text" || item.kind === "image")
              ? { ...item, x: gesture.originX + dx, y: gesture.originY + dy }
              : item,
          ),
      });
      return;
    }

    if (gesture.type === "resize") {
      const dx = point.x - gesture.startWorld.x;
      const width = Math.max(24, gesture.originWidth + dx);
      const height = Math.max(24, width / gesture.aspect);
      dispatch({
        type: "live",
        updater: (currentItems) =>
          currentItems.map((item) =>
            item.id === gesture.itemId && item.kind === "image"
              ? { ...item, width, height }
              : item,
          ),
      });
      return;
    }

    if (gesture.type === "erase") {
      dispatch({
        type: "eraseAt",
        x: point.x,
        y: point.y,
        radius: Math.max(12, brushSize) / viewRef.current.zoom,
      });
    }
  };

  const handlePointerUp = (event: React.PointerEvent<HTMLElement>) => {
    finishGesture(event.pointerId);
  };

  const handleLostPointerCapture = () => {
    if (gestureRef.current) {
      finishGesture();
    }
  };

  const startEditing = React.useCallback(
    (id: string) => {
      dispatch({ type: "beginGesture" });
      setSelectedId(id);
      setEditingId(id);
    },
    [],
  );

  const finishEditing = React.useCallback(
    (id: string, text: string) => {
      setEditingId(null);
      dispatch({ type: "endGesture" });
      if (!text.trim()) {
        // 只能删除本次会话新增的项，不得碰触共享画布已有内容
        if (!sessionItemIds.includes(id)) {
          setSelectedId(null);
          return;
        }
        dispatch({
          type: "commit",
          updater: (currentItems) => currentItems.filter((item) => item.id !== id),
        });
        setSelectedId((current) => (current === id ? null : current));
      }
    },
    [sessionItemIds],
  );

  const updateText = React.useCallback((id: string, text: string) => {
    dispatch({
      type: "live",
      updater: (currentItems) =>
        currentItems.map((item) =>
          item.id === id && item.kind === "text" ? { ...item, text } : item,
        ),
    });
  }, []);

  const handleDragOver = (event: React.DragEvent<HTMLElement>) => {
    if (!Array.from(event.dataTransfer.types).includes("Files")) return;
    event.preventDefault();
    event.dataTransfer.dropEffect = "copy";
    setDragActive(true);
  };

  const handleDragLeave = (event: React.DragEvent<HTMLElement>) => {
    if (event.currentTarget.contains(event.relatedTarget as Node | null)) return;
    setDragActive(false);
  };

  const handleDrop = (event: React.DragEvent<HTMLElement>) => {
    event.preventDefault();
    setDragActive(false);
    const files = Array.from(event.dataTransfer.files);
    if (files.length > 0) addImageFiles(files);
  };

  const gridSize = 24 * view.zoom;
  const gridStyle: React.CSSProperties = {
    backgroundImage:
      "linear-gradient(to right, rgba(148, 163, 184, 0.18) 1px, transparent 1px), linear-gradient(to bottom, rgba(148, 163, 184, 0.18) 1px, transparent 1px)",
    backgroundSize: `${gridSize}px ${gridSize}px`,
    backgroundPosition: `${view.x}px ${view.y}px`,
  };

  const cursorClass =
    spaceHeld || tool === "pan"
      ? "cursor-grab active:cursor-grabbing"
      : tool === "pen"
        ? "cursor-crosshair"
        : tool === "text"
          ? "cursor-text"
          : tool === "eraser"
            ? "cursor-cell"
            : "cursor-default";

  const editingItem = editingId
    ? (items.find((item) => item.id === editingId && item.kind === "text") as
        | TextItem
        | undefined)
    : undefined;

  // 仅渲染视口内可见元素，视口外图片不会发起加载
  const visibleItems = React.useMemo(
    () => getVisibleItems(items, view, canvasSize.width, canvasSize.height),
    [items, view, canvasSize.width, canvasSize.height],
  );

  return (
    <main
      ref={containerRef}
      className={cn(
        "relative h-full w-full touch-none select-none overflow-hidden bg-background",
        cursorClass,
      )}
      style={gridStyle}
      onPointerDownCapture={handlePointerDownCapture}
      onPointerMoveCapture={handlePointerMoveCapture}
      onPointerUpCapture={handlePointerUpCapture}
      onPointerCancelCapture={handlePointerUpCapture}
      onPointerDown={handleCanvasPointerDown}
      onPointerMove={handlePointerMove}
      onPointerUp={handlePointerUp}
      onPointerCancel={handlePointerUp}
      onLostPointerCapture={handleLostPointerCapture}
      onDragOver={handleDragOver}
      onDragLeave={handleDragLeave}
      onDrop={handleDrop}
    >
      {/* 世界层：统一应用平移 + 缩放 */}
      <div
        className="absolute left-0 top-0 origin-top-left"
        style={{
          transform: `translate3d(${view.x}px, ${view.y}px, 0) scale(${view.zoom})`,
          transformOrigin: "0 0",
        }}
      >
        <svg
          className="pointer-events-none absolute left-0 top-0 overflow-visible"
          width={1}
          height={1}
          aria-hidden="true"
        >
          {visibleItems.map((item) =>
            item.kind === "stroke" ? (
              <path
                key={item.id}
                d={pointsToPath(item.points)}
                fill="none"
                stroke={item.color}
                strokeWidth={item.width}
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            ) : null,
          )}
          {drawingStroke ? (
            <path
              d={pointsToPath(drawingStroke.points)}
              fill="none"
              stroke={drawingStroke.color}
              strokeWidth={drawingStroke.width}
              strokeLinecap="round"
              strokeLinejoin="round"
            />
          ) : null}
        </svg>

        {visibleItems.map((item) => {
          if (item.kind === "stroke") return null;

          if (item.kind === "text") {
            if (editingId === item.id) return null;
            if (!item.text) return null;
            return (
              <div
                key={item.id}
                data-canvas-item="text"
                className={cn(
                  "absolute whitespace-pre select-none",
                  tool === "select" ? "cursor-move" : "pointer-events-none",
                  selectedId === item.id && "ring-2 ring-primary ring-offset-2 ring-offset-background",
                )}
                style={{
                  left: item.x,
                  top: item.y,
                  color: item.color,
                  fontSize: item.fontSize,
                  lineHeight: 1.3,
                  fontFamily: "inherit",
                }}
                onPointerDown={(event) => handleItemPointerDown(event, item)}
                onDoubleClick={(event) => {
                  if (tool !== "select") return;
                  event.stopPropagation();
                  startEditing(item.id);
                }}
              >
                {item.text}
              </div>
            );
          }

          return (
            <div
              key={item.id}
              data-canvas-item="image"
              className={cn(
                "absolute select-none rounded",
                tool === "select" ? "cursor-move" : "pointer-events-none",
                selectedId === item.id && "ring-2 ring-primary ring-offset-2 ring-offset-background",
              )}
              style={{
                left: item.x,
                top: item.y,
                width: item.width,
                height: item.height,
              }}
              onPointerDown={(event) => handleItemPointerDown(event, item)}
              onDoubleClick={(event) => {
                if (tool !== "select") return;
                event.stopPropagation();
                setViewerImage(item);
              }}
            >
              <img
                src={item.src}
                alt="画布图片"
                draggable={false}
                className="block h-full w-full rounded object-fill select-none"
                onDoubleClick={(event) => event.stopPropagation()}
              />
              {selectedId === item.id && tool === "select" ? (
                <>
                  {/* 图片上方浮动按钮组：缩小 / 全屏 / 放大（屏幕恒定尺寸，计入撤销历史） */}
                  <div
                    className="absolute left-1/2 z-10 flex -translate-x-1/2 items-center gap-1 rounded-lg border border-border bg-background/95 p-0.5 shadow"
                    style={{
                      bottom: `calc(100% + ${6 / view.zoom}px)`,
                      transform: `translateX(-50%) scale(${1 / view.zoom})`,
                      transformOrigin: "bottom center",
                    }}
                    onPointerDown={(event) => event.stopPropagation()}
                    onDoubleClick={(event) => event.stopPropagation()}
                  >
                    <button
                      type="button"
                      title="缩小（10%）"
                      aria-label="缩小图片"
                      onClick={() =>
                        dispatch({
                          type: "commit",
                          updater: (currentItems) =>
                            currentItems.map((current) =>
                              current.id === item.id && current.kind === "image"
                                ? resizeImageAroundCenter(current, 0.9)
                                : current,
                            ),
                        })
                      }
                      className="inline-flex size-7 items-center justify-center rounded-md text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"
                    >
                      <Minus className="size-3.5" />
                    </button>
                    <button
                      type="button"
                      title="全屏查看（或双击图片）"
                      aria-label="全屏查看图片"
                      onClick={() => setViewerImage(item)}
                      className="inline-flex size-7 items-center justify-center rounded-md text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"
                    >
                      <Maximize2 className="size-3.5" />
                    </button>
                    <button
                      type="button"
                      title="放大（10%）"
                      aria-label="放大图片"
                      onClick={() =>
                        dispatch({
                          type: "commit",
                          updater: (currentItems) =>
                            currentItems.map((current) =>
                              current.id === item.id && current.kind === "image"
                                ? resizeImageAroundCenter(current, 1.1)
                                : current,
                            ),
                        })
                      }
                      className="inline-flex size-7 items-center justify-center rounded-md text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"
                    >
                      <Plus className="size-3.5" />
                    </button>
                  </div>
                  <button
                    type="button"
                    aria-label="调整图片大小"
                    onPointerDown={(event) => handleResizePointerDown(event, item)}
                    className="absolute block cursor-nwse-resize rounded-sm border-2 border-background bg-primary shadow"
                    style={{
                      width: 12 / view.zoom,
                      height: 12 / view.zoom,
                      right: -6 / view.zoom,
                      bottom: -6 / view.zoom,
                    }}
                  />
                </>
              ) : null}
            </div>
          );
        })}

        {editingItem ? (
          <TextItemEditor
            key={editingItem.id}
            item={editingItem}
            onChange={(value) => updateText(editingItem.id, value)}
            onFinish={(value) => finishEditing(editingItem.id, value)}
          />
        ) : null}
      </div>

      {/* 共享画布同步状态 */}
      <div
        data-canvas-sync-status={syncStatus}
        className={cn(
          "pointer-events-none absolute right-4 top-4 z-20 max-w-[min(22rem,calc(100%-2rem))] truncate rounded-xl border border-border bg-background/90 px-3 py-1.5 text-xs shadow-sm backdrop-blur",
          syncStatus === "error" ? "text-destructive" : "text-muted-foreground",
        )}
        title={syncMessage}
      >
        {syncMessage}
      </div>

      {/* 空状态引导 */}
      {items.length === 0 && !drawingStroke && syncStatus !== "loading" ? (
        <div className="pointer-events-none absolute inset-0 z-10 flex items-center justify-center p-6">
          <div className="rounded-2xl border border-dashed border-border bg-background/75 px-6 py-5 text-center shadow-sm backdrop-blur">
            <div className="text-base font-medium text-foreground">无限画布</div>
            <div className="mt-1 text-xs text-muted-foreground">
              选择画笔、文字，或上传 / 拖入 / 粘贴图片开始创作
            </div>
          </div>
        </div>
      ) : null}

      {/* 主工具栏 */}
      <div
        className="absolute left-4 top-4 z-20 flex max-w-[calc(100%-2rem)] flex-wrap items-center gap-1 rounded-2xl border border-border bg-background/90 p-1.5 shadow-lg backdrop-blur"
        onPointerDown={(event) => event.stopPropagation()}
      >
        {TOOL_DEFINITIONS.map((definition) => {
          const Icon = definition.icon;
          const active = tool === definition.id;
          return (
            <button
              key={definition.id}
              type="button"
              title={`${definition.label}（${definition.shortcut}）`}
              aria-label={definition.label}
              aria-pressed={active}
              data-tool={definition.id}
              onClick={() => chooseTool(definition.id)}
              className={cn(
                "inline-flex size-9 items-center justify-center rounded-lg text-muted-foreground transition-colors hover:bg-muted hover:text-foreground",
                active && "bg-primary/10 text-primary",
              )}
            >
              <Icon className="size-4" />
            </button>
          );
        })}

        <div className="mx-1 h-6 w-px bg-border" />

        <label
          className="relative inline-flex size-9 cursor-pointer items-center justify-center rounded-lg hover:bg-muted"
          title="画笔/文字颜色"
        >
          <span
            className="size-5 rounded-full border border-border shadow-inner"
            style={{ backgroundColor: color }}
          />
          <input
            type="color"
            value={color}
            aria-label="画笔/文字颜色"
            onChange={(event) => setColor(event.target.value)}
            className="sr-only"
          />
        </label>

        <label
          className="flex items-center gap-1.5 px-1 text-xs text-muted-foreground"
          title="画笔/橡皮大小"
        >
          <span className="hidden sm:inline">粗细</span>
          <input
            type="range"
            min={1}
            max={32}
            value={brushSize}
            aria-label="画笔/橡皮大小"
            onChange={(event) => setBrushSize(Number(event.target.value))}
            className="w-20 accent-primary"
          />
          <span className="w-5 text-right tabular-nums">{brushSize}</span>
        </label>

        <div className="mx-1 h-6 w-px bg-border" />

        <button
          type="button"
          title="上传图片（也可拖入或 Ctrl/⌘+V 粘贴）"
          aria-label="上传图片"
          onClick={() => fileInputRef.current?.click()}
          className="inline-flex size-9 items-center justify-center rounded-lg text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"
        >
          <ImagePlus className="size-4" />
        </button>
        <input
          ref={fileInputRef}
          type="file"
          accept="image/*"
          multiple
          className="hidden"
          onChange={(event) => {
            const files = Array.from(event.target.files ?? []);
            if (files.length > 0) addImageFiles(files);
            event.target.value = "";
          }}
        />

        <div className="mx-1 h-6 w-px bg-border" />

        <button
          type="button"
          title="撤销（Ctrl/⌘+Z）"
          aria-label="撤销"
          disabled={state.past.length === 0}
          onClick={() => dispatch({ type: "undo" })}
          className="inline-flex size-9 items-center justify-center rounded-lg text-muted-foreground transition-colors hover:bg-muted hover:text-foreground disabled:cursor-not-allowed disabled:opacity-35"
        >
          <Undo2 className="size-4" />
        </button>
        <button
          type="button"
          title="重做（Ctrl/⌘+Shift+Z）"
          aria-label="重做"
          disabled={state.future.length === 0}
          onClick={() => dispatch({ type: "redo" })}
          className="inline-flex size-9 items-center justify-center rounded-lg text-muted-foreground transition-colors hover:bg-muted hover:text-foreground disabled:cursor-not-allowed disabled:opacity-35"
        >
          <Redo2 className="size-4" />
        </button>
      </div>

      {/* 缩放控制 */}
      <div
        className="absolute bottom-4 left-4 z-20 flex items-center gap-1 rounded-2xl border border-border bg-background/90 p-1.5 shadow-lg backdrop-blur"
        onPointerDown={(event) => event.stopPropagation()}
      >
        <button
          type="button"
          title="缩小"
          aria-label="缩小"
          onClick={() => zoomAroundCenter(1 / 1.2)}
          className="inline-flex size-8 items-center justify-center rounded-lg text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"
        >
          <Minus className="size-4" />
        </button>
        <span className="w-14 text-center text-xs tabular-nums text-muted-foreground">
          {Math.round(view.zoom * 100)}%
        </span>
        <button
          type="button"
          title="放大"
          aria-label="放大"
          onClick={() => zoomAroundCenter(1.2)}
          className="inline-flex size-8 items-center justify-center rounded-lg text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"
        >
          <Plus className="size-4" />
        </button>
        <div className="mx-0.5 h-5 w-px bg-border" />
        <button
          type="button"
          title="重置视图"
          aria-label="重置视图"
          onClick={() => setView({ x: 0, y: 0, zoom: 1 })}
          className="inline-flex size-8 items-center justify-center rounded-lg text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"
        >
          <RotateCcw className="size-4" />
        </button>
      </div>

      {/* 小地图：始终显示，点击/拖拽定位视口 */}
      <CanvasMinimap
        items={items}
        view={view}
        canvasWidth={canvasSize.width}
        canvasHeight={canvasSize.height}
        onViewportCenter={centerViewportAt}
      />

      {/* 拖拽图片提示 */}
      {dragActive ? (
        <div className="pointer-events-none absolute inset-0 z-30 flex items-center justify-center bg-primary/5 ring-2 ring-inset ring-primary">
          <div className="rounded-xl border border-primary/40 bg-background/95 px-5 py-3 text-sm font-medium text-primary shadow-lg">
            松开以添加图片
          </div>
        </div>
      ) : null}

      {/* 双击图片的全屏查看器 */}
      {viewerImage ? (
        <CanvasImageViewer image={viewerImage} onClose={() => setViewerImage(null)} />
      ) : null}
    </main>
  );
}
