import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import {
  base64ToArrayBuffer,
  arrayBufferToBase64,
  encryptPassword,
  encryptPasswordWithPublicKey,
  importPublicKey,
  exportPublicKey,
  getPublicKey,
  clearPublicKeyCache,
} from "./index";

// Mock fetch globally
const mockFetch = vi.fn();
vi.stubGlobal("fetch", mockFetch);

describe("crypto utilities", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    clearPublicKeyCache();
  });

  afterEach(() => {
    clearPublicKeyCache();
  });

  describe("base64ToArrayBuffer / arrayBufferToBase64", () => {
    it("should convert base64 to ArrayBuffer and back", () => {
      const original = "Hello World!"; // btoa only supports ASCII
      const base64 = btoa(original);
      const buffer = base64ToArrayBuffer(base64);
      const result = arrayBufferToBase64(buffer);
      expect(result).toBe(base64);
    });

    it("should handle empty string", () => {
      const base64 = "";
      const buffer = base64ToArrayBuffer(base64);
      const result = arrayBufferToBase64(buffer);
      expect(result).toBe("");
    });

    it("should handle Uint8Array input", () => {
      const original = "Test";
      const base64 = btoa(original);
      const buffer = base64ToArrayBuffer(base64);
      const uint8 = new Uint8Array(buffer);
      const result = arrayBufferToBase64(uint8);
      expect(result).toBe(base64);
    });

    it("should handle special characters", () => {
      const original = "!@#$%^&*()_+-=[]{}|;':\",./<>?`~";
      const base64 = btoa(original);
      const buffer = base64ToArrayBuffer(base64);
      const result = arrayBufferToBase64(buffer);
      expect(result).toBe(base64);
    });
  });

  describe("encryptPassword", () => {
    it("should encrypt password and return payload", async () => {
      // Mock public key response
      const keyPair = await crypto.subtle.generateKey(
        { name: "RSA-OAEP", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
        true,
        ["wrapKey", "unwrapKey"],
      );
      const spki = await crypto.subtle.exportKey("spki", keyPair.publicKey);
      const publicKeyB64 = btoa(String.fromCharCode(...new Uint8Array(spki)));

      mockFetch.mockResolvedValueOnce({
        ok: true,
        json: async () => ({ publicKey: publicKeyB64 }),
      });

      const payload = await encryptPassword("TestPassword123!");

      expect(payload).toHaveProperty("encryptedKey");
      expect(payload).toHaveProperty("iv");
      expect(payload).toHaveProperty("ciphertext");
      expect(payload).toHaveProperty("tag");
      expect(typeof payload.encryptedKey).toBe("string");
      expect(typeof payload.iv).toBe("string");
      expect(typeof payload.ciphertext).toBe("string");
      expect(typeof payload.tag).toBe("string");
      expect(payload.encryptedKey.length).toBeGreaterThan(0);
      expect(payload.iv.length).toBeGreaterThan(0);
      expect(payload.ciphertext.length).toBeGreaterThan(0);
      expect(payload.tag.length).toBeGreaterThan(0);
    });

    it("should produce different payloads for same password", async () => {
      const keyPair = await crypto.subtle.generateKey(
        { name: "RSA-OAEP", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
        true,
        ["wrapKey", "unwrapKey"],
      );
      const spki = await crypto.subtle.exportKey("spki", keyPair.publicKey);
      const publicKeyB64 = btoa(String.fromCharCode(...new Uint8Array(spki)));

      mockFetch.mockResolvedValueOnce({
        ok: true,
        json: async () => ({ publicKey: publicKeyB64 }),
      });

      const payload1 = await encryptPassword("SamePassword");
      const payload2 = await encryptPassword("SamePassword");

      expect(payload1.encryptedKey).not.toBe(payload2.encryptedKey);
      expect(payload1.iv).not.toBe(payload2.iv);
      expect(payload1.ciphertext).not.toBe(payload2.ciphertext);
      expect(payload1.tag).not.toBe(payload2.tag);
    });

    it("should handle empty password", async () => {
      const keyPair = await crypto.subtle.generateKey(
        { name: "RSA-OAEP", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
        true,
        ["wrapKey", "unwrapKey"],
      );
      const spki = await crypto.subtle.exportKey("spki", keyPair.publicKey);
      const publicKeyB64 = btoa(String.fromCharCode(...new Uint8Array(spki)));

      mockFetch.mockResolvedValueOnce({
        ok: true,
        json: async () => ({ publicKey: publicKeyB64 }),
      });

      const payload = await encryptPassword("");
      expect(payload).toHaveProperty("encryptedKey");
      expect(payload).toHaveProperty("iv");
      expect(payload).toHaveProperty("ciphertext");
      expect(payload).toHaveProperty("tag");
    });

    it("should handle long password", async () => {
      const keyPair = await crypto.subtle.generateKey(
        { name: "RSA-OAEP", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
        true,
        ["wrapKey", "unwrapKey"],
      );
      const spki = await crypto.subtle.exportKey("spki", keyPair.publicKey);
      const publicKeyB64 = btoa(String.fromCharCode(...new Uint8Array(spki)));

      mockFetch.mockResolvedValueOnce({
        ok: true,
        json: async () => ({ publicKey: publicKeyB64 }),
      });

      const longPassword = "a".repeat(10000);
      const payload = await encryptPassword(longPassword);
      expect(payload).toHaveProperty("encryptedKey");
      expect(payload).toHaveProperty("iv");
      expect(payload).toHaveProperty("ciphertext");
      expect(payload).toHaveProperty("tag");
    });

    it("should handle special characters in password", async () => {
      const keyPair = await crypto.subtle.generateKey(
        { name: "RSA-OAEP", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
        true,
        ["wrapKey", "unwrapKey"],
      );
      const spki = await crypto.subtle.exportKey("spki", keyPair.publicKey);
      const publicKeyB64 = btoa(String.fromCharCode(...new Uint8Array(spki)));

      mockFetch.mockResolvedValueOnce({
        ok: true,
        json: async () => ({ publicKey: publicKeyB64 }),
      });

      const password = "!@#$%^&*()_+-=[]{}|;':\",./<>?`~ 中文测试 \n\t\r";
      const payload = await encryptPassword(password);
      expect(payload).toHaveProperty("encryptedKey");
      expect(payload).toHaveProperty("iv");
      expect(payload).toHaveProperty("ciphertext");
      expect(payload).toHaveProperty("tag");
    });

    it("should throw on fetch failure", async () => {
      mockFetch.mockResolvedValueOnce({
        ok: false,
        status: 500,
      });

      await expect(encryptPassword("test")).rejects.toThrow("获取公钥失败");
    });

    it("should cache public key", async () => {
      const keyPair = await crypto.subtle.generateKey(
        { name: "RSA-OAEP", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
        true,
        ["wrapKey", "unwrapKey"],
      );
      const spki = await crypto.subtle.exportKey("spki", keyPair.publicKey);
      const publicKeyB64 = btoa(String.fromCharCode(...new Uint8Array(spki)));

      mockFetch.mockResolvedValue({
        ok: true,
        json: async () => ({ publicKey: publicKeyB64 }),
      });

      await encryptPassword("test1");
      await encryptPassword("test2");

      // fetch should only be called once due to caching
      expect(mockFetch).toHaveBeenCalledTimes(1);
    });
  });

  describe("encryptPasswordWithPublicKey", () => {
    it("should encrypt with provided public key", async () => {
      const keyPair = await crypto.subtle.generateKey(
        { name: "RSA-OAEP", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
        true,
        ["encrypt", "wrapKey", "decrypt", "unwrapKey"],
      );

      const payload = await encryptPasswordWithPublicKey("TestPassword", keyPair.publicKey);

      expect(payload).toHaveProperty("encryptedKey");
      expect(payload).toHaveProperty("iv");
      expect(payload).toHaveProperty("ciphertext");
      expect(payload).toHaveProperty("tag");
    });

    it("should produce different payloads each call", async () => {
      const keyPair = await crypto.subtle.generateKey(
        { name: "RSA-OAEP", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
        true,
        ["encrypt", "wrapKey", "decrypt", "unwrapKey"],
      );

      const payload1 = await encryptPasswordWithPublicKey("Test", keyPair.publicKey);
      const payload2 = await encryptPasswordWithPublicKey("Test", keyPair.publicKey);

      expect(payload1.encryptedKey).not.toBe(payload2.encryptedKey);
      expect(payload1.iv).not.toBe(payload2.iv);
      expect(payload1.ciphertext).not.toBe(payload2.ciphertext);
      expect(payload1.tag).not.toBe(payload2.tag);
    });
  });

  describe("importPublicKey / exportPublicKey", () => {
    it("should import and export public key roundtrip", async () => {
      const keyPair = await crypto.subtle.generateKey(
        { name: "RSA-OAEP", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
        true,
        ["wrapKey", "unwrapKey"],
      );

      const exported = await exportPublicKey(keyPair.publicKey);
      const imported = await importPublicKey(exported);

      expect(imported).toBeDefined();
      expect(imported.type).toBe("public");
      expect(imported.algorithm.name).toBe("RSA-OAEP");
    });

    it("should export to valid base64", async () => {
      const keyPair = await crypto.subtle.generateKey(
        { name: "RSA-OAEP", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
        true,
        ["wrapKey", "unwrapKey"],
      );

      const exported = await exportPublicKey(keyPair.publicKey);
      // Should be valid base64
      expect(() => atob(exported)).not.toThrow();
    });
  });

  describe("getPublicKey / clearPublicKeyCache", () => {
    it("should clear cache", async () => {
      const keyPair = await crypto.subtle.generateKey(
        { name: "RSA-OAEP", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
        true,
        ["wrapKey", "unwrapKey"],
      );
      const spki = await crypto.subtle.exportKey("spki", keyPair.publicKey);
      const publicKeyB64 = btoa(String.fromCharCode(...new Uint8Array(spki)));

      mockFetch.mockResolvedValue({
        ok: true,
        json: async () => ({ publicKey: publicKeyB64 }),
      });

      // First call populates cache
      await getPublicKey();
      expect(mockFetch).toHaveBeenCalledTimes(1);

      // Clear cache
      clearPublicKeyCache();

      // Next call should fetch again
      await getPublicKey();
      expect(mockFetch).toHaveBeenCalledTimes(2);
    });
  });
});