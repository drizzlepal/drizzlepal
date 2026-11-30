export interface TreeEntryView {
  name: string;
  path: string;
  type: "directory" | "file" | "other";
  size?: number;
  children?: TreeEntryView[];
  truncated?: boolean;
  error?: string;
}

export interface ConfigView {
  apiKeyMasked: string;
  apiKeyConfigured: boolean;
  apiKeyFromEnv: boolean;
  model: string;
  baseUrl: string;
  workspace: string;
  configPath: string;
}

export interface ChatItem {
  role: "user" | "assistant" | "tool" | "error";
  text: string;
  name?: string;
}

export interface InitialState {
  config: ConfigView;
  workspace: string;
  tree: TreeEntryView;
  expanded: string[];
}
