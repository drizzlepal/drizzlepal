export type PortType = "INTERNAL" | "EXTERNAL";

export type PortCategory = "CRYPTO" | "ENCODING" | "HTTP" | "CRAWLER";

export interface PortConfigSchema {
  type: "object";
  properties: Record<string, JsonSchemaProperty>;
  required?: string[];
}

export interface JsonSchemaProperty {
  type: "string" | "number" | "boolean" | "object" | "array";
  title?: string;
  description?: string;
  default?: unknown;
  enum?: string[];
  format?: string;
}

export interface Port {
  id: string;
  name: string;
  code: string;
  type: PortType;
  category: PortCategory;
  configJson: string;
  config?: Record<string, unknown>;
  enabled: boolean;
  createdAt?: string;
  updatedAt?: string;
  createdBy?: string;
  updatedBy?: string;
}

export interface PortPageParams {
  page?: number;
  size?: number;
  keyword?: string;
  type?: PortType;
  category?: PortCategory;
  enabled?: boolean;
}

export interface PortPageResult {
  records: Port[];
  total: number;
  page: number;
  size: number;
}

export interface PortInvokeInput {
  input: Record<string, unknown>;
}

export interface PortInvokeResult {
  success: boolean;
  data?: Record<string, unknown>;
  error?: string;
  errorCode?: string;
}

export const PORT_CATEGORY_LABELS: Record<PortCategory, string> = {
  CRYPTO: "加密",
  ENCODING: "编码",
  HTTP: "HTTP",
  CRAWLER: "爬虫",
};

export const PORT_TYPE_LABELS: Record<PortType, string> = {
  INTERNAL: "内部",
  EXTERNAL: "外部",
};

export const PORT_CATEGORY_CODES: PortCategory[] = ["CRYPTO", "ENCODING", "HTTP", "CRAWLER"];

export const PORT_TYPE_CODES: PortType[] = ["INTERNAL", "EXTERNAL"];

export interface PortFormData {
  name: string;
  code: string;
  type: PortType;
  category: PortCategory;
  configJson: string;
  enabled: boolean;
}