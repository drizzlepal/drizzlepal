import fs from "node:fs";
import os from "node:os";
import path from "node:path";

export interface AgentConfig {
  apiKey: string;
  model: string;
  baseUrl: string;
  workspace: string;
}

export const DEFAULT_BASE_URL = "https://openrouter.ai/api/v1";
export const DEFAULT_MODEL = "openai/gpt-4o-mini";

function configDir(): string {
  return process.env.PI_AGENT_HOME
    ? path.resolve(process.env.PI_AGENT_HOME)
    : path.join(os.homedir(), ".pi-agent");
}

export function configFilePath(): string {
  return path.join(configDir(), "config.json");
}

function defaults(): AgentConfig {
  return {
    apiKey: "",
    model: DEFAULT_MODEL,
    baseUrl: DEFAULT_BASE_URL,
    workspace: process.cwd(),
  };
}

export function readConfig(): AgentConfig {
  const config = defaults();
  try {
    const parsed = JSON.parse(fs.readFileSync(configFilePath(), "utf-8")) as Partial<AgentConfig>;
    if (typeof parsed.apiKey === "string") config.apiKey = parsed.apiKey;
    if (typeof parsed.model === "string" && parsed.model.trim()) config.model = parsed.model.trim();
    if (typeof parsed.baseUrl === "string" && parsed.baseUrl.trim()) {
      config.baseUrl = parsed.baseUrl.trim();
    }
    if (typeof parsed.workspace === "string" && parsed.workspace.trim()) {
      config.workspace = path.resolve(parsed.workspace.trim());
    }
  } catch {
    // 配置不存在或损坏时退回默认值。
  }
  if (process.env.OPENROUTER_API_KEY) config.apiKey = process.env.OPENROUTER_API_KEY;
  return config;
}

export function writeConfig(patch: Partial<AgentConfig>): AgentConfig {
  const current = readConfig();
  const next: AgentConfig = {
    apiKey: patch.apiKey === undefined ? current.apiKey : patch.apiKey.trim(),
    model: patch.model === undefined ? current.model : patch.model.trim() || DEFAULT_MODEL,
    baseUrl: patch.baseUrl === undefined ? current.baseUrl : patch.baseUrl.trim() || DEFAULT_BASE_URL,
    workspace:
      patch.workspace === undefined
        ? current.workspace
        : path.resolve(patch.workspace.trim() || process.cwd()),
  };
  const dir = configDir();
  fs.mkdirSync(dir, { recursive: true, mode: 0o700 });
  fs.writeFileSync(configFilePath(), `${JSON.stringify(next, null, 2)}\n`, {
    mode: 0o600,
    encoding: "utf-8",
  });
  fs.chmodSync(configFilePath(), 0o600);
  return next;
}

function mask(value: string): string {
  if (!value) return "";
  if (value.length <= 8) return "*".repeat(value.length);
  return `${value.slice(0, 4)}${"*".repeat(Math.min(value.length - 8, 12))}${value.slice(-4)}`;
}

export function publicConfig(config: AgentConfig) {
  return {
    apiKeyMasked: mask(config.apiKey),
    apiKeyConfigured: Boolean(config.apiKey),
    apiKeyFromEnv: Boolean(process.env.OPENROUTER_API_KEY),
    model: config.model,
    baseUrl: config.baseUrl,
    workspace: config.workspace,
    configPath: configFilePath(),
  };
}

export function effectiveApiKey(config: AgentConfig): string | undefined {
  return process.env.OPENROUTER_API_KEY || config.apiKey || undefined;
}

export function serverPort(): number {
  const value = Number(process.env.PI_AGENT_PORT ?? 9300);
  return Number.isInteger(value) && value > 0 && value < 65536 ? value : 9300;
}

export function serverHost(): string {
  return process.env.PI_AGENT_HOST ?? "0.0.0.0";
}
