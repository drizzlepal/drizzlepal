"use client";

import { useState } from "react";
import {
  Lock,
  Key,
  Hash,
  QrCode,
  Binary,
  Link2,
  Code,
  FileJson,
  Regex,
  Globe,
  ArrowLeft,
} from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Base64Tool, UrlTool, HtmlTool, JsonTool, RegexTool, HttpStatusTool, AesTool, RsaTool, HashTool, QrCodeTool, UuidTool } from "@/components/tools";

type ToolCategory = {
  name: string;
  tools: Tool[];
};

type Tool = {
  id: string;
  name: string;
  description: string;
  icon: React.ElementType;
};

const toolCategories: ToolCategory[] = [
  {
    name: "编码转换",
    tools: [
      { id: "base64", name: "Base64", description: "Base64 编码/解码", icon: Binary },
      { id: "url", name: "URL编码", description: "URL 编码/解码", icon: Link2 },
      { id: "html", name: "HTML转义", description: "HTML 实体编码/解码", icon: Code },
    ],
  },
  {
    name: "加密解密",
    tools: [
      { id: "aes", name: "AES", description: "AES 加密/解密", icon: Lock },
      { id: "rsa", name: "RSA密钥", description: "RSA 密钥对生成", icon: Key },
    ],
  },
  {
    name: "哈希计算",
    tools: [
      { id: "hash", name: "哈希计算", description: "MD5/SHA-256 哈希计算", icon: Hash },
    ],
  },
  {
    name: "生成工具",
    tools: [
      { id: "uuid", name: "UUID", description: "UUID 生成", icon: Key },
      { id: "qrcode", name: "二维码", description: "二维码生成", icon: QrCode },
    ],
  },
  {
    name: "格式化",
    tools: [
      { id: "json", name: "JSON格式化", description: "JSON 格式化/压缩", icon: FileJson },
    ],
  },
  {
    name: "测试工具",
    tools: [
      { id: "regex", name: "正则测试", description: "正则表达式测试", icon: Regex },
      { id: "httpstatus", name: "HTTP状态码", description: "HTTP 状态码查询", icon: Globe },
    ],
  },
];

function ToolPanel({ toolId }: { toolId: string }) {
  switch (toolId) {
    case "base64": return <Base64Tool />;
    case "url": return <UrlTool />;
    case "html": return <HtmlTool />;
    case "aes": return <AesTool />;
    case "rsa": return <RsaTool />;
    case "hash": return <HashTool />;
    case "uuid": return <UuidTool />;
    case "qrcode": return <QrCodeTool />;
    case "json": return <JsonTool />;
    case "regex": return <RegexTool />;
    case "httpstatus": return <HttpStatusTool />;
    default: return null;
  }
}

export default function ToolboxPage() {
  const [selectedTool, setSelectedTool] = useState<string | null>(null);

  const currentTool = selectedTool ? toolCategories.flatMap(c => c.tools).find(t => t.id === selectedTool) : null;

  return (
    <div className="p-6">
      <h1 className="text-2xl font-bold mb-6">开发者工具箱</h1>
      
      {selectedTool ? (
        <div className="space-y-4">
          <Button variant="outline" onClick={() => setSelectedTool(null)}>
            <ArrowLeft className="w-4 h-4 mr-2" />
            返回工具列表
          </Button>
          <ToolPanel toolId={selectedTool} />
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {toolCategories.map((category) => (
            <div key={category.name} className="border rounded-lg p-4">
              <h2 className="font-semibold text-lg mb-3">{category.name}</h2>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                {category.tools.map((tool) => (
                  <button
                    key={tool.id}
                    onClick={() => setSelectedTool(tool.id)}
                    className="flex items-start gap-3 p-3 rounded-lg border transition-colors text-left hover:bg-accent"
                  >
                    <tool.icon className="w-5 h-5 mt-0.5 shrink-0" />
                    <div>
                      <div className="font-medium text-sm">{tool.name}</div>
                      <div className="text-xs text-muted-foreground">{tool.description}</div>
                    </div>
                  </button>
                ))}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
