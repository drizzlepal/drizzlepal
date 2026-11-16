/**
 * 前端应用层加密工具：使用 Web Crypto API 实现 RSA-OAEP-SHA1 + AES-256-GCM 混合加密。
 * 与后端 HybridCryptoService 保持一致：CEK 用 RSA-OAEP 加密，载荷用 AES-GCM 加密。
 * 注意：Web Crypto API 的 RSA-OAEP 使用相同哈希算法用于 OAEP 和 MGF1。
 * 后端使用 JDK 默认 RSA/ECB/OAEPWithSHA-1AndMGF1Padding (SHA-1 for both OAEP hash and MGF1)。
 */

// 公钥缓存，避免重复获取
let cachedPublicKey: CryptoKey | null = null;
let publicKeyFetchPromise: Promise<CryptoKey> | null = null;

/**
 * 从后端获取 RSA 公钥 (SPKI Base64) 并导入为 CryptoKey
 */
async function fetchAndImportPublicKey(): Promise<CryptoKey> {
  const res = await fetch("/api/crypto/public-key");
  if (!res.ok) {
    throw new Error("获取公钥失败");
  }
  const data = await res.json();
  const publicKeyB64 = data.publicKey;
  const publicKeyDer = base64ToArrayBuffer(publicKeyB64);

  return crypto.subtle.importKey(
    "spki",
    publicKeyDer,
    { name: "RSA-OAEP", hash: "SHA-1" },
    false,
    ["wrapKey"],
  );
}

/**
 * 获取公钥 (带缓存)
 */
export async function getPublicKey(): Promise<CryptoKey> {
  if (cachedPublicKey) return cachedPublicKey;
  if (!publicKeyFetchPromise) {
    publicKeyFetchPromise = fetchAndImportPublicKey().then((key) => {
      cachedPublicKey = key;
      return key;
    });
  }
  return publicKeyFetchPromise;
}

/**
 * 清除公钥缓存 (用于密钥轮换场景)
 */
export function clearPublicKeyCache(): void {
  cachedPublicKey = null;
  publicKeyFetchPromise = null;
}

/**
 * Base64 字符串转 ArrayBuffer
 */
export function base64ToArrayBuffer(b64: string): ArrayBuffer {
  const binary = atob(b64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes.buffer;
}

/**
 * ArrayBuffer 转 Base64 字符串
 */
export function arrayBufferToBase64(buffer: ArrayBuffer | Uint8Array): string {
  const bytes = buffer instanceof Uint8Array ? buffer : new Uint8Array(buffer);
  let binary = "";
  for (let i = 0; i < bytes.length; i++) {
    const byte = bytes[i];
    if (byte !== undefined) {
      binary += String.fromCharCode(byte);
    }
  }
  return btoa(binary);
}

/**
 * 加密密码载荷
 * 返回格式: { encryptedKey, iv, ciphertext, tag } (均为 Base64)
 */
export async function encryptPassword(password: string): Promise<EncryptedPasswordPayload> {
  const publicKey = await getPublicKey();

  // 1. 生成 CEK (Content Encryption Key) - AES-256-GCM
  const cek = await crypto.subtle.generateKey(
    { name: "AES-GCM", length: 256 },
    true,
    ["encrypt", "wrapKey"],
  );

  // 2. RSA-OAEP-SHA256 加密 CEK
  const encryptedKeyBuffer = await crypto.subtle.wrapKey(
    "raw",
    cek,
    publicKey,
    { name: "RSA-OAEP" },
  );

  // 3. AES-GCM 加密密码
  const iv = crypto.getRandomValues(new Uint8Array(12)); // 96-bit IV
  const passwordBuffer = new TextEncoder().encode(password);
  const ciphertextWithTag = await crypto.subtle.encrypt(
    { name: "AES-GCM", iv },
    cek,
    passwordBuffer,
  );

  // AES-GCM 返回 ciphertext || tag (最后 16 字节为 tag)
  const ciphertextWithTagArray = new Uint8Array(ciphertextWithTag);
  const ciphertext = ciphertextWithTagArray.slice(0, -16);
  const tag = ciphertextWithTagArray.slice(-16);

  return {
    encryptedKey: arrayBufferToBase64(encryptedKeyBuffer),
    iv: arrayBufferToBase64(iv),
    ciphertext: arrayBufferToBase64(ciphertext),
    tag: arrayBufferToBase64(tag),
  };
}

/**
 * 类型定义：加密后的密码载荷
 */
export interface EncryptedPasswordPayload {
  encryptedKey: string;
  iv: string;
  ciphertext: string;
  tag: string;
}

/**
 * 使用指定公钥加密（用于测试）
 */
export async function encryptPasswordWithPublicKey(
  password: string,
  publicKey: CryptoKey,
): Promise<EncryptedPasswordPayload> {
  // 1. 生成 CEK (Content Encryption Key) - AES-256-GCM
  const cek = await crypto.subtle.generateKey(
    { name: "AES-GCM", length: 256 },
    true,
    ["encrypt", "wrapKey"],
  );

  // 2. RSA-OAEP-SHA256 加密 CEK
  const encryptedKeyBuffer = await crypto.subtle.wrapKey(
    "raw",
    cek,
    publicKey,
    { name: "RSA-OAEP" },
  );

  // 3. AES-GCM 加密密码
  const iv = crypto.getRandomValues(new Uint8Array(12)); // 96-bit IV
  const passwordBuffer = new TextEncoder().encode(password);
  const ciphertextWithTag = await crypto.subtle.encrypt(
    { name: "AES-GCM", iv },
    cek,
    passwordBuffer,
  );

  // AES-GCM 返回 ciphertext || tag (最后 16 字节为 tag)
  const ciphertextWithTagArray = new Uint8Array(ciphertextWithTag);
  const ciphertext = ciphertextWithTagArray.slice(0, -16);
  const tag = ciphertextWithTagArray.slice(-16);

  return {
    encryptedKey: arrayBufferToBase64(encryptedKeyBuffer),
    iv: arrayBufferToBase64(iv),
    ciphertext: arrayBufferToBase64(ciphertext),
    tag: arrayBufferToBase64(tag),
  };
}

/**
 * 导入公钥 (SPKI Base64)
 */
export async function importPublicKey(spkiBase64: string): Promise<CryptoKey> {
  const publicKeyDer = base64ToArrayBuffer(spkiBase64);
  return crypto.subtle.importKey(
    "spki",
    publicKeyDer,
    { name: "RSA-OAEP", hash: "SHA-1" },
    false,
    ["wrapKey"],
  );
}

/**
 * 导出公钥为 SPKI Base64
 */
export async function exportPublicKey(publicKey: CryptoKey): Promise<string> {
  const spki = await crypto.subtle.exportKey("spki", publicKey);
  return arrayBufferToBase64(spki);
}