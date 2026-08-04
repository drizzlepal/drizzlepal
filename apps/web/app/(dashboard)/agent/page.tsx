"use client";

import { useState, useEffect, useRef } from "react";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@workspace/ui/components/card";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@workspace/ui/components/dialog";
import { Badge } from "@workspace/ui/components/badge";
import { Bot, Settings, MessageSquare, Server, Wrench, Send, Trash2, Plus, Loader2 } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import {
  getConfig,
  saveConfig,
  sendMessage,
  listMCPServers,
  addMCPServer,
  deleteMCPServer,
  listSkills,
  addSkill,
  deleteSkill,
  type ModelConfig,
  type MCPServer,
  type Skill,
} from "@/lib/agent-api";

type TabValue = "config" | "chat" | "mcp" | "skills";

const providers = [
  { value: "openai", label: "OpenAI" },
  { value: "anthropic", label: "Anthropic" },
  { value: "ollama", label: "Ollama" },
  { value: "custom", label: "自定义" },
];

interface ChatMessage {
  id: string;
  role: "user" | "assistant";
  content: string;
}

export default function AgentPage() {
  const [activeTab, setActiveTab] = useState<TabValue>("config");

  return (
    <div className="container mx-auto">
      <div className="mb-6">
        <h1 className="text-2xl font-semibold flex items-center gap-2">
          <Bot className="size-6" />
          智能代理
        </h1>
        <p className="text-muted-foreground">配置模型并与 AI 代理对话</p>
      </div>

      <div className="space-y-4">
        <div className="flex gap-2 border-b pb-2">
          <button
            onClick={() => setActiveTab("config")}
            className={`flex items-center gap-2 px-4 py-2 rounded-md transition-colors ${activeTab === "config"
                ? "bg-primary text-primary-foreground"
                : "text-muted-foreground hover:bg-muted"
              }`}
          >
            <Settings className="size-4" />
            模型配置
          </button>
          <button
            onClick={() => setActiveTab("chat")}
            className={`flex items-center gap-2 px-4 py-2 rounded-md transition-colors ${activeTab === "chat"
                ? "bg-primary text-primary-foreground"
                : "text-muted-foreground hover:bg-muted"
              }`}
          >
            <MessageSquare className="size-4" />
            对话
          </button>
          <button
            onClick={() => setActiveTab("mcp")}
            className={`flex items-center gap-2 px-4 py-2 rounded-md transition-colors ${activeTab === "mcp"
                ? "bg-primary text-primary-foreground"
                : "text-muted-foreground hover:bg-muted"
              }`}
          >
            <Server className="size-4" />
            MCP 管理
          </button>
          <button
            onClick={() => setActiveTab("skills")}
            className={`flex items-center gap-2 px-4 py-2 rounded-md transition-colors ${activeTab === "skills"
                ? "bg-primary text-primary-foreground"
                : "text-muted-foreground hover:bg-muted"
              }`}
          >
            <Wrench className="size-4" />
            Skill 管理
          </button>
        </div>

        <div className="mt-4">
          {activeTab === "config" && <ModelConfigTab />}
          {activeTab === "chat" && <ChatTab />}
          {activeTab === "mcp" && <MCPTab />}
          {activeTab === "skills" && <SkillTab />}
        </div>
      </div>
    </div>
  );
}

function ModelConfigTab() {
  const [config, setConfig] = useState<ModelConfig>({
    provider: "openai",
    model: "gpt-4o",
    temperature: 0.7,
    maxHistory: 10,
  });
  const [apiKey, setApiKey] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    getConfig()
      .then((data) => {
        if (data) {
          setConfig({
            provider: data.provider || "openai",
            baseUrl: data.baseUrl,
            model: data.model || "gpt-4o",
            temperature: data.temperature || 0.7,
            maxHistory: data.maxHistory || 10,
          });
        }
      })
      .catch(console.error)
      .finally(() => setLoading(false));
  }, []);

  const handleSave = async () => {
    setSaving(true);
    try {
      await saveConfig({
        ...config,
        apiKey: apiKey || undefined,
      });
      toast.success("配置已保存");
    } catch (error) {
      console.error("Failed to save config:", error);
      toast.error("保存失败，请重试");
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="size-6 animate-spin text-muted-foreground" />
      </div>
    );
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>模型配置</CardTitle>
        <CardDescription>配置 AI 模型连接信息</CardDescription>
      </CardHeader>
      <CardContent className="space-y-6">
        <div className="grid gap-6 md:grid-cols-2">
          <div className="space-y-2">
            <label className="text-sm font-medium">模型提供商</label>
            <Select
              value={config.provider}
              onValueChange={(value) => setConfig((prev) => ({ ...prev, provider: value }))}
            >
              <SelectTrigger>
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {providers.map((p) => (
                  <SelectItem key={p.value} value={p.value}>
                    {p.label}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>

          <div className="space-y-2">
            <label className="text-sm font-medium">API Key</label>
            <Input
              type="password"
              value={apiKey}
              onChange={(e) => setApiKey(e.target.value)}
              placeholder="输入 API Key"
            />
          </div>

          {(config.provider === "custom" || config.provider === "ollama") && (
            <div className="space-y-2">
              <label className="text-sm font-medium">Base URL</label>
              <Input
                value={config.baseUrl || ""}
                onChange={(e) => setConfig((prev) => ({ ...prev, baseUrl: e.target.value }))}
                placeholder="http://127.0.0.1:11434"
              />
            </div>
          )}

          <div className="space-y-2">
            <label className="text-sm font-medium">模型名称</label>
            <Input
              value={config.model}
              onChange={(e) => setConfig((prev) => ({ ...prev, model: e.target.value }))}
              placeholder="gpt-4o"
            />
          </div>

          <div className="space-y-2">
            <label className="text-sm font-medium">Temperature: {config.temperature}</label>
            <Input
              type="range"
              min="0"
              max="2"
              step="0.1"
              value={config.temperature}
              onChange={(e) =>
                setConfig((prev) => ({ ...prev, temperature: parseFloat(e.target.value) }))
              }
            />
          </div>

          <div className="space-y-2">
            <label className="text-sm font-medium">最大历史消息数</label>
            <Input
              type="number"
              min="1"
              max="100"
              value={config.maxHistory}
              onChange={(e) =>
                setConfig((prev) => ({ ...prev, maxHistory: parseInt(e.target.value) || 10 }))
              }
            />
          </div>
        </div>

        <div className="flex justify-end">
          <Button onClick={handleSave} disabled={saving}>
            {saving ? "保存中..." : "保存配置"}
          </Button>
        </div>
      </CardContent>
    </Card>
  );
}

function ChatTab() {
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [input, setInput] = useState("");
  const [sending, setSending] = useState(false);
  const messagesEndRef = useRef<HTMLDivElement>(null);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  const handleSend = async () => {
    if (!input.trim() || sending) return;

    const userMessage: ChatMessage = {
      id: Date.now().toString(),
      role: "user",
      content: input.trim(),
    };

    setMessages((prev) => [...prev, userMessage]);
    setInput("");
    setSending(true);

    try {
      const assistantMessage: ChatMessage = {
        id: (Date.now() + 1).toString(),
        role: "assistant",
        content: "",
      };
      setMessages((prev) => [...prev, assistantMessage]);

      await sendMessage(userMessage.content, (chunk) => {
        setMessages((prev) =>
          prev.map((msg) =>
            msg.id === assistantMessage.id
              ? { ...msg, content: msg.content + chunk }
              : msg
          )
        );
      });
    } catch (error) {
      console.error("Failed to send message:", error);
      toast.error("发送失败，请重试");
    } finally {
      setSending(false);
    }
  };

  const handleClear = () => {
    setMessages([]);
  };

  return (
    <Card className="h-[600px] flex flex-col">
      <CardHeader>
        <div className="flex items-center justify-between">
          <div>
            <CardTitle>对话</CardTitle>
            <CardDescription>与 AI 代理进行对话</CardDescription>
          </div>
          <Button variant="outline" size="sm" onClick={handleClear}>
            清空对话
          </Button>
        </div>
      </CardHeader>
      <CardContent className="flex-1 flex flex-col overflow-hidden">
        <div className="flex-1 overflow-y-auto space-y-4 mb-4">
          {messages.length === 0 ? (
            <div className="text-center text-muted-foreground py-8">
              暂无消息，开始对话吧
            </div>
          ) : (
            messages.map((msg) => (
              <div
                key={msg.id}
                className={`flex ${msg.role === "user" ? "justify-end" : "justify-start"}`}
              >
                <div
                  className={`max-w-[80%] rounded-lg px-4 py-2 ${msg.role === "user"
                      ? "bg-primary text-primary-foreground"
                      : "bg-muted"
                    }`}
                >
                  {msg.content}
                </div>
              </div>
            ))
          )}
          {sending && (
            <div className="flex justify-start">
              <div className="bg-muted rounded-lg px-4 py-2 flex items-center gap-2">
                <Loader2 className="size-4 animate-spin" />
                <span className="text-muted-foreground">思考中...</span>
              </div>
            </div>
          )}
          <div ref={messagesEndRef} />
        </div>

        <div className="flex gap-2">
          <Input
            value={input}
            onChange={(e) => setInput(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && !e.shiftKey && handleSend()}
            placeholder="输入消息..."
            disabled={sending}
          />
          <Button onClick={handleSend} disabled={sending || !input.trim()}>
            <Send className="size-4" />
          </Button>
        </div>
      </CardContent>
    </Card>
  );
}

function MCPTab() {
  const [servers, setServers] = useState<MCPServer[]>([]);
  const [loading, setLoading] = useState(true);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [newServer, setNewServer] = useState({
    name: "",
    command: "",
    args: "",
    env: "",
  });

  const loadServers = () => {
    listMCPServers()
      .then(setServers)
      .catch(console.error)
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadServers();
  }, []);

  const handleAdd = async () => {
    try {
      await addMCPServer({
        name: newServer.name,
        command: newServer.command,
        args: newServer.args.split(" ").filter(Boolean),
        env: Object.fromEntries(
          newServer.env.split("\n").filter(Boolean).map((line) => {
            const parts = line.split("=");
            const key = parts[0] || "";
            const value = parts.slice(1).join("=");
            return [key.trim(), value.trim()];
          })
        ),
      });
      toast.success("MCP 服务器已添加");
      setDialogOpen(false);
      setNewServer({ name: "", command: "", args: "", env: "" });
      loadServers();
    } catch (error) {
      console.error("Failed to add MCP server:", error);
      toast.error("添加失败，请重试");
    }
  };

  const handleDelete = async (id: string) => {
    try {
      await deleteMCPServer(id);
      toast.success("MCP 服务器已删除");
      loadServers();
    } catch (error) {
      console.error("Failed to delete MCP server:", error);
      toast.error("删除失败，请重试");
    }
  };

  const getStatusBadge = (status: string) => {
    switch (status) {
      case "connected":
        return <Badge variant="default">已连接</Badge>;
      case "error":
        return <Badge variant="destructive">错误</Badge>;
      default:
        return <Badge variant="secondary">未连接</Badge>;
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="size-6 animate-spin text-muted-foreground" />
      </div>
    );
  }

  return (
    <Card>
      <CardHeader>
        <div className="flex items-center justify-between">
          <div>
            <CardTitle>MCP 管理</CardTitle>
            <CardDescription>管理 MCP 服务器配置</CardDescription>
          </div>
          <Dialog open={dialogOpen} onOpenChange={setDialogOpen}>
            <DialogTrigger asChild>
              <Button>
                <Plus className="size-4 mr-2" />
                添加服务器
              </Button>
            </DialogTrigger>
            <DialogContent>
              <DialogHeader>
                <DialogTitle>添加 MCP 服务器</DialogTitle>
                <DialogDescription>配置 MCP 服务器连接信息</DialogDescription>
              </DialogHeader>
              <div className="space-y-4">
                <div className="space-y-2">
                  <label className="text-sm font-medium">名称</label>
                  <Input
                    value={newServer.name}
                    onChange={(e) => setNewServer((prev) => ({ ...prev, name: e.target.value }))}
                    placeholder="My MCP Server"
                  />
                </div>
                <div className="space-y-2">
                  <label className="text-sm font-medium">命令</label>
                  <Input
                    value={newServer.command}
                    onChange={(e) =>
                      setNewServer((prev) => ({ ...prev, command: e.target.value }))
                    }
                    placeholder="python"
                  />
                </div>
                <div className="space-y-2">
                  <label className="text-sm font-medium">参数 (空格分隔)</label>
                  <Input
                    value={newServer.args}
                    onChange={(e) => setNewServer((prev) => ({ ...prev, args: e.target.value }))}
                    placeholder="-m my_mcp_server"
                  />
                </div>
                <div className="space-y-2">
                  <label className="text-sm font-medium">环境变量 (每行 KEY=VALUE)</label>
                  <Input
                    value={newServer.env}
                    onChange={(e) => setNewServer((prev) => ({ ...prev, env: e.target.value }))}
                    placeholder="KEY=value"
                  />
                </div>
              </div>
              <DialogFooter>
                <Button variant="outline" onClick={() => setDialogOpen(false)}>
                  取消
                </Button>
                <Button onClick={handleAdd}>添加</Button>
              </DialogFooter>
            </DialogContent>
          </Dialog>
        </div>
      </CardHeader>
      <CardContent>
        {servers.length === 0 ? (
          <div className="text-center text-muted-foreground py-8">暂无 MCP 服务器</div>
        ) : (
          <div className="space-y-2">
            {servers.map((server) => (
              <div
                key={server.id}
                className="flex items-center justify-between p-4 border rounded-lg"
              >
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="font-medium">{server.name}</span>
                    {getStatusBadge(server.status)}
                  </div>
                  <div className="text-sm text-muted-foreground">
                    {server.command} {server.args?.join(" ")}
                  </div>
                </div>
                <Button variant="ghost" size="icon" onClick={() => handleDelete(server.id)}>
                  <Trash2 className="size-4" />
                </Button>
              </div>
            ))}
          </div>
        )}
      </CardContent>
    </Card>
  );
}

function SkillTab() {
  const [skills, setSkills] = useState<Skill[]>([]);
  const [loading, setLoading] = useState(true);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [newSkill, setNewSkill] = useState({
    name: "",
    description: "",
  });

  const loadSkills = () => {
    listSkills()
      .then(setSkills)
      .catch(console.error)
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadSkills();
  }, []);

  const handleAdd = async () => {
    try {
      await addSkill({
        name: newSkill.name,
        description: newSkill.description,
      });
      toast.success("Skill 已添加");
      setDialogOpen(false);
      setNewSkill({ name: "", description: "" });
      loadSkills();
    } catch (error) {
      console.error("Failed to add skill:", error);
      toast.error("添加失败，请重试");
    }
  };

  const handleDelete = async (id: string) => {
    try {
      await deleteSkill(id);
      toast.success("Skill 已删除");
      loadSkills();
    } catch (error) {
      console.error("Failed to delete skill:", error);
      toast.error("删除失败，请重试");
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="size-6 animate-spin text-muted-foreground" />
      </div>
    );
  }

  return (
    <Card>
      <CardHeader>
        <div className="flex items-center justify-between">
          <div>
            <CardTitle>Skill 管理</CardTitle>
            <CardDescription>管理自定义技能</CardDescription>
          </div>
          <Dialog open={dialogOpen} onOpenChange={setDialogOpen}>
            <DialogTrigger asChild>
              <Button>
                <Plus className="size-4 mr-2" />
                添加 Skill
              </Button>
            </DialogTrigger>
            <DialogContent>
              <DialogHeader>
                <DialogTitle>添加 Skill</DialogTitle>
                <DialogDescription>配置自定义技能信息</DialogDescription>
              </DialogHeader>
              <div className="space-y-4">
                <div className="space-y-2">
                  <label className="text-sm font-medium">名称</label>
                  <Input
                    value={newSkill.name}
                    onChange={(e) => setNewSkill((prev) => ({ ...prev, name: e.target.value }))}
                    placeholder="my_skill"
                  />
                </div>
                <div className="space-y-2">
                  <label className="text-sm font-medium">描述</label>
                  <Input
                    value={newSkill.description}
                    onChange={(e) =>
                      setNewSkill((prev) => ({ ...prev, description: e.target.value }))
                    }
                    placeholder="技能描述"
                  />
                </div>
              </div>
              <DialogFooter>
                <Button variant="outline" onClick={() => setDialogOpen(false)}>
                  取消
                </Button>
                <Button onClick={handleAdd}>添加</Button>
              </DialogFooter>
            </DialogContent>
          </Dialog>
        </div>
      </CardHeader>
      <CardContent>
        {skills.length === 0 ? (
          <div className="text-center text-muted-foreground py-8">暂无 Skills</div>
        ) : (
          <div className="space-y-2">
            {skills.map((skill) => (
              <div
                key={skill.id}
                className="flex items-center justify-between p-4 border rounded-lg"
              >
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="font-medium">{skill.name}</span>
                    <Badge variant={skill.enabled ? "default" : "secondary"}>
                      {skill.enabled ? "启用" : "禁用"}
                    </Badge>
                  </div>
                  <div className="text-sm text-muted-foreground">{skill.description}</div>
                </div>
                <Button variant="ghost" size="icon" onClick={() => handleDelete(skill.id)}>
                  <Trash2 className="size-4" />
                </Button>
              </div>
            ))}
          </div>
        )}
      </CardContent>
    </Card>
  );
}
