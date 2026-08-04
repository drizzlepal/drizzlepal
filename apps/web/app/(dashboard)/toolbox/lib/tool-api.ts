const API_BASE = "/tool";

export interface AesEncryptRequest {
  plaintext: string;
  key: string;
}

export interface AesEncryptResponse {
  ciphertext: string;
  iv: string;
}

export interface AesDecryptRequest {
  ciphertext: string;
  key: string;
  iv: string;
}

export interface AesDecryptResponse {
  plaintext: string;
}

export interface RsaKeyPairResponse {
  publicKey: string;
  privateKey: string;
}

export interface HashResponse {
  hash: string;
}

export interface QrCodeResponse {
  imageBase64: string;
}

export interface UuidResponse {
  uuid: string;
}

export async function encryptAes(data: AesEncryptRequest): Promise<AesEncryptResponse> {
  const response = await fetch(`${API_BASE}/aes/encrypt`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!response.ok) throw new Error("Encryption failed");
  const json = await response.json();
  return { ciphertext: json.data.ciphertext, iv: json.data.iv };
}

export async function decryptAes(data: AesDecryptRequest): Promise<AesDecryptResponse> {
  const response = await fetch(`${API_BASE}/aes/decrypt`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!response.ok) throw new Error("Decryption failed");
  const json = await response.json();
  return { plaintext: json.data.plaintext };
}

export async function generateRsaKey(keySize: number = 2048): Promise<RsaKeyPairResponse> {
  const response = await fetch(`${API_BASE}/rsa/generate-key?keySize=${keySize}`, {
    method: "POST",
  });
  if (!response.ok) throw new Error("Key generation failed");
  const json = await response.json();
  return { publicKey: json.data.publicKey, privateKey: json.data.privateKey };
}

export async function computeMd5(plaintext: string): Promise<HashResponse> {
  const response = await fetch(`${API_BASE}/hash/md5`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ plaintext }),
  });
  if (!response.ok) throw new Error("Hash computation failed");
  const json = await response.json();
  return { hash: json.data.hash };
}

export async function computeSha256(plaintext: string): Promise<HashResponse> {
  const response = await fetch(`${API_BASE}/hash/sha256`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ plaintext }),
  });
  if (!response.ok) throw new Error("Hash computation failed");
  const json = await response.json();
  return { hash: json.data.hash };
}

export async function generateQrCode(content: string, width: number = 200, height: number = 200): Promise<QrCodeResponse> {
  const response = await fetch(`${API_BASE}/qr/generate`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ content, width, height }),
  });
  if (!response.ok) throw new Error("QR code generation failed");
  const json = await response.json();
  return { imageBase64: json.data.imageBase64 };
}

export async function generateUuid(): Promise<UuidResponse> {
  const response = await fetch(`${API_BASE}/uuid/generate`);
  if (!response.ok) throw new Error("UUID generation failed");
  const json = await response.json();
  return { uuid: json.data.uuid };
}

export {
  base64Encode,
  base64Decode,
  urlEncode,
  urlDecode,
  htmlEscape,
  htmlUnescape,
  formatJson,
  minifyJson,
  HTTP_STATUS_CODES,
} from "@workspace/ui/lib/string-utils";
