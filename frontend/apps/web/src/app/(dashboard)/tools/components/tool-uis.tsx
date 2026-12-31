// @ts-nocheck
"use client";

// 工具实际计算交互面板：按稳定编码路由到具体 UI。所有计算走后端
// `/api/tools/execute`（服务端 action），前端只做输入采集与结果展示。

import * as React from "react";

import { Button } from "@workspace/ui/components/button";
import { Badge } from "@workspace/ui/components/badge";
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
import { getErrorMessage } from "@workspace/commons/errors";

import { executeTool } from "@/lib/client/apis/tool-api";

import { cn } from "@workspace/ui/lib/utils";
import { Icons } from "@workspace/business-ui/components/weather";
import { getWeatherCodeIcon, parseHourlyForecast, type HourlyForecast } from "@workspace/business-ui/components/weather";

// Weather code to Chinese description mapping (based on wttr.in / World Weather Online codes)
function getWeatherDescZh(code: string | number): string {
  const c = typeof code === "string" ? parseInt(code, 10) : code;
  if (isNaN(c)) return "未知";
  // Clear/Sunny
  if (c === 113) return "晴";
  if (c === 116) return "局部多云";
  if (c === 119 || c === 122) return "多云";
  // Fog/Mist
  if ([143, 146, 149, 248, 260].includes(c)) return "烟霾/雾";
  // Light rain/drizzle
  if ([176, 179, 182, 185, 263, 266, 281, 284, 293, 296, 299, 302, 305, 308, 311, 314, 317].includes(c))
    return "雨";
  // Snow
  if ([179, 182, 185, 227, 230, 320, 323, 326, 329, 332, 335, 338, 350, 368, 371, 374, 377, 392, 395].includes(c))
    return "雪";
  // Thunder
  if ([200, 386, 389].includes(c)) return "雷雨";
  return "未知";
}

// Check if value is valid (not N/A, not empty, not "--")
function isValidValue(val: string | undefined | null): boolean {
  if (!val) return false;
  const v = String(val).trim();
  return v !== "" && v !== "N/A" && v !== "--" && v !== "null" && v !== "undefined";
}

// Format time from UTC to local (assuming observation time is in local time already based on city)
// The API returns observation time like "下午 01:15" which appears to be local time
function formatObservationTime(timeStr: string): string {
  return timeStr; // Already in local format from API
}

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
      const message = getErrorMessage(err, "执行失败");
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

// ============ IP 归属地查询（ip-location） ============

export function IpLocationToolUI({ code }: { code: string }) {
  const [mode, setMode] = React.useState<"specified" | "current">("specified");
  const [ip, setIp] = React.useState("");
  const { loading, result, error, run } = useToolExecute();

  const onRun = () => {
    if (mode === "current") {
      run(code, {});
    } else {
      const trimmed = ip.trim();
      if (!trimmed) return;
      // Basic IP validation
      if (!isValidIp(trimmed)) {
        toast.error("无效的 IP 地址格式");
        return;
      }
      if (isPrivateIp(trimmed)) {
        toast.error("内网地址无法查询归属地");
        return;
      }
      run(code, { ip: trimmed });
    }
  };

  // Parse result - API returns fields at root level
  const data = result as Record<string, unknown> | undefined;
  const status = (data?.status as string) ?? "";
  const found = data?.found === true;
  const country = (data?.country as string) ?? "";
  const countryCode = (data?.countryCode as string) ?? "";
  const regionName = (data?.regionName as string) ?? "";
  const city = (data?.city as string) ?? "";
  const lat = (data?.lat as number) ?? 0;
  const lon = (data?.lon as number) ?? 0;
  const timezone = (data?.timezone as string) ?? "";
  const queryIp = (data?.query as string) ?? "";
  const message = (data?.message as string) ?? "";

  // Initial state: no result, no error, not loading
  const isInitial = !loading && !result && !error;

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2">
        <Label className="w-16 shrink-0">查询方式</Label>
        <Select value={mode} onValueChange={setMode as (v: "specified" | "current") => void}>
          <SelectTrigger className="w-[160px]">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="specified">查询指定 IP</SelectItem>
            <SelectItem value="current">查询我的 IP</SelectItem>
          </SelectContent>
        </Select>
        {mode === "specified" ? (
          <Input
            value={ip}
            onChange={(e) => setIp(e.target.value)}
            className="w-56"
            placeholder="如：8.8.8.8 或 111.74.1.37"
            disabled={loading}
          />
        ) : null}
        <Button onClick={onRun} disabled={loading || (mode === "specified" && !ip.trim())}>
          {loading ? "查询中…" : "查询"}
        </Button>
      </div>

      {/* Initial state */}
      {isInitial && (
        <p className="text-muted-foreground text-sm text-center py-4">
          {mode === "specified"
            ? "请输入 IP 地址后点击查询"
            : "点击查询获取您的公网 IP 归属地"}
        </p>
      )}

      {/* Loading state */}
      {loading && (
        <div className="flex items-center gap-2 text-sm text-muted-foreground">
          <span className="animate-spin">⏳</span>
          正在查询...
        </div>
      )}

      {/* Error state */}
      {error && (
        <div className="rounded border p-3 bg-destructive/10 text-destructive text-sm">
          {error}
        </div>
      )}

      {/* Result state */}
      {result && !loading && !error && (
        <div className="space-y-3">
          {status === "fail" || !found ? (
            <div className="rounded border p-3 bg-yellow/10 text-yellow-800 text-sm">
              {message || "未找到该 IP 的归属地信息"}
            </div>
          ) : (
            <>
              <p className="text-muted-foreground text-xs">
                IP 归属地仅精确到城市级别，经纬度为大致位置，非精确定位。
              </p>
              <div className="grid grid-cols-1 gap-3 md:grid-cols-2 lg:grid-cols-4">
                {[
                  { label: "查询 IP", value: queryIp || ip || "—" },
                  { label: "国家", value: countryCode ? `${country} (${countryCode})` : (country || "—") },
                  { label: "省份", value: regionName || "—" },
                  { label: "城市", value: city || "—" },
                  { label: "时区", value: timezone || "—" },
                  { label: "经度", value: lon !== 0 ? String(lon) : "—" },
                  { label: "纬度", value: lat !== 0 ? String(lat) : "—" },
                ].map((f, idx) => (
                  <div key={idx} className="rounded border p-3">
                    <p className="text-muted-foreground text-xs">{f.label}</p>
                    <p className="font-mono text-sm truncate select-all">
                      {f.value}
                    </p>
                  </div>
                ))}
              </div>
              <div className="flex gap-2">
                <Button variant="outline" size="sm" onClick={() => copyToClipboard(queryIp || ip)}>
                  复制 IP
                </Button>
                <Button variant="outline" size="sm" onClick={() => copyToClipboard(JSON.stringify(data, null, 2))}>
                  复制完整结果
                </Button>
              </div>
            </>
          )}
        </div>
      )}
    </div>
  );
}

// IP validation
function isValidIp(ip: string): boolean {
  const ipv4Regex = /^(?:(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\.){3}(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$/;
  const ipv6Regex = /^(?:[0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4}$|^::1$|^::$/;
  return ipv4Regex.test(ip) || ipv6Regex.test(ip);
}

// Check if IP is private/internal
function isPrivateIp(ip: string): boolean {
  if (ip === "127.0.0.1" || ip === "::1") return true;
  if (ip.startsWith("10.")) return true;
  if (ip.startsWith("192.168.")) return true;
  if (ip.startsWith("172.") && /^172\.(1[6-9]|2[0-9]|3[0-1])\./.test(ip)) return true;
  if (ip.startsWith("169.254.")) return true; // link-local
  if (ip.startsWith("fc00:") || ip.startsWith("fd00:")) return true; // IPv6 ULA
  return false;
}

function copyToClipboard(text: string) {
  navigator.clipboard.writeText(text).then(() => {
    toast.success("已复制到剪贴板");
  }).catch(() => {
    toast.error("复制失败");
  });
}

// ============ 天气查询（weather） ============

// Helper: 安全获取字符串值
function getStringValue(obj: Record<string, unknown>, key: string, fallback = "—"): string {
  const value = obj[key];
  if (value == null) return fallback;
  if (typeof value === "string") return value;
  return String(value);
}

// Helper: 渲染天文数据
function renderAstronomy(current: Record<string, unknown>): React.ReactNode {
  const sunrise = current.sunrise as string | undefined;
  const sunset = current.sunset as string | undefined;
  const moonrise = current.moonrise as string | undefined;
  const moonset = current.moonset as string | undefined;
  const moonPhase = current.moonPhase as string | undefined;
  const moonIllumination = current.moonIllumination as string | undefined;
  const hasAstronomy = sunrise || sunset || moonrise || moonset || moonPhase || moonIllumination;
  if (!hasAstronomy) return null;

  const items: React.ReactNode[] = [
    sunrise && (
      <div key="sunrise" className="rounded p-2 bg-background">
        <p className="text-xs text-muted-foreground">日出</p>
        <p className="font-mono text-sm">{sunrise}</p>
      </div>
    ),
    sunset && (
      <div key="sunset" className="rounded p-2 bg-background">
        <p className="text-xs text-muted-foreground">日落</p>
        <p className="font-mono text-sm">{sunset}</p>
      </div>
    ),
    moonrise && (
      <div key="moonrise" className="rounded p-2 bg-background">
        <p className="text-xs text-muted-foreground">月出</p>
        <p className="font-mono text-sm">{moonrise}</p>
      </div>
    ),
    moonset && (
      <div key="moonset" className="rounded p-2 bg-background">
        <p className="text-xs text-muted-foreground">月落</p>
        <p className="font-mono text-sm">{moonset}</p>
      </div>
    ),
    moonPhase && (
      <div key="moonPhase" className="rounded p-2 bg-background md:col-span-2">
        <p className="text-xs text-muted-foreground">月相</p>
        <p className="text-sm">{moonPhase}</p>
      </div>
    ),
    moonIllumination && (
      <div key="moonIllumination" className="rounded p-2 bg-background">
        <p className="text-xs text-muted-foreground">月亮光照</p>
        <p className="font-semibold">{moonIllumination}</p>
      </div>
    ),
  ].filter((x): x is React.ReactElement => !!x);

  return (
    <div className="rounded border p-3 bg-muted/30">
      <p className="text-muted-foreground text-xs mb-2">天文数据</p>
      <div className="grid gap-2 md:grid-cols-4">
        {items}
      </div>
    </div>
  );
}

// Helper: 渲染第三行指标行
function renderMetricRow(current: Record<string, unknown>): React.ReactNode[] {
  const uv = (current.uvIndex as string) ?? (current.uv_index as string);
  const cloud = (current.cloudCover as string) ?? (current.cloudcover as string);
  const dew = (current.dewPointC as string) ?? (current.dew_point as string);
  const precip = (current.precipMM as string) ?? (current.precip as string);
  const windChill = (current.windChillC as string) ?? (current.wind_chill as string);
  const heatIndex = (current.heatIndexC as string) ?? (current.heat_index as string);
  const windGust = (current.windGustKmph as string) ?? (current.wind_gust as string);

  const items: React.ReactNode[] = [
    uv ? (
      <div key="uv" className="rounded border p-3">
        <p className="text-muted-foreground text-xs">紫外线指数</p>
        <p className="text-xl font-semibold">{uv}</p>
      </div>
    ) : null,
    cloud ? (
      <div key="cloud" className="rounded border p-3">
        <p className="text-muted-foreground text-xs">云量</p>
        <p className="text-xl font-semibold">{cloud}</p>
      </div>
    ) : null,
    dew ? (
      <div key="dew" className="rounded border p-3">
        <p className="text-muted-foreground text-xs">露点</p>
        <p className="text-xl font-semibold">{dew}</p>
      </div>
    ) : null,
    precip ? (
      <div key="precip" className="rounded border p-3">
        <p className="text-muted-foreground text-xs">降水量</p>
        <p className="text-xl font-semibold">{precip}</p>
      </div>
    ) : null,
    windChill ? (
      <div key="windChill" className="rounded border p-3">
        <p className="text-muted-foreground text-xs">风寒</p>
        <p className="text-xl font-semibold">{windChill}</p>
      </div>
    ) : null,
    heatIndex ? (
      <div key="heatIndex" className="rounded border p-3">
        <p className="text-muted-foreground text-xs">体感(热)</p>
        <p className="text-xl font-semibold">{heatIndex}</p>
      </div>
    ) : null,
    windGust ? (
      <div key="windGust" className="rounded border p-3">
        <p className="text-muted-foreground text-xs">阵风</p>
        <p className="text-xl font-semibold">{windGust}</p>
      </div>
    ) : null,
  ];
  return items.filter((x): x is React.ReactElement => !!x);
}

// ============ 天气查询（weather） ============

export function WeatherToolUI({ code }: { code: string }) {
  const [city, setCity] = React.useState("");
  const { loading, result, error, run } = useToolExecute();

  const onRun = () => {
    if (!city.trim()) return;
    run(code, { city: city.trim() });
  };

  const data = result as Record<string, unknown> | undefined;
  // The API returns weather data directly in result, not under result.current
  const current = data ?? {};
  const forecast = (data?.dailyForecasts as Record<string, unknown>[]) ?? [];
  const areaName = (data?.areaName as string) ?? "";
  const region = (data?.region as string) ?? "";
  const country = (data?.country as string) ?? "";
  const latitude = data?.latitude as string | undefined;
  const longitude = data?.longitude as string | undefined;
  const population = data?.population as string | undefined;
  const cached = data?.cached === true;

  // Get weather description in Chinese
  const weatherCode = current.weatherCode as string | number | undefined;
  const weatherDescZh = weatherCode ? getWeatherDescZh(weatherCode) : "未知";
  const weatherIconName = weatherCode ? getWeatherCodeIcon(String(weatherCode)) : "cloud";

  return (
    <div className="space-y-4">
      <div className="flex items-center gap-2 flex-wrap">
        <Label className="w-16 shrink-0">城市</Label>
        <Input
          value={city}
          onChange={(e) => setCity(e.target.value)}
          className="w-48"
          placeholder="如：北京、上海、广州"
        />
        <Button onClick={onRun} disabled={loading || !city.trim()}>
          {loading ? "查询中…" : "查询"}
        </Button>
        {cached && (
          <Badge variant="secondary" className="ml-2" title="数据来自缓存（30分钟内）">
            缓存数据
          </Badge>
        )}
      </div>
      {result ? (
        <div className="space-y-4">
          {/* 基础信息卡片 */}
          <div className="rounded border bg-card p-4">
            <div className="flex items-center gap-3">
              <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-primary/10">
                <span
                  className="text-2xl"
                  style={{ fontVariationSettings: '"FILL" 1' }}
                >
                  {Icons[weatherIconName as keyof typeof Icons] || Icons.cloud}
                </span>
              </div>
              <div className="flex-1 min-w-0">
                <p className="font-medium text-lg truncate">{areaName || city}</p>
                <p className="text-muted-foreground text-sm">
                  {region} {country ? `，${country}` : ""}
                  {latitude && longitude && ` · ${latitude}, ${longitude}`}
                  {population && ` · 人口 ${population}`}
                </p>
              </div>
            </div>

            {/* 当前天气核心指标 */}
            {current && (
              <div className="mt-4 space-y-4">
                <p className="font-medium text-sm text-muted-foreground">
                  当前天气 · 更新于 {formatObservationTime((current.observationTime as string) ?? "未知")}
                </p>

                {/* 第一行：温度、体感、天气描述 + 图标 */}
                <div className="grid gap-3 md:grid-cols-4">
                  <div className="rounded border p-3 bg-gradient-to-br from-primary/5 to-background">
                    <p className="text-muted-foreground text-xs">温度</p>
                    <p className="text-3xl font-bold">
                      {(current.temperature as string) ?? "—"}
                    </p>
                  </div>
                  <div className="rounded border p-3">
                    <p className="text-muted-foreground text-xs">体感</p>
                    <p className="text-2xl font-semibold">
                      {(current.feelsLike as string) ?? "—"}
                    </p>
                  </div>
                  <div className="rounded border p-3 md:col-span-2 flex items-center gap-3">
                    <span
                      className="text-3xl"
                      style={{ fontVariationSettings: '"FILL" 1' }}
                    >
                      {Icons[weatherIconName as keyof typeof Icons] || Icons.cloud}
                    </span>
                    <div>
                      <p className="text-muted-foreground text-xs">天气</p>
                      <p className="text-lg font-medium">{weatherDescZh}</p>
                    </div>
                  </div>
                </div>

                {/* 第二行：湿度、风速、气压、能见度 */}
                <div className="grid gap-3 md:grid-cols-4">
                  {isValidValue(current.humidity as string) && (
                    <div className="rounded border p-3">
                      <p className="text-muted-foreground text-xs">湿度</p>
                      <p className="text-xl font-semibold">
                        {(current.humidity as string) ?? "—"}
                      </p>
                    </div>
                  )}
                  {isValidValue(current.wind as string) && (
                    <div className="rounded border p-3">
                      <p className="text-muted-foreground text-xs">风速 / 方向</p>
                      <p className="text-lg font-semibold">
                        {(current.wind as string) ?? "—"}
                      </p>
                    </div>
                  )}
                  {isValidValue(current.pressure as string) && (
                    <div className="rounded border p-3">
                      <p className="text-muted-foreground text-xs">气压</p>
                      <p className="text-lg font-semibold">
                        {(current.pressure as string) ?? "—"}
                      </p>
                    </div>
                  )}
                  {isValidValue((current.visibility as string) ?? (current.visibilityMiles as string)) && (
                    <div className="rounded border p-3">
                      <p className="text-muted-foreground text-xs">能见度</p>
                      <p className="text-lg font-semibold">
                        {(current.visibility as string) ?? (current.visibilityMiles as string) ?? "—"}
                      </p>
                    </div>
                  )}
                </div>

                {/* 第三行：更多指标 - 只显示有效值 */}
                <div className="grid gap-3 md:grid-cols-5">
                  {isValidValue(current.uvIndex as string) && (
                    <div className="rounded border p-3">
                      <p className="text-muted-foreground text-xs">紫外线指数</p>
                      <p className="text-xl font-semibold">
                        {(current.uvIndex as string)}
                      </p>
                    </div>
                  )}
                  {isValidValue(current.cloudCover as string) && (
                    <div className="rounded border p-3">
                      <p className="text-muted-foreground text-xs">云量</p>
                      <p className="text-xl font-semibold">
                        {(current.cloudCover as string)}
                      </p>
                    </div>
                  )}
                  {isValidValue(current.dewPointC as string) && (
                    <div className="rounded border p-3">
                      <p className="text-muted-foreground text-xs">露点</p>
                      <p className="text-xl font-semibold">
                        {(current.dewPointC as string)}
                      </p>
                    </div>
                  )}
                  {isValidValue(current.precipMM as string) && (
                    <div className="rounded border p-3">
                      <p className="text-muted-foreground text-xs">降水量</p>
                      <p className="text-xl font-semibold">
                        {(current.precipMM as string)}
                      </p>
                    </div>
                  )}
                  {isValidValue(current.windChillC as string) && (
                    <div className="rounded border p-3">
                      <p className="text-muted-foreground text-xs">风寒</p>
                      <p className="text-xl font-semibold">
                        {(current.windChillC as string)}
                      </p>
                    </div>
                  )}
                  {isValidValue(current.heatIndexC as string) && (
                    <div className="rounded border p-3">
                      <p className="text-muted-foreground text-xs">体感(热)</p>
                      <p className="text-xl font-semibold">
                        {(current.heatIndexC as string)}
                      </p>
                    </div>
                  )}
                  {isValidValue(current.windGustKmph as string) && (
                    <div className="rounded border p-3">
                      <p className="text-muted-foreground text-xs">阵风</p>
                      <p className="text-xl font-semibold">
                        {(current.windGustKmph as string)}
                      </p>
                    </div>
                  )}
                </div>

                {/* 逐小时预报（可折叠） - 合并到一个位置 */}
                {forecast[0]?.hourlyRaw && (
                  <details className="group">
                    <summary className="cursor-pointer flex items-center gap-2 text-sm font-medium text-muted-foreground hover:text-foreground">
                      <span>逐小时预报</span>
                      <span className="text-xs text-muted-foreground">点击展开</span>
                    </summary>
                    <div className="mt-3 p-3 rounded border bg-muted/30 overflow-x-auto">
                      <HourlyForecastView hourlyRaw={forecast[0].hourlyRaw as string} />
                    </div>
                  </details>
                )}
              </div>
            )}

            {/* 3天预报 - 不包含今天，从明天开始 */}
            {forecast.length > 1 && (
              <div className="space-y-2">
                <p className="text-muted-foreground text-sm">未来 2 天预报</p>
                <div className="flex overflow-x-auto gap-2 pb-2">
                  {forecast.slice(1, 3).map((day, idx) => (
                    <DailyForecastCard key={idx} day={day} />
                  ))}
                </div>
              </div>
            )}

            {/* 当日详细预报（第1天的完整数据，包含天文数据） */}
            {forecast.length > 0 && (
              <details className="group">
                <summary className="cursor-pointer flex items-center gap-2 text-sm font-medium text-muted-foreground hover:text-foreground">
                  <span>今日详细预报</span>
                </summary>
                <DailyDetailView day={forecast[0] as Record<string, unknown>} />
              </details>
            )}
          </div>
        </div>
      ) : null}
      {error ? <p className="text-destructive text-sm">{error}</p> : null}
    </div>
  );
}
function HourlyForecastView({ hourlyRaw }: { hourlyRaw: string }) {
  const forecasts = parseHourlyForecast(hourlyRaw) as HourlyForecast[];

  if (forecasts.length === 0) {
    return <p className="text-xs text-muted-foreground">逐小时数据解析失败</p>;
  }

  return (
    <div className="flex gap-2 overflow-x-auto pb-2">
      {forecasts.slice(0, 12).map((h, i) => {
        // Handle time format: API returns "0", "300", "600", "900", etc.
        const timeStr = h.time ? String(h.time).padStart(4, "0") : "";
        const displayTime = timeStr ? `${timeStr.slice(0, 2)}:00` : `T${i}`;
        return (
          <div key={i} className="flex min-w-[80px] flex-col items-center gap-1 rounded border p-2 bg-background">
            <p className="text-xs text-muted-foreground">{displayTime}</p>
            <p className="text-lg font-semibold">
              {h.tempC}°
            </p>
            <p className="text-xs text-muted-foreground">
              体感 {h.feelsLikeC}°
            </p>
            <p className="text-xs text-muted-foreground">
              {parseFloat(h.precipMM || "0").toFixed(0)}% 雨
            </p>
            <p className="text-xs text-muted-foreground">
              {h.windKmph} km/h
            </p>
          </div>
        );
      })}
    </div>
  );
}

// 每日预报卡片
function DailyForecastCard({ day }: { day: Record<string, unknown> }) {
  const formatTemp = (val: string | undefined) => {
    if (!val) return "—";
    return val.includes("°") ? val : `${val}°`;
  };
  const weatherCode = day.weatherCode as string | number | undefined;
  const weatherDescZh = weatherCode ? getWeatherDescZh(weatherCode) : "未知";
  const weatherIconName = weatherCode ? getWeatherCodeIcon(String(weatherCode)) : "cloud";

  return (
    <div className="flex min-w-[130px] flex-col items-center gap-1 rounded border p-3 bg-muted/30">
      <p className="text-xs text-muted-foreground">
        {(day.date as string) ?? "—"}
      </p>
      <p className="text-2xl font-bold">
        {formatTemp(day.maxTempC as string) ?? formatTemp(day.maxTempF as string)}
      </p>
      <p className="text-sm text-muted-foreground">
        {formatTemp(day.minTempC as string) ?? formatTemp(day.minTempF as string)}
      </p>
      <div className="flex items-center gap-1 justify-center">
        <span
          className="text-xl"
          style={{ fontVariationSettings: '"FILL" 1' }}
        >
          {Icons[weatherIconName as keyof typeof Icons] || Icons.cloud}
        </span>
        <span className="text-xs text-muted-foreground">{weatherDescZh}</span>
      </div>
      <p className="text-xs text-center">
        UV {(day.uvIndexDaily as string) ?? "—"}
      </p>
    </div>
  );
}

// 当日详细预报
function DailyDetailView({ day }: { day: Record<string, unknown> }) {
  return (
    <div className="mt-3 p-3 rounded border bg-muted/30 space-y-4">
      {/* 温度范围 */}
      <div className="grid gap-3 md:grid-cols-4">
        <DetailItem label="最高温" value={(day.maxTempC as string) ?? (day.maxTempF as string) ?? "—"} unit="°C" />
        <DetailItem label="最低温" value={(day.minTempC as string) ?? (day.minTempF as string) ?? "—"} unit="°C" />
        <DetailItem label="平均温" value={(day.avgtempC as string) ?? (day.avgtempF as string) ?? "—"} unit="°C" />
        <DetailItem label="日照时长" value={(day.sunHour as string) ?? "—"} unit="h" />
      </div>

      {/* 天文数据 - 只在这里显示，避免重复 */}
      {((day.sunrise as string) || (day.sunset as string) || (day.moonrise as string) || (day.moonset as string)) && (
        <div className="grid gap-3 md:grid-cols-4">
          {(day.sunrise as string) && <DetailItem label="日出" value={day.sunrise as string} />}
          {(day.sunset as string) && <DetailItem label="日落" value={day.sunset as string} />}
          {(day.moonrise as string) && <DetailItem label="月出" value={day.moonrise as string} />}
          {(day.moonset as string) && <DetailItem label="月落" value={day.moonset as string} />}
        </div>
      )}

      {(day.moonPhase as string) && (
        <div className="grid gap-3 md:grid-cols-2">
          <DetailItem label="月相" value={day.moonPhase as string} />
          <DetailItem label="月亮光照" value={(day.moonIllumination as string) ?? "—"} unit="%" />
        </div>
      )}

      {(day.hourlyRaw as string) && (
        <details className="group">
          <summary className="cursor-pointer text-sm font-medium text-muted-foreground hover:text-foreground">
            逐小时详情
          </summary>
          <div className="mt-3 p-3 rounded border bg-background overflow-x-auto">
            <HourlyForecastView hourlyRaw={day.hourlyRaw as string} />
          </div>
        </details>
      )}
    </div>
  );
}

function DetailItem({ label, value, unit = "" }: { label: string; value: string; unit?: string }) {
  const hasUnit = value.includes("°") || value.includes("%") || value.includes("h") || value.includes("km") || value.includes("hPa") || value.includes("inHg");
  return (
    <div className="rounded border p-3 bg-background">
      <p className="text-xs text-muted-foreground">{label}</p>
      <p className="text-lg font-semibold">{value}{hasUnit ? "" : unit}</p>
    </div>
  );
}

// Export helper components and functions for testing
export { HourlyForecastView, DailyForecastCard, DailyDetailView, renderMetricRow, renderAstronomy };