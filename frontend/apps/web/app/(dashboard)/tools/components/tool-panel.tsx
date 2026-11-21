"use client";

// 工具抽屉：从底部弹出，按 code 路由到具体交互面板，右上角提供关闭按钮。

import * as React from "react";

import { Drawer, DrawerContent, DrawerTitle } from "@workspace/ui/components/drawer";
import { Button } from "@workspace/ui/components/button";
import { Badge } from "@workspace/ui/components/badge";
import { X } from "lucide-react";

import type { Tool } from "@workspace/domains-tool/domain";
import { categoryLabel } from "@workspace/domains-tool/domain";
import {
  ColorToolUI,
  EncodingToolUI,
  FormatToolUI,
  HashToolUI,
  HmacToolUI,
  IdPhotoToolUI,
  ImageToolUI,
  IpLocationToolUI,
  PathToolUI,
  RsaToolUI,
  SymmetricCryptoToolUI,
  WeatherToolUI,
} from "./tool-uis";

interface ToolPanelProps {
  tool: Tool | null;
  onClose: () => void;
}

function resolveToolUI(code: string) {
  switch (code) {
    case "base64":
    case "url":
    case "hex":
    case "html-entity":
    case "unicode-escape":
      return <EncodingToolUI code={code} />;
    case "hash":
      return <HashToolUI code={code} />;
    case "hmac":
      return <HmacToolUI code={code} />;
    case "aes":
    case "des":
      return <SymmetricCryptoToolUI code={code} />;
    case "rsa":
      return <RsaToolUI code={code} />;
    case "json-format":
    case "xml-format":
    case "sql-format":
      return <FormatToolUI code={code} />;
    case "color-convert":
      return <ColorToolUI code={code} />;
    case "path-search":
      return <PathToolUI code={code} />;
    case "image-process":
      return <ImageToolUI code={code} />;
    case "id-photo":
      return <IdPhotoToolUI code={code} />;
    case "ip-location":
      return <IpLocationToolUI code={code} />;
    case "weather":
      return <WeatherToolUI code={code} />;
    default:
      return (
        <p className="py-8 text-center text-muted-foreground text-dp-sm">
          该工具暂无可用的交互界面。
        </p>
      );
  }
}

export function ToolPanel({ tool, onClose }: ToolPanelProps) {
  return (
    <Drawer
      open={tool !== null}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
    >
      <DrawerContent className="h-dvh w-full rounded-none border-t-0 data-[vaul-drawer-direction=bottom]:mt-0 data-[vaul-drawer-direction=bottom]:rounded-t-none data-[vaul-drawer-direction=bottom]:border-t-0">
        <div className="relative flex items-start gap-2 px-5 pt-5 pr-14">
          <div className="min-w-0 flex-1">
            <DrawerTitle className="flex items-center gap-2">
              {tool?.name ?? ""}
              {tool ? <Badge variant="secondary">{categoryLabel(tool.category)}</Badge> : null}
            </DrawerTitle>
            <p className="text-muted-foreground text-dp-sm/6">{tool?.description ?? ""}</p>
          </div>
          <Button
            variant="ghost"
            size="icon"
            aria-label="关闭"
            onClick={onClose}
            className="absolute top-4 right-4"
          >
            <X className="h-4 w-4" />
          </Button>
        </div>
        <div className="min-h-0 flex-1 overflow-y-auto px-5 pt-4 pb-8">
          {tool ? resolveToolUI(tool.code) : null}
        </div>
      </DrawerContent>
    </Drawer>
  );
}
