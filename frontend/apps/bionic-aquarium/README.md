# 仿生生态浴缸 · Bionic 3D Aquarium

一个基于 Next.js 16 + React Three Fiber 的仿生 3D 生态浴缸。整缸生态由 GPU 实时演算：

- **多鱼种混养**：7 个鱼种各有独立建模与习性——
  - 霓虹灯鱼 / 斑马鱼：小型、强群游、快速、偏好中上层；
  - 孔雀鱼：松散群游、大扇尾、色彩斑点；
  - 神仙鱼：高瘦体型、长背/臀鳍、独居慢游；
  - 金鱼：圆胖体型、双叶飘尾、中下层慢游；
  - 咖啡鼠鱼：底栖、长须、贴底觅食；
  - 小丑鱼：橙白条纹、悬停/群游。
  - **所有鱼种均使用同一具 51.7 万面真实高模 GLB 鱼体**，通过非等比缩放（高瘦/圆胖/纤细/扁底）改变体型轮廓，并以各自体色 + 鱼鳞/法线贴图区分。
- **真实高模鱼体**：所有鱼种共用 CC0 高模 GLB（Grab3D Clownfish，**约 51.7 万三角面 / 27.7 万顶点**，自带 PBR 法线贴图），按鱼种**非等比缩放塑形**（高瘦/圆胖/纤细/扁底）+ 各自体色着色（沿用模型自带 baseColor / normal / metallicRoughness 贴图，UV 完全匹配），顶点着色器做逐帧波动游动；几何在实例间共享。
- **真实 PBR 贴图**：全部使用联网获取的 CC0 素材替换程序化纹理——
  - 鱼体：真实鱼鳞 albedo + 法线贴图，按鱼种基色着色；
  - 造景：底砂、岩石、沉木的漫反射 + 法线贴图；
  - 水草：真实草叶漫反射 + 法线贴图。
- **鱼群（Boids）**：分离 / 对齐 / 聚合三则 + **平滑随机游走**（定时随机换向 + 高频抖动）+ 个体速度偏好 + 偏好水层 + 水流漂移，摆尾频率随鱼种不同。
- **水体边界**：近边界**软排斥**（越靠越强的回推）+ 越界**硬钳制并反弹速度**，确保鱼始终留在水体内部。
- **投喂**：饲料颗粒从水面下沉，鱼群会主动追逐最近的饲料。
- **水草**：锥形叶片随水流强度摆动。
- **气泡**：InstancedMesh 从缸底升起并轻微摆动。
- **光束**：叠加混合的开口圆锥模拟水面射下的丁达尔光束。
- **时段**：白昼 / 黄昏 / 夜晚三套调色板，联动背景、雾、光照与水体色。
- **音效**：Web Audio 程序化合成的**海底水下环境音**（低频轰鸣 + 低通闷响水声 + 缓慢起伏 + 随机气泡声），面板可开关；受自动播放策略限制，首次点击/按键后启动。
- **交互**：拖拽旋转视角、滚轮缩放；控制面板可**收起/展开**，支持**全屏**与 **Esc 退出全屏**；可调鱼群数量、水流、时段、生态元素、投喂与暂停。

## 开发

```bash
pnpm --filter bionic-aquarium dev      # http://localhost:10004
pnpm --filter bionic-aquarium build
pnpm --filter bionic-aquarium typecheck
pnpm --filter bionic-aquarium lint
```

## 结构

```
app/                      Next.js App Router 入口
components/
  aquarium-app.tsx        顶层客户端组件（状态 + 动态加载 Canvas）
  control-panel.tsx       玻璃拟态控制面板
  aquarium/
    aquarium-canvas.tsx   <Canvas> 与灯光、OrbitControls
    tank.tsx              玻璃缸体 + 水体 + 动态水面
    substrate.tsx         底砂 / 岩石 / 沉木
    fish-school.tsx       多鱼种 Boids 鱼群 + 饲料
    fish-model.tsx        按鱼种参数化建模（体/鳍/尾/须/眼）
    plants.tsx            水草
    bubbles.tsx           气泡
    light-rays.tsx        光束
lib/
  types.ts                类型
  constants.ts            鱼缸尺寸、游动边界、时段调色板
  fish-species.ts         鱼种目录（建模 + 习性 + 基色）
  textures.ts             贴图加载与缓存
  random.ts               确定性随机
public/textures/          CC0 贴图（鱼鳞 / 底砂 / 岩石 / 沉木 / 水草）
```

## 贴图版权（均为 CC0，可商用、无需署名）

| 用途 | 来源 |
|---|---|
| 鱼体（高模 GLB） | [Grab3D · Clownfish (CC0)](https://grab3d.com/models/animals/clownfish) |
| 鱼鳞 | [sharetextures · Fish Scale 1](https://sharetextures.com/textures/animals/fish_scale_1) |
| 底砂 | [Poly Haven · Gravelly Sand](https://polyhaven.com/a/gravelly_sand) |
| 沉木 | [Poly Haven · Bark Brown 02](https://polyhaven.com/a/bark_brown_02) |
| 岩石 | [ambientCG · Rock036](https://ambientcg.com/view?id=Rock036) |
| 水草 | [ambientCG · Grass006](https://ambientcg.com/view?id=Grass006) |