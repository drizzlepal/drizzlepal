"use client";

// 工具实际计算交互面板：按稳定编码路由到具体 UI。所有计算走后端
// `/api/tools/execute`（服务端 action），前端只做输入采集与结果展示。

import * as React from "react";

import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Label } from "@workspace/ui/components/label";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import { Textarea } from "@workspace/ui/components/textarea";
import { toast } from "@workspace/ui/lib/sonner";

import { executeTool } from "@/lib/tool-api";

type ExecuteState = {
  loading: boolean;
  result: Record<string, unknown> | null;
  error: string | null;
};

function useToolExecute() {
  const [state, setState] = React.useState<ExecuteState>({
    loading: false,
    result: null,
    error: null,
  });

  const run = React.useCallback(async (code: string, params: Record<string, unknown>) => {
    setState((s) => ({ ...s, loading: true, error: null }));
    try {
      const res = await executeTool(code, params);
      setState({ loading: false, result: res.result, error: null });
      return res.result;
    } catch (err) {
      const message = err instanceof Error ? err.message : "执行失败";
      setState({ loading: false, result: null, error: message });
      toast.error(message);
      return null;
    }
  }, []);

  return { ...state, run };
}

function resultText(result: Record<string, unknown> | null, key = "result"): string {
  if (!result) return "";
  const value = result[key];
  if (value == null) return "";
  return typeof value === "string" ? value : JSON.stringify(value, null, 2);
}

// ============ 编码/解码（base64/url/hex/html-entity/unicode-escape） ============

export function EncodingToolUI({ code }: { code: string }) {
  const [action, setAction] = React.useState("encode");
  const [input, setInput] = React.useState("");
  const { loading, result, error, run } = useToolExecute();
  const output = result ? resultText(result) : "";

  return (
    <div className="space-y-4">
      <div className="flex items-center gap-2">
        <Label className="w-16">动作</Label>
        <Select value={action} onValueChange={setAction}>
          <SelectTrigger className="w-40">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="encode">{code === "unicode-escape" ? "转义" : "编码"}</SelectItem>
            <SelectItem value="decode">{code === "unicode-escape" ? "还原" : "解码"}</SelectItem>
          </SelectContent>
        </Select>
        <Button onClick={() => run(code, { action, text: input })} disabled={loading || !input.trim()}>
          {loading ? "计算中…" : "执行"}
        </Button>
      </div>
      <div className="grid gap-3 md:grid-cols-2">
        <div className="space-y-1">
          <Label>输入</Label>
          <Textarea value={input} onChange={(e) => setInput(e.target.value)} rows={8} placeholder="输入待处理文本" />
        </div>
        <div className="space-y-1">
          <Label>输出</Label>
          <Textarea value={output} readOnly rows={8} placeholder="结果" />
        </div>
      </div>
      {error ? <p className="text-destructive text-sm">{error}</p> : null}
    </div>
  );
}

// ============ 摘要哈希（hash） ============

export function HashToolUI({ code }: { code: string }) {
  const [algorithm, setAlgorithm] = React.useState("SHA-256");
  const [input, setInput] = React.useState("");
  const { loading, result, error, run } = useToolExecute();
  const output = result ? resultText(result) : "";

  return (
    <div className="space-y-4">
      <div className="flex items-center gap-2">
        <Label className="w-16">算法</Label>
        <Select value={algorithm} onValueChange={setAlgorithm}>
          <SelectTrigger className="w-40">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {["MD5", "SHA-1", "SHA-256", "SHA-512"].map((a) => (
              <SelectItem key={a} value={a}>
                {a}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Button onClick={() => run(code, { text: input, algorithm })} disabled={loading || !input.trim()}>
          {loading ? "计算中…" : "执行"}
        </Button>
      </div>
      <div className="grid gap-3 md:grid-cols-2">
        <div className="space-y-1">
          <Label>输入</Label>
          <Textarea value={input} onChange={(e) => setInput(e.target.value)} rows={6} placeholder="输入待摘要文本" />
        </div>
        <div className="space-y-1">
          <Label>摘要（Hex）</Label>
          <Textarea value={output} readOnly rows={6} placeholder="结果" />
        </div>
      </div>
      {error ? <p className="text-destructive text-sm">{error}</p> : null}
    </div>
  );
}

// ============ HMAC ============

export function HmacToolUI({ code }: { code: string }) {
  const [algorithm, setAlgorithm] = React.useState("HmacSHA256");
  const [secret, setSecret] = React.useState("");
  const [input, setInput] = React.useState("");
  const { loading, result, error, run } = useToolExecute();
  const output = result ? resultText(result) : "";

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2">
        <Label className="w-16">算法</Label>
        <Select value={algorithm} onValueChange={setAlgorithm}>
          <SelectTrigger className="w-44">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {["HmacMD5", "HmacSHA1", "HmacSHA256", "HmacSHA512"].map((a) => (
              <SelectItem key={a} value={a}>
                {a}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Label className="w-12">密钥</Label>
        <Input value={secret} onChange={(e) => setSecret(e.target.value)} className="w-56" placeholder="密钥" />
        <Button
          onClick={() => run(code, { text: input, key: secret, algorithm })}
          disabled={loading || !input.trim() || !secret.trim()}
        >
          {loading ? "计算中…" : "执行"}
        </Button>
      </div>
      <div className="grid gap-3 md:grid-cols-2">
        <div className="space-y-1">
          <Label>输入</Label>
          <Textarea value={input} onChange={(e) => setInput(e.target.value)} rows={6} placeholder="输入待签名文本" />
        </div>
        <div className="space-y-1">
          <Label>HMAC（Hex）</Label>
          <Textarea value={output} readOnly rows={6} placeholder="结果" />
        </div>
      </div>
      {error ? <p className="text-destructive text-sm">{error}</p> : null}
    </div>
  );
}

// ============ 对称加解密（aes/des） ============

function randomBase62(length: number) {
  const alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
  const bytes = crypto.getRandomValues(new Uint8Array(length));
  return Array.from(bytes, (b) => alphabet[b % alphabet.length]).join("");
}

function randomHex(byteLength: number) {
  const bytes = crypto.getRandomValues(new Uint8Array(byteLength));
  return Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
}

export function SymmetricCryptoToolUI({ code }: { code: string }) {
  const isAes = code === "aes";
  const [action, setAction] = React.useState("encrypt");
  const [mode, setMode] = React.useState("CBC");
  const [padding, setPadding] = React.useState("PKCS5Padding");
  const [secret, setSecret] = React.useState("");
  const [iv, setIv] = React.useState("");
  const [input, setInput] = React.useState("");
  const { loading, result, error, run } = useToolExecute();
  const output = result ? resultText(result) : "";

  const modes = isAes ? ["CBC", "GCM", "ECB"] : ["CBC", "ECB"];
  const needsIv = mode !== "ECB";
  const fixedNoPadding = mode === "GCM";
  // IV 字节长度：AES-CBC 16 / AES-GCM 12 / DES-CBC 8
  const ivHexLength = isAes ? (mode === "GCM" ? 24 : 32) : 16;
  const keyLength = isAes ? 16 : 8;
  const resultIv = typeof result?.iv === "string" ? (result.iv as string) : "";

  const onRun = () =>
    run(code, {
      action,
      text: input,
      key: secret,
      mode,
      padding: fixedNoPadding ? "NoPadding" : padding,
      ...(needsIv && iv.trim() ? { iv: iv.trim() } : {}),
    });

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2">
        <Label className="w-16">动作</Label>
        <Select value={action} onValueChange={setAction}>
          <SelectTrigger className="w-28">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="encrypt">加密</SelectItem>
            <SelectItem value="decrypt">解密</SelectItem>
          </SelectContent>
        </Select>
        <Label className="w-12">模式</Label>
        <Select
          value={mode}
          onValueChange={(next) => {
            setMode(next);
            setIv("");
          }}
        >
          <SelectTrigger className="w-32">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {modes.map((m) => (
              <SelectItem key={m} value={m}>
                {m}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Label className="w-12">填充</Label>
        {fixedNoPadding ? (
          <span className="text-muted-foreground text-dp-sm">NoPadding（GCM 固定）</span>
        ) : (
          <Select value={padding} onValueChange={setPadding}>
            <SelectTrigger className="w-44">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="PKCS5Padding">PKCS5Padding</SelectItem>
              <SelectItem value="NoPadding">NoPadding</SelectItem>
            </SelectContent>
          </Select>
        )}
      </div>
      <div className="flex flex-wrap items-center gap-2">
        <Label className="w-16">密钥</Label>
        <Input value={secret} onChange={(e) => setSecret(e.target.value)} className="w-56" placeholder="密钥" />
        <Button variant="outline" onClick={() => setSecret(randomBase62(keyLength))}>
          生成 {keyLength} 字节
        </Button>
        {needsIv ? (
          <>
            <Label className="w-8">IV</Label>
            <Input
              value={iv}
              onChange={(e) => setIv(e.target.value)}
              className="w-72"
              placeholder={`${ivHexLength} 位 Hex，留空则随机生成`}
            />
            <Button variant="outline" onClick={() => setIv(randomHex(ivHexLength / 2))}>
              生成 IV
            </Button>
          </>
        ) : null}
        <Button onClick={onRun} disabled={loading || !input.trim() || !secret.trim()}>
          {loading ? "计算中…" : "执行"}
        </Button>
      </div>
      <div className="grid gap-3 md:grid-cols-2">
        <div className="space-y-1">
          <Label>{action === "encrypt" ? "明文" : "密文（Base64）"}</Label>
          <Textarea
            value={input}
            onChange={(e) => setInput(e.target.value)}
            rows={8}
            placeholder={action === "encrypt" ? "输入明文" : "输入 Base64 密文"}
          />
        </div>
        <div className="space-y-1">
          <Label>
            {action === "encrypt" ? "密文（Base64）" : "明文"}
            {resultIv && action === "encrypt" ? `（本次 IV：${resultIv}）` : ""}
          </Label>
          <Textarea value={output} readOnly rows={8} placeholder="结果" />
        </div>
      </div>
      {error ? <p className="text-destructive text-sm">{error}</p> : null}
    </div>
  );
}

// ============ RSA ============

export function RsaToolUI({ code }: { code: string }) {
  const [action, setAction] = React.useState("keygen");
  const [keySize, setKeySize] = React.useState("2048");
  const [padding, setPadding] = React.useState("PKCS1");
  const [publicKey, setPublicKey] = React.useState("");
  const [privateKey, setPrivateKey] = React.useState("");
  const [input, setInput] = React.useState("");
  const { loading, result, error, run } = useToolExecute();
  const output = result ? resultText(result) : "";

  const generatedPub = (result?.publicKey as string) ?? "";
  const generatedPriv = (result?.privateKey as string) ?? "";

  const onRun = () => {
    if (action === "keygen") {
      run(code, { action: "keygen", keySize: Number(keySize) });
      return;
    }
    run(code, {
      action,
      text: input,
      padding,
      ...(action === "encrypt" ? { publicKey: publicKey || generatedPub } : { privateKey: privateKey || generatedPriv }),
    });
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2">
        <Label className="w-16">动作</Label>
        <Select value={action} onValueChange={setAction}>
          <SelectTrigger className="w-36">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="keygen">生成密钥对</SelectItem>
            <SelectItem value="encrypt">加密</SelectItem>
            <SelectItem value="decrypt">解密</SelectItem>
          </SelectContent>
        </Select>
        {action === "keygen" ? (
          <>
            <Label className="w-16">密钥长度</Label>
            <Select value={keySize} onValueChange={setKeySize}>
              <SelectTrigger className="w-32">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {["1024", "2048", "3072", "4096"].map((s) => (
                  <SelectItem key={s} value={s}>
                    {s}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </>
        ) : null}
        {action !== "keygen" ? (
          <>
            <Label className="w-12">填充</Label>
            <Select value={padding} onValueChange={setPadding}>
              <SelectTrigger className="w-36">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="PKCS1">PKCS1</SelectItem>
                <SelectItem value="OAEP">OAEP</SelectItem>
              </SelectContent>
            </Select>
          </>
        ) : null}
        <Button onClick={onRun} disabled={loading || (action !== "keygen" && !input.trim())}>
          {loading ? "计算中…" : "执行"}
        </Button>
      </div>
      {action === "keygen" ? (
        <div className="grid gap-3 md:grid-cols-2">
          <div className="space-y-1">
            <Label>公钥（Base64）</Label>
            <Textarea value={generatedPub} readOnly rows={6} placeholder="点击执行生成" />
          </div>
          <div className="space-y-1">
            <Label>私钥（Base64）</Label>
            <Textarea value={generatedPriv} readOnly rows={6} placeholder="点击执行生成" />
          </div>
        </div>
      ) : (
        <>
          <div className="grid gap-3 md:grid-cols-2">
            <div className="space-y-1">
              <Label>{action === "encrypt" ? "公钥（Base64）" : "私钥（Base64）"}</Label>
              <Textarea
                value={action === "encrypt" ? publicKey : privateKey}
                onChange={(e) => (action === "encrypt" ? setPublicKey(e.target.value) : setPrivateKey(e.target.value))}
                rows={4}
                placeholder="留空则用上方最近生成的密钥"
              />
            </div>
            <div className="space-y-1">
              <Label>{action === "encrypt" ? "明文" : "密文（Base64）"}</Label>
              <Textarea value={input} onChange={(e) => setInput(e.target.value)} rows={4} placeholder="输入" />
            </div>
          </div>
          <div className="space-y-1">
            <Label>{action === "encrypt" ? "密文（Base64）" : "明文"}</Label>
            <Textarea value={output} readOnly rows={4} placeholder="结果" />
          </div>
        </>
      )}
      {error ? <p className="text-destructive text-sm">{error}</p> : null}
    </div>
  );
}

// ============ 格式化（json/xml/sql） ============

const FORMAT_ACTIONS: Record<string, { value: string; label: string }[]> = {
  "json-format": [
    { value: "format", label: "格式化" },
    { value: "minify", label: "压缩" },
    { value: "validate", label: "校验" },
  ],
  "xml-format": [
    { value: "format", label: "格式化" },
    { value: "minify", label: "压缩" },
    { value: "validate", label: "校验" },
  ],
  "sql-format": [{ value: "format", label: "格式化" }],
};

export function FormatToolUI({ code }: { code: string }) {
  const fallbackActions = React.useMemo(() => [{ value: "format", label: "格式化" }], []);
  const actions = FORMAT_ACTIONS[code] ?? fallbackActions;
  const [action, setAction] = React.useState(actions[0]?.value ?? "format");
  const [input, setInput] = React.useState("");
  const { loading, result, error, run } = useToolExecute();
  const output = result ? resultText(result) : "";

  return (
    <div className="space-y-4">
      <div className="flex items-center gap-2">
        <Label className="w-16">动作</Label>
        <Select value={action} onValueChange={setAction}>
          <SelectTrigger className="w-32">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {actions.map((a) => (
              <SelectItem key={a.value} value={a.value}>
                {a.label}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Button onClick={() => run(code, { action, text: input })} disabled={loading || !input.trim()}>
          {loading ? "计算中…" : "执行"}
        </Button>
      </div>
      <div className="grid gap-3 md:grid-cols-2">
        <div className="space-y-1">
          <Label>输入</Label>
          <Textarea
            value={input}
            onChange={(e) => setInput(e.target.value)}
            rows={12}
            placeholder={`输入待${actions.find((a) => a.value === action)?.label ?? "处理"}的内容`}
            className="font-mono text-[0.8125rem]"
          />
        </div>
        <div className="space-y-1">
          <Label>输出</Label>
          <Textarea value={output} readOnly rows={12} placeholder="结果" className="font-mono text-[0.8125rem]" />
        </div>
      </div>
      {error ? <p className="text-destructive text-sm">{error}</p> : null}
    </div>
  );
}

// ============ 颜色转换（color-convert） ============

export function ColorToolUI({ code }: { code: string }) {
  const [color, setColor] = React.useState("#3b82f6");
  const { loading, result, error, run } = useToolExecute();

  React.useEffect(() => {
    void run(code, { color });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const swatches: { label: string; key: string }[] = [
    { label: "RGB", key: "rgb" },
    { label: "HSL", key: "hsl" },
    { label: "HSV", key: "hsv" },
    { label: "CMYK", key: "cmyk" },
  ];

  return (
    <div className="space-y-4">
      <div className="flex items-center gap-3">
        <Label className="w-16">颜色</Label>
        <input
          type="color"
          value={color}
          onChange={(e) => setColor(e.target.value)}
          className="h-10 w-14 cursor-pointer rounded border bg-transparent"
          aria-label="选择颜色"
        />
        <Input value={color} onChange={(e) => setColor(e.target.value)} className="w-40 font-mono" />
        <Button onClick={() => run(code, { color })} disabled={loading || !color.trim()}>
          {loading ? "转换中…" : "转换"}
        </Button>
      </div>
      {result ? (
        <div className="grid grid-cols-2 gap-3 md:grid-cols-4">
          <div className="flex items-center gap-3 rounded border p-3">
            <span className="h-10 w-10 shrink-0 rounded border" style={{ background: result.hex as string }} />
            <div className="min-w-0">
              <p className="text-muted-foreground text-xs">HEX</p>
              <p className="truncate font-mono text-sm">{result.hex as string}</p>
            </div>
          </div>
          {swatches.map((s) => (
            <div key={s.key} className="rounded border p-3">
              <p className="text-muted-foreground text-xs">{s.label}</p>
              <p className="truncate font-mono text-sm">{result[s.key] as string}</p>
            </div>
          ))}
        </div>
      ) : null}
      {error ? <p className="text-destructive text-sm">{error}</p> : null}
    </div>
  );
}

// ============ 路径匹配（path-search） ============

export function PathToolUI({ code }: { code: string }) {
  const [pattern, setPattern] = React.useState("**/*.ts");
  const [paths, setPaths] = React.useState("");
  const { loading, result, error, run } = useToolExecute();
  const matched = (result?.matched as string[]) ?? [];
  const unmatched = (result?.unmatched as string[]) ?? [];
  const singleMatches = result?.matches as boolean | undefined;

  return (
    <div className="space-y-4">
      <div className="flex items-center gap-2">
        <Label className="w-16">模式</Label>
        <Input value={pattern} onChange={(e) => setPattern(e.target.value)} className="w-64 font-mono" placeholder="glob，如 **/*.ts" />
        <Button onClick={() => run(code, { pattern, paths })} disabled={loading || !pattern.trim() || !paths.trim()}>
          {loading ? "匹配中…" : "匹配"}
        </Button>
      </div>
      <div className="space-y-1">
        <Label>路径（每行一条）</Label>
        <Textarea
          value={paths}
          onChange={(e) => setPaths(e.target.value)}
          rows={6}
          placeholder={"src/a.ts\nsrc/b.ts\nREADME.md"}
          className="font-mono text-[0.8125rem]"
        />
      </div>
      {result ? (
        <div className="grid gap-3 md:grid-cols-2">
          <div className="space-y-1">
            <Label>匹配（{matched.length}）</Label>
            <Textarea value={matched.join("\n")} readOnly rows={6} className="font-mono text-[0.8125rem]" />
          </div>
          <div className="space-y-1">
            <Label>未匹配（{unmatched.length}）</Label>
            <Textarea value={unmatched.join("\n")} readOnly rows={6} className="font-mono text-[0.8125rem]" />
          </div>
          {typeof singleMatches === "boolean" ? (
            <p className="text-sm">结果：{singleMatches ? "匹配" : "不匹配"}</p>
          ) : null}
        </div>
      ) : null}
      {error ? <p className="text-destructive text-sm">{error}</p> : null}
    </div>
  );
}

// ============ 图片处理（image-process） ============

const IMAGE_ACTIONS = [
  { value: "resize", label: "缩放" },
  { value: "crop", label: "裁剪" },
  { value: "rotate", label: "旋转" },
  { value: "flip", label: "翻转" },
  { value: "grayscale", label: "灰度" },
  { value: "convert", label: "格式转换" },
];

export function ImageToolUI({ code }: { code: string }) {
  const [imageBase64, setImageBase64] = React.useState<string | null>(null);
  const [fileName, setFileName] = React.useState("");
  const [action, setAction] = React.useState("resize");
  const [width, setWidth] = React.useState("800");
  const [height, setHeight] = React.useState("600");
  const [angle, setAngle] = React.useState("90");
  const [direction, setDirection] = React.useState("horizontal");
  const [format, setFormat] = React.useState("png");
  const [quality] = React.useState("85");
  const { loading, result, error, run } = useToolExecute();

  const onFile = (file: File | undefined) => {
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      setImageBase64(String(reader.result));
      setFileName(file.name);
    };
    reader.readAsDataURL(file);
  };

  const onRun = () => {
    if (!imageBase64) return;
    const params: Record<string, unknown> = { imageBase64, action, format, quality: Number(quality) };
    if (action === "resize") {
      params.width = Number(width) || undefined;
      params.height = Number(height) || undefined;
    } else if (action === "crop") {
      params.x = 0;
      params.y = 0;
      params.width = Number(width) || undefined;
      params.height = Number(height) || undefined;
    } else if (action === "rotate") {
      params.angle = Number(angle) || 0;
    } else if (action === "flip") {
      params.direction = direction;
    }
    run(code, params);
  };

  const outputUrl = result?.imageBase64 ? `data:image/${result.format ?? "png"};base64,${result.imageBase64}` : null;

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2">
        <Label className="w-16">动作</Label>
        <Select value={action} onValueChange={setAction}>
          <SelectTrigger className="w-32">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {IMAGE_ACTIONS.map((a) => (
              <SelectItem key={a.value} value={a.value}>
                {a.label}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        {action === "resize" || action === "crop" ? (
          <>
            <Input value={width} onChange={(e) => setWidth(e.target.value)} className="w-24" placeholder="宽" />
            <Input value={height} onChange={(e) => setHeight(e.target.value)} className="w-24" placeholder="高" />
          </>
        ) : null}
        {action === "rotate" ? (
          <Input value={angle} onChange={(e) => setAngle(e.target.value)} className="w-24" placeholder="角度" />
        ) : null}
        {action === "flip" ? (
          <Select value={direction} onValueChange={setDirection}>
            <SelectTrigger className="w-32">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="horizontal">水平</SelectItem>
              <SelectItem value="vertical">垂直</SelectItem>
            </SelectContent>
          </Select>
        ) : null}
        <Label className="w-12">格式</Label>
        <Select value={format} onValueChange={setFormat}>
          <SelectTrigger className="w-28">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {["png", "jpeg", "gif", "bmp"].map((f) => (
              <SelectItem key={f} value={f}>
                {f}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Button onClick={onRun} disabled={loading || !imageBase64}>
          {loading ? "处理中…" : "执行"}
        </Button>
      </div>
      <div className="grid gap-3 md:grid-cols-2">
        <div className="space-y-2">
          <Label>原图</Label>
          <label className="flex h-40 cursor-pointer items-center justify-center rounded border border-dashed text-sm text-muted-foreground">
            {fileName || "点击选择图片"}
            <input type="file" accept="image/*" className="hidden" onChange={(e) => onFile(e.target.files?.[0])} />
          </label>
          {imageBase64 ? (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={imageBase64} alt="原图" className="max-h-40 rounded border object-contain" />
          ) : null}
        </div>
        <div className="space-y-2">
          <Label>结果</Label>
          {outputUrl ? (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={outputUrl} alt="结果" className="max-h-40 rounded border object-contain" />
          ) : (
            <div className="flex h-40 items-center justify-center rounded border text-sm text-muted-foreground">结果</div>
          )}
        </div>
      </div>
      {error ? <p className="text-destructive text-sm">{error}</p> : null}
    </div>
  );
}

// ============ 证件照（id-photo） ============

const ID_PHOTO_PRESETS = ["一寸", "小一寸", "二寸", "小二寸", "大一寸", "护照", "美国签证", "日本签证", "五寸"];

export function IdPhotoToolUI({ code }: { code: string }) {
  const [imageBase64, setImageBase64] = React.useState<string | null>(null);
  const [fileName, setFileName] = React.useState("");
  const [preset, setPreset] = React.useState("一寸");
  const [backgroundColor, setBackgroundColor] = React.useState("#ffffff");
  const [format, setFormat] = React.useState("jpeg");
  const { loading, result, error, run } = useToolExecute();

  const onFile = (file: File | undefined) => {
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      setImageBase64(String(reader.result));
      setFileName(file.name);
    };
    reader.readAsDataURL(file);
  };

  const outputUrl = result?.imageBase64 ? `data:image/${result.format ?? "jpeg"};base64,${result.imageBase64}` : null;

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2">
        <Label className="w-16">规格</Label>
        <Select value={preset} onValueChange={setPreset}>
          <SelectTrigger className="w-36">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {ID_PHOTO_PRESETS.map((p) => (
              <SelectItem key={p} value={p}>
                {p}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Label className="w-16">背景色</Label>
        <input
          type="color"
          value={backgroundColor}
          onChange={(e) => setBackgroundColor(e.target.value)}
          className="h-10 w-14 cursor-pointer rounded border bg-transparent"
          aria-label="背景色"
        />
        <Label className="w-10">格式</Label>
        <Select value={format} onValueChange={setFormat}>
          <SelectTrigger className="w-28">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {["jpeg", "png"].map((f) => (
              <SelectItem key={f} value={f}>
                {f}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Button
          onClick={() => imageBase64 && run(code, { imageBase64, preset, backgroundColor, format })}
          disabled={loading || !imageBase64}
        >
          {loading ? "制作中…" : "制作"}
        </Button>
      </div>
      <div className="grid gap-3 md:grid-cols-2">
        <div className="space-y-2">
          <Label>原图</Label>
          <label className="flex h-56 cursor-pointer items-center justify-center rounded border border-dashed text-sm text-muted-foreground">
            {fileName || "点击选择照片"}
            <input type="file" accept="image/*" className="hidden" onChange={(e) => onFile(e.target.files?.[0])} />
          </label>
          {imageBase64 ? (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={imageBase64} alt="原图" className="max-h-56 rounded border object-contain" />
          ) : null}
        </div>
        <div className="space-y-2">
          <Label>证件照 {result?.pixels ? `（${result.pixels as string}）` : ""}</Label>
          {outputUrl ? (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={outputUrl} alt="证件照" className="max-h-56 rounded border object-contain" />
          ) : (
            <div className="flex h-56 items-center justify-center rounded border text-sm text-muted-foreground">
              结果
            </div>
          )}
        </div>
      </div>
      {error ? <p className="text-destructive text-sm">{error}</p> : null}
    </div>
  );
}
