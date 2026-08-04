import { axiosClient } from "./client";

export interface ModelConfig {
  provider: string;
  baseUrl?: string;
  model: string;
  temperature: number;
  maxHistory: number;
  apiKey?: string;
}

export interface MCPServer {
  id: string;
  name: string;
  command: string;
  args: string[];
  env: Record<string, string>;
  status: string;
}

export interface Skill {
  id: string;
  name: string;
  description: string;
  enabled: boolean;
}

export interface ChatMessage {
  id: string;
  role: "user" | "assistant";
  content: string;
  timestamp: number;
}

export async function getConfig(): Promise<ModelConfig> {
  const response = await axiosClient.get<ModelConfig>("/agent/config");
  return response.data;
}

export async function saveConfig(config: Partial<ModelConfig>): Promise<ModelConfig> {
  const response = await axiosClient.post<ModelConfig>("/agent/config", config);
  return response.data;
}

export async function sendMessage(
  message: string,
  onChunk: (content: string) => void
): Promise<void> {
  const response = await fetch("/api/agent/chat", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ message, stream: true }),
  });

  if (!response.ok) {
    throw new Error("Failed to send message");
  }

  const reader = response.body?.getReader();
  if (!reader) {
    throw new Error("No response body");
  }

  const decoder = new TextDecoder();
  while (true) {
    const { done, value } = await reader.read();
    if (done) break;

    const text = decoder.decode(value);
    const lines = text.split("\n");
    for (const line of lines) {
      if (line.startsWith("data: ")) {
        const data = line.slice(6);
        if (data === "[DONE]") {
          return;
        }
        if (data.startsWith("[ERROR]")) {
          throw new Error(data.slice(7));
        }
        if (data.startsWith("[TOOL]")) {
          continue;
        }
        onChunk(data);
      }
    }
  }
}

export async function listMCPServers(): Promise<MCPServer[]> {
  const response = await axiosClient.get<MCPServer[]>("/agent/mcp");
  return response.data;
}

export async function addMCPServer(
  server: Omit<MCPServer, "id" | "status">
): Promise<MCPServer> {
  const response = await axiosClient.post<MCPServer>("/agent/mcp", server);
  return response.data;
}

export async function deleteMCPServer(id: string): Promise<void> {
  await axiosClient.delete(`/agent/mcp/${id}`);
}

export async function listSkills(): Promise<Skill[]> {
  const response = await axiosClient.get<Skill[]>("/agent/skills");
  return response.data;
}

export async function addSkill(skill: Omit<Skill, "id" | "enabled">): Promise<Skill> {
  const response = await axiosClient.post<Skill>("/agent/skills", skill);
  return response.data;
}

export async function deleteSkill(id: string): Promise<void> {
  await axiosClient.delete(`/agent/skills/${id}`);
}
