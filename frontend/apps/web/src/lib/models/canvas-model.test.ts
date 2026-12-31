import { describe, expect, it } from "vitest";

import {
  beginPinch,
  canvasReducer,
  clampZoom,
  computeMinimapProjection,
  computeWorldBounds,
  createCanvasState,
  fitImageToViewport,
  getVisibleItems,
  itemHitsPoint,
  MAX_ZOOM,
  MIN_IMAGE_SIZE,
  MIN_ZOOM,
  parseCanvasScene,
  pinchToViewport,
  pointsToPath,
  resizeImageAroundCenter,
  serializeCanvasScene,
  worldFromMinimapPoint,
  type CanvasItem,
  type CanvasViewport,
  type ImageItem,
  type StrokeItem,
  type TextItem,
} from "@/lib/models/canvas-model";

const text: TextItem = {
  id: "text-1",
  kind: "text",
  x: 10,
  y: 20,
  text: "你好",
  color: "#000",
  fontSize: 24,
};

const image: ImageItem = {
  id: "image-1",
  kind: "image",
  x: 100,
  y: 100,
  width: 200,
  height: 100,
  src: "data:image/png;base64,xxx",
};

const stroke: StrokeItem = {
  id: "stroke-1",
  kind: "stroke",
  points: [
    { x: 0, y: 0 },
    { x: 10, y: 0 },
  ],
  color: "#000",
  width: 4,
};

describe("canvasReducer", () => {
  it("commit 记录历史并支持 undo / redo", () => {
    let state = createCanvasState();
    state = canvasReducer(state, {
      type: "commit",
      updater: (items) => [...items, text],
    });
    expect(state.items).toHaveLength(1);
    expect(state.past).toHaveLength(1);

    state = canvasReducer(state, { type: "undo" });
    expect(state.items).toEqual([]);
    expect(state.future).toHaveLength(1);

    state = canvasReducer(state, { type: "redo" });
    expect(state.items).toHaveLength(1);
    expect(state.past).toHaveLength(1);
  });

  it("手势期间多次 live 更新只合并为一步历史", () => {
    let state = createCanvasState([image]);
    state = canvasReducer(state, { type: "beginGesture" });
    for (let i = 1; i <= 3; i += 1) {
      state = canvasReducer(state, {
        type: "live",
        updater: (items) =>
          items.map((item) =>
            item.kind === "image" && item.id === image.id ? { ...item, x: item.x + 10 } : item,
          ),
      });
    }
    state = canvasReducer(state, { type: "endGesture" });
    expect((state.items[0] as ImageItem).x).toBe(130);
    expect(state.past).toHaveLength(1);

    state = canvasReducer(state, { type: "undo" });
    expect((state.items[0] as ImageItem).x).toBe(100);
  });

  it("点击未移动的手势不产生历史记录", () => {
    let state = createCanvasState([text]);
    state = canvasReducer(state, { type: "beginGesture" });
    state = canvasReducer(state, { type: "endGesture" });
    expect(state.past).toHaveLength(0);
  });

  it("eraseAt 命中文字/图片/笔迹并可整体撤销", () => {
    // 仅本次会话新增的项才会被橡皮擦擦除
    let state = createCanvasState();
    state = canvasReducer(state, {
      type: "commit",
      updater: (items) => [...items, text, image, stroke],
    });
    expect(state.sessionItemIds).toEqual(["text-1", "image-1", "stroke-1"]);
    state = canvasReducer(state, { type: "beginGesture" });
    state = canvasReducer(state, { type: "eraseAt", x: 15, y: 25, radius: 2 });
    expect(state.items.map((item) => item.id)).toEqual(["image-1", "stroke-1"]);
    state = canvasReducer(state, { type: "eraseAt", x: 5, y: 0, radius: 4 });
    expect(state.items.map((item) => item.id)).toEqual(["image-1"]);
    state = canvasReducer(state, { type: "endGesture" });
    // commit 已压入 1 个历史（空快照），endGesture 又压入手势基准快照，共 2 个
    expect(state.past).toHaveLength(2);

    state = canvasReducer(state, { type: "undo" });
    expect(state.items).toHaveLength(3);
  });

  it("eraseAt 不擦除共享画布已有项（非当前会话新增）", () => {
    // reset 加载的共享画布项不在 sessionItemIds 中，橡皮擦不应碰触
    let state = createCanvasState([text, image, stroke]);
    expect(state.sessionItemIds).toEqual([]);
    state = canvasReducer(state, { type: "beginGesture" });
    state = canvasReducer(state, { type: "eraseAt", x: 15, y: 25, radius: 2 });
    expect(state.items.map((item) => item.id)).toEqual(["text-1", "image-1", "stroke-1"]);
    state = canvasReducer(state, { type: "eraseAt", x: 5, y: 0, radius: 4 });
    expect(state.items.map((item) => item.id)).toEqual(["text-1", "image-1", "stroke-1"]);
    state = canvasReducer(state, { type: "endGesture" });
    expect(state.past).toHaveLength(0);
  });

  it("eraseAt 未命中时返回原引用", () => {
    const state = createCanvasState([image]);
    const next = canvasReducer(state, { type: "eraseAt", x: 999, y: 999, radius: 1 });
    expect(next).toBe(state);
  });
});

describe("hit testing & path", () => {
  it("itemHitsPoint 对文字/图片/笔迹生效", () => {
    const items: CanvasItem[] = [text, image, stroke];
    expect(itemHitsPoint(items[0] ?? text, 15, 25, 1)).toBe(true);
    expect(itemHitsPoint(items[0] ?? text, 500, 500, 1)).toBe(false);
    expect(itemHitsPoint(items[1] ?? image, 150, 150, 1)).toBe(true);
    expect(itemHitsPoint(items[1] ?? image, 350, 150, 1)).toBe(false);
    expect(itemHitsPoint(items[2] ?? stroke, 5, 2, 1)).toBe(true);
    expect(itemHitsPoint(items[2] ?? stroke, 5, 50, 1)).toBe(false);
  });

  it("pointsToPath 输出 SVG path，单点生成可见圆点", () => {
    expect(pointsToPath([])).toBe("");
    expect(pointsToPath([{ x: 1, y: 2 }])).toBe("M 1 2 L 1.01 2");
    expect(pointsToPath([{ x: 0, y: 0 }, { x: 10.555, y: 2 }])).toBe("M 0 0 L 10.56 2");
  });
});

describe("viewport culling", () => {
  const farImage: ImageItem = { ...image, id: "image-far", x: 2000, y: 2000 };
  const farStroke: StrokeItem = {
    id: "stroke-far",
    kind: "stroke",
    points: [
      { x: 3000, y: 3000 },
      { x: 3010, y: 3000 },
    ],
    color: "#000",
    width: 4,
  };
  const farText: TextItem = { ...text, id: "text-far", x: 1500, y: 1500 };

  it("只返回当前视口内的图片、文字与笔迹", () => {
    const items: CanvasItem[] = [text, image, stroke, farImage, farStroke, farText];
    const visible = getVisibleItems(items, { x: 0, y: 0, zoom: 1 }, 800, 600);
    expect(visible.map((item) => item.id)).toEqual(["text-1", "image-1", "stroke-1"]);
  });

  it("平移/缩放后可见范围跟随视口变化", () => {
    const items: CanvasItem[] = [text, image, farImage];
    // 平移到右下角使 farImage 进入视口
    const moved = getVisibleItems(items, { x: -1800, y: -1800, zoom: 1 }, 800, 600);
    expect(moved.map((item) => item.id)).toContain("image-far");
    expect(moved.map((item) => item.id)).not.toContain("text-1");
    // 缩小后可见世界范围变大
    const zoomedOut = getVisibleItems(items, { x: 0, y: 0, zoom: 0.2 }, 800, 600);
    expect(zoomedOut.map((item) => item.id)).toEqual(
      expect.arrayContaining(["text-1", "image-1", "image-far"]),
    );
  });

  it("容器尺寸为 0 时不渲染任何元素", () => {
    expect(getVisibleItems([text], { x: 0, y: 0, zoom: 1 }, 0, 600)).toEqual([]);
  });
});

describe("scene serialization", () => {
  it("序列化后可完整还原各类型元素", () => {
    const items: CanvasItem[] = [text, image, stroke];
    const parsed = parseCanvasScene(serializeCanvasScene(items));
    expect(parsed).toEqual(items);
  });

  it("空场景、非法 JSON 与脏数据安全降级", () => {
    expect(parseCanvasScene("{}")).toEqual([]);
    expect(parseCanvasScene("not-json")).toEqual([]);
    expect(parseCanvasScene(null)).toEqual([]);
    const dirty = JSON.stringify({
      items: [
        { id: "bad-1", kind: "unknown" },
        { id: "bad-2", kind: "image", x: "NaN", y: 0, width: 1, height: 1, src: "x" },
        { id: "", kind: "text", x: 0, y: 0, text: "x", color: "#000", fontSize: 12 },
        text,
      ],
    });
    expect(parseCanvasScene(dirty)).toEqual([text]);
  });

  it("reset 动作替换内容并清空历史", () => {
    let state = createCanvasState([text]);
    state = canvasReducer(state, { type: "commit", updater: () => [text, image] });
    expect(state.past).toHaveLength(1);
    state = canvasReducer(state, { type: "reset", items: [stroke] });
    expect(state.items).toEqual([stroke]);
    expect(state.past).toHaveLength(0);
    expect(state.future).toHaveLength(0);
  });

  it("reset 动作保留 sessionItemIds，模拟页面刷新后加载共享画布", () => {
    // 模拟用户先新增了内容，sessionItemIds 记录了新增项
    let state = createCanvasState();
    state = canvasReducer(state, {
      type: "commit",
      updater: () => [text, image],
    });
    expect(state.sessionItemIds).toEqual(["text-1", "image-1"]);

    // 模拟页面刷新后加载共享画布，reset 应保留 sessionItemIds
    state = canvasReducer(state, { type: "reset", items: [stroke] });
    expect(state.items).toEqual([stroke]);
    expect(state.sessionItemIds).toEqual(["text-1", "image-1"]);

    // 橡皮擦仍可擦除之前新增的项（如果画布里有的话）
    state = canvasReducer(state, {
      type: "commit",
      updater: () => [stroke, text],
    });
    state = canvasReducer(state, { type: "eraseAt", x: 10, y: 20, radius: 2 });
    // text-1 在 sessionItemIds 中，且命中擦除范围，应被擦除
    expect(state.items.map((item) => item.id)).toEqual(["stroke-1"]);
  });
});

describe("minimap projection", () => {
  it("computeWorldBounds 空画布返回 null", () => {
    expect(computeWorldBounds([])).toBeNull();
  });

  it("computeWorldBounds 覆盖全部元素并含笔迹线宽", () => {
    const farImage: ImageItem = { ...image, id: "image-far", x: 500, y: 400 };
    const bounds = computeWorldBounds([
      { id: "s", kind: "stroke", points: [{ x: 10, y: 10 }, { x: 110, y: 60 }], color: "#000", width: 8 },
      farImage,
    ]);
    // 笔迹：点 (10,10)-(110,60)，线宽 8 → 外扩 4
    expect(bounds?.left).toBeCloseTo(6);
    expect(bounds?.top).toBeCloseTo(6);
    expect(bounds?.right).toBeCloseTo(700); // farImage: 500+200
    expect(bounds?.bottom).toBeCloseTo(500); // farImage: 400+100
  });

  it("computeMinimapProjection 等比缩放并居中", () => {
    // 世界 100×100，容器 160×120，边距 8 → 内区 144×104，scale=1.04
    const p = computeMinimapProjection({ left: 0, top: 0, right: 100, bottom: 100 }, 160, 120, 8);
    expect(p.scale).toBeCloseTo(1.04);
    // 内容投影后 104×104：水平居中 (160-104)/2=28，垂直正好填满 (120-104)/2=8
    expect(p.offsetX).toBeCloseTo(28);
    expect(p.offsetY).toBeCloseTo(8);
  });

  it("computeMinimapProjection 对非零原点包围盒按原点换算", () => {
    const p = computeMinimapProjection({ left: 100, top: 50, right: 300, bottom: 250 }, 160, 120, 8);
    // 世界 200×200 → scale = min(144/200, 104/200) = 0.52
    expect(p.scale).toBeCloseTo(0.52);
    // 世界点 (100,50) 应映射到小地图内容区左上角：(160-200*0.52)/2 = 28
    expect(100 * p.scale + p.offsetX).toBeCloseTo(28);
    expect(50 * p.scale + p.offsetY).toBeCloseTo(8);
  });

  it("computeMinimapProjection 退化包围盒（单点）不产生 Infinity", () => {
    const p = computeMinimapProjection({ left: 5, top: 5, right: 5, bottom: 5 }, 160, 120, 8);
    expect(Number.isFinite(p.scale)).toBe(true);
    expect(Number.isFinite(p.offsetX)).toBe(true);
    expect(Number.isFinite(p.offsetY)).toBe(true);
  });

  it("worldFromMinimapPoint 与投影互逆：小地图中心对应包围盒中心", () => {
    const bounds = computeWorldBounds([image, text, stroke]);
    expect(bounds).not.toBeNull();
    const projection = computeMinimapProjection(bounds!, 160, 120, 8);
    const centerX = (bounds!.left + bounds!.right) / 2;
    const centerY = (bounds!.top + bounds!.bottom) / 2;
    const miniCenter = {
      x: centerX * projection.scale + projection.offsetX,
      y: centerY * projection.scale + projection.offsetY,
    };
    const world = worldFromMinimapPoint(miniCenter, projection);
    expect(world.x).toBeCloseTo(centerX);
    expect(world.y).toBeCloseTo(centerY);
  });
});

describe("pinch gesture", () => {
  const viewport: CanvasViewport = { x: 40, y: 30, zoom: 1 };
  // 两指相距 100px，中点 (150, 130)（容器内坐标）
  const p1 = { x: 100, y: 130 };
  const p2 = { x: 200, y: 130 };

  it("beginPinch 记录起始距离与中点世界坐标", () => {
    const state = beginPinch(p1, p2, viewport);
    expect(state.startDist).toBeCloseTo(100);
    expect(state.startZoom).toBe(1);
    // 世界中点 = ((150-40)/1, (130-30)/1)
    expect(state.startMidWorld.x).toBeCloseTo(110);
    expect(state.startMidWorld.y).toBeCloseTo(100);
  });

  it("beginPinch 两指重合时按 1px 起始距离处理，不产生 Infinity", () => {
    const state = beginPinch({ x: 50, y: 60 }, { x: 50, y: 60 }, viewport);
    expect(state.startDist).toBe(1);
    expect(Number.isFinite(state.startMidWorld.x)).toBe(true);
  });

  it("距离加倍 → 缩放加倍，且中点世界坐标保持锚定", () => {
    const state = beginPinch(p1, p2, viewport);
    // 两指各向外移 50px：距离 200，中点不变
    const next = pinchToViewport(state, { x: 50, y: 130 }, { x: 250, y: 130 });
    expect(next.zoom).toBeCloseTo(2);
    // 中点 (150,130) 仍对应世界 (110,100)：x = 150 - 110*2 = -70
    expect(next.x).toBeCloseTo(-70);
    expect(next.y).toBeCloseTo(-70);
  });

  it("距离不变、中点移动 → 视图平移跟随（缩放不变）", () => {
    const state = beginPinch(p1, p2, viewport);
    const next = pinchToViewport(state, { x: 160, y: 190 }, { x: 260, y: 190 });
    expect(next.zoom).toBeCloseTo(1);
    // 新中点 (210,190) 仍对应世界 (110,100)：x = 210 - 110，y = 190 - 100
    expect(next.x).toBeCloseTo(100);
    expect(next.y).toBeCloseTo(90);
  });

  it("距离超过最大缩放时钳制，平移仍以中点锚定", () => {
    const state = beginPinch(p1, p2, viewport);
    // 距离拉到 2000px → 名义 zoom=20，钳制为 MAX_ZOOM=10
    const next = pinchToViewport(state, { x: -850, y: 130 }, { x: 1150, y: 130 });
    expect(next.zoom).toBe(MAX_ZOOM);
    expect(next.x).toBeCloseTo(150 - 110 * MAX_ZOOM);
    expect(next.y).toBeCloseTo(130 - 100 * MAX_ZOOM);
  });

  it("clampZoom 限制在 [MIN_ZOOM, MAX_ZOOM]", () => {
    expect(clampZoom(0.001)).toBe(MIN_ZOOM);
    expect(clampZoom(99)).toBe(MAX_ZOOM);
    expect(clampZoom(2)).toBe(2);
    // 边界值原样保留（1% / 1000% 均可达）
    expect(clampZoom(MIN_ZOOM)).toBe(MIN_ZOOM);
    expect(clampZoom(MAX_ZOOM)).toBe(MAX_ZOOM);
  });

  it("pinchToViewport 支持自定义缩放范围（如全屏查看器 10%~1000%）", () => {
    const state = beginPinch(p1, p2, viewport);
    // 名义 zoom = 1*2000/100 = 20 → 钳制到自定义上限 10
    const zoomedIn = pinchToViewport(
      state,
      { x: -850, y: 130 },
      { x: 1150, y: 130 },
      { minZoom: 0.1, maxZoom: 10 },
    );
    expect(zoomedIn.zoom).toBe(10);
    // 名义 zoom = 1*5/100 = 0.05 → 钳制到自定义下限 0.1
    const zoomedOut = pinchToViewport(
      state,
      { x: 147.5, y: 130 },
      { x: 152.5, y: 130 },
      { minZoom: 0.1, maxZoom: 10 },
    );
    expect(zoomedOut.zoom).toBe(0.1);
  });
});

describe("image resize & fullscreen fit", () => {
  it("resizeImageAroundCenter 以中心为锚点等比缩放", () => {
    const item: ImageItem = { ...image, x: 100, y: 200, width: 200, height: 100 };
    const bigger = resizeImageAroundCenter(item, 1.1);
    expect(bigger.width).toBeCloseTo(220);
    expect(bigger.height).toBeCloseTo(110);
    // 中心 (200, 250) 保持不动
    expect(bigger.x + bigger.width / 2).toBeCloseTo(200);
    expect(bigger.y + bigger.height / 2).toBeCloseTo(250);

    const smaller = resizeImageAroundCenter(item, 0.9);
    expect(smaller.width).toBeCloseTo(180);
    expect(smaller.height).toBeCloseTo(90);
    expect(smaller.x + smaller.width / 2).toBeCloseTo(200);
    expect(smaller.y + smaller.height / 2).toBeCloseTo(250);
  });

  it("resizeImageAroundCenter 最小尺寸钳制且保持宽高比", () => {
    const tiny: ImageItem = { ...image, x: 0, y: 0, width: 40, height: 20 };
    const shrunk = resizeImageAroundCenter(tiny, 0.1);
    // 名义 4×2 低于 MIN_IMAGE_SIZE → 宽钳制到 24，高按 2:1 比例为 12
    expect(shrunk.width).toBe(MIN_IMAGE_SIZE);
    expect(shrunk.height).toBeCloseTo(MIN_IMAGE_SIZE / 2);
    // 中心 (20, 10) 保持不动
    expect(shrunk.x + shrunk.width / 2).toBeCloseTo(20);
    expect(shrunk.y + shrunk.height / 2).toBeCloseTo(10);
  });

  it("fitImageToViewport 横图竖图都 contain 适应并留边", () => {
    // 横图 800×400 在 400×300 视口：受宽度约束 → 368×184（留 8% 边）
    const landscape = fitImageToViewport(800, 400, 400, 300);
    expect(landscape.width).toBeCloseTo(368);
    expect(landscape.height).toBeCloseTo(184);
    // 竖图 400×800 在 400×300 视口：受高度约束 → 138×276
    const portrait = fitImageToViewport(400, 800, 400, 300);
    expect(portrait.width).toBeCloseTo(138);
    expect(portrait.height).toBeCloseTo(276);
  });

  it("fitImageToViewport 比视口小的图片放大到适应（不缩小）", () => {
    const fit = fitImageToViewport(80, 60, 400, 300);
    expect(fit.width).toBeCloseTo(368);
    expect(fit.height).toBeCloseTo(276);
  });
});
