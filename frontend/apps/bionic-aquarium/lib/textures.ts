import * as THREE from "three";

/** 贴图加载选项。 */
export interface TextureOptions {
  /** 是否按 sRGB 解码（albedo 贴图需要）。 */
  srgb?: boolean;
  /** 平铺次数。 */
  repeat?: [number, number];
}

const loader = new THREE.TextureLoader();
const cache = new Map<string, THREE.Texture>();

/**
 * 加载并缓存一张贴图。返回的 Texture 会立即给出，图像异步加载完成后
 * 自动触发 three 的 needsUpdate，无需 Suspense。
 */
export function loadTexture(url: string, opts: TextureOptions = {}): THREE.Texture {
  const key = `${url}|${opts.srgb ? 1 : 0}|${opts.repeat?.join(",") ?? ""}`;
  const cached = cache.get(key);
  if (cached) return cached;

  const texture = loader.load(url);
  if (opts.srgb) texture.colorSpace = THREE.SRGBColorSpace;
  if (opts.repeat) {
    texture.wrapS = THREE.RepeatWrapping;
    texture.wrapT = THREE.RepeatWrapping;
    texture.repeat.set(opts.repeat[0], opts.repeat[1]);
  }
  texture.anisotropy = 8;
  cache.set(key, texture);
  return texture;
}