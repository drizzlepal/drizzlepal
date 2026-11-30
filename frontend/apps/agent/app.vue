<script setup lang="ts">
import type { ChatItem, ConfigView, InitialState, TreeEntryView } from "~/types";

const { data: stateResponse } = await useFetch<{ success: boolean; data: InitialState }>("/api/state");
const initial = computed(() => stateResponse.value!.data);

const config = ref<ConfigView>(initial.value.config);
const workspace = ref(initial.value.workspace);
const tree = ref<TreeEntryView>(initial.value.tree);
const expanded = reactive(new Set<string>(initial.value.expanded ?? []));
const browsePath = ref("");
const noticeText = ref("");
const messages = ref<ChatItem[]>([]);
const prompt = ref("");
const busy = ref(false);
const configOpen = ref(false);
const fileOpen = ref(false);
const editingPath = ref("");
const fileContent = ref("");
const cfgKey = ref("");
const cfgModel = ref(config.value.model);
const cfgBase = ref(config.value.baseUrl);

const workspaceLabel = computed(() => `工作空间：${workspace.value || "加载中…"}`);

watch(messages, async () => {
  await nextTick();
  const el = document.getElementById("messages");
  if (el) el.scrollTop = el.scrollHeight;
});

function notice(message: string) {
  noticeText.value = message;
}

function toggleNode(path: string) {
  if (expanded.has(path)) expanded.delete(path);
  else expanded.add(path);
}

async function refreshTree(path?: string) {
  try {
    const query = path ? `?path=${encodeURIComponent(path)}&depth=2` : "?depth=2";
    tree.value = (await $fetch(`/api/tree${query}`)) as TreeEntryView;
    expanded.add(tree.value.path);
  } catch (error) {
    notice(error instanceof Error ? error.message : String(error));
  }
}

async function setWorkspace(path: string) {
  try {
    const result = (await $fetch("/api/workspace", {
      method: "POST",
      body: { path },
    })) as { workspace: string };
    workspace.value = result.workspace;
    await $fetch("/api/reset", { method: "POST" });
    messages.value = [];
    notice(`工作空间已切换为 ${result.workspace}`);
    await refreshTree(path);
  } catch (error) {
    notice(error instanceof Error ? error.message : String(error));
  }
}

async function openFile(path: string) {
  try {
    const file = (await $fetch(`/api/file?path=${encodeURIComponent(path)}`)) as {
      path: string;
      content: string;
    };
    editingPath.value = file.path;
    fileContent.value = file.content;
    fileOpen.value = true;
  } catch (error) {
    notice(error instanceof Error ? error.message : String(error));
  }
}

async function saveFile() {
  try {
    await $fetch("/api/file", {
      method: "PUT",
      body: { path: editingPath.value, content: fileContent.value },
    });
    fileOpen.value = false;
    notice(`已保存 ${editingPath.value}`);
    await refreshTree(workspace.value);
  } catch (error) {
    notice(error instanceof Error ? error.message : String(error));
  }
}

function openConfig() {
  cfgKey.value = "";
  cfgModel.value = config.value.model;
  cfgBase.value = config.value.baseUrl;
  configOpen.value = true;
}

async function saveConfig() {
  const patch: Record<string, string> = {
    model: cfgModel.value.trim(),
    baseUrl: cfgBase.value.trim(),
  };
  if (cfgKey.value.trim()) patch.apiKey = cfgKey.value.trim();
  try {
    config.value = (await $fetch("/api/config", { method: "PUT", body: patch })) as ConfigView;
    await $fetch("/api/reset", { method: "POST" });
    messages.value = [];
    configOpen.value = false;
    notice("配置已保存，会话已重置");
  } catch (error) {
    notice(error instanceof Error ? error.message : String(error));
  }
}

async function resetSession() {
  await $fetch("/api/reset", { method: "POST" });
  messages.value = [];
  notice("会话已重置");
}

async function sendChat() {
  const message = prompt.value.trim();
  if (!message || busy.value) return;
  prompt.value = "";
  busy.value = true;
  messages.value.push({ role: "user", text: message });
  let assistantIndex = -1;
  try {
    const response = await fetch("/api/chat", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ message }),
    });
    if (!response.ok || !response.body) {
      const payload = await response.json();
      throw new Error(payload.message || `请求失败：${response.status}`);
    }
    const reader = response.body.getReader();
    const decoder = new TextDecoder();
    let buffer = "";
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      const frames = buffer.split("\n\n");
      buffer = frames.pop() ?? "";
      for (const frame of frames) {
        const line = frame.split("\n").find((item) => item.startsWith("data: "));
        if (!line) continue;
        let event: Record<string, any>;
        try {
          event = JSON.parse(line.slice(6));
        } catch {
          continue;
        }
        if (event.type === "delta") {
          if (assistantIndex < 0) {
            assistantIndex = messages.value.length;
            messages.value.push({ role: "assistant", text: "" });
          }
          messages.value[assistantIndex].text += event.text;
        } else if (event.type === "tool_call") {
          messages.value.push({
            role: "tool",
            name: event.name,
            text: `调用 ${event.name} ${JSON.stringify(event.args)}`,
          });
        } else if (event.type === "tool_result") {
          messages.value.push({
            role: "tool",
            name: event.name,
            text: `${event.name} ${event.isError ? "失败" : "返回"}：${(event.text ?? "").slice(0, 600)}`,
          });
        } else if (event.type === "error") {
          messages.value.push({ role: "error", text: event.message ?? "执行失败" });
        }
      }
    }
    await refreshTree(workspace.value);
  } catch (error) {
    notice(error instanceof Error ? error.message : String(error));
  } finally {
    busy.value = false;
  }
}
</script>

<template>
  <div class="app-shell">
    <header class="topbar">
      <div class="title">
        <span class="logo">PI</span>
        <div>
          <h1>文件工作区智能体</h1>
          <p :title="workspace">{{ workspaceLabel }}</p>
        </div>
      </div>
      <div class="actions">
        <button class="btn ghost" type="button" @click="openConfig">模型配置</button>
        <button class="btn ghost" type="button" @click="resetSession">新会话</button>
      </div>
    </header>

    <div v-if="noticeText" class="notice">
      {{ noticeText }}
      <button class="link-btn" type="button" @click="notice('')">关闭</button>
    </div>

    <main class="layout">
      <aside class="sidebar">
        <div class="sidebar-head">
          <div class="section-title">系统文件树</div>
          <div class="browse">
            <input v-model="browsePath" type="text" placeholder="目录绝对路径" @keydown.enter="refreshTree(browsePath || undefined)" />
            <button class="btn small" type="button" @click="refreshTree(browsePath || undefined)">浏览</button>
          </div>
          <div class="tree-root">
            <span>{{ tree.path }}</span>
            <button class="link-btn" type="button" @click="setWorkspace(tree.path)">设为工作区</button>
          </div>
        </div>
        <div class="tree">
          <ul>
            <TreeNode
              :node="tree"
              :depth="0"
              :workspace="workspace"
              :expanded="expanded"
              @toggle="toggleNode"
              @open-file="openFile"
              @set-workspace="setWorkspace"
            />
          </ul>
        </div>
      </aside>

      <section class="chat">
        <div id="messages" class="messages">
          <div v-if="!messages.length" class="empty">
            <div class="empty-icon">PI</div>
            <p>让智能体在选定工作空间内查看或修改文件</p>
            <p class="muted">例如：列出工作空间文件树，然后读取 README.md</p>
          </div>
          <div v-for="(item, index) in messages" :key="index" class="msg" :class="item.role">
            <div v-if="item.name" class="who">{{ item.name }}</div>
            {{ item.text }}
          </div>
        </div>
        <div class="composer">
          <textarea v-model="prompt" rows="2" placeholder="输入任务，例如：查看 src 目录并新建 hello.txt" @keydown.enter.exact.prevent="sendChat"></textarea>
          <button class="btn primary" type="button" :disabled="busy || !prompt.trim()" @click="sendChat">
            {{ busy ? "处理中…" : "发送" }}
          </button>
        </div>
      </section>
    </main>

    <div v-if="configOpen" class="modal">
      <div class="modal-box">
        <h2>OpenRouter 模型配置</h2>
        <p class="muted">API Key 保存在服务端本地配置文件，接口只返回脱敏值。</p>
        <label>API Key <span class="muted">{{ config.apiKeyConfigured ? `（当前：${config.apiKeyMasked}）` : "" }}</span></label>
        <input v-model="cfgKey" type="password" autocomplete="off" placeholder="留空表示不修改" />
        <label>模型 ID</label>
        <input v-model="cfgModel" type="text" placeholder="例如：openai/gpt-4o-mini" />
        <label>OpenRouter Base URL</label>
        <input v-model="cfgBase" type="text" placeholder="https://openrouter.ai/api/v1" />
        <div class="modal-actions">
          <button class="btn ghost" type="button" @click="configOpen = false">取消</button>
          <button class="btn primary" type="button" @click="saveConfig">保存</button>
        </div>
      </div>
    </div>

    <div v-if="fileOpen" class="modal">
      <div class="modal-box wide">
        <h2>编辑文件</h2>
        <p class="muted">{{ editingPath }}</p>
        <textarea id="file-content" v-model="fileContent" spellcheck="false"></textarea>
        <div class="modal-actions">
          <button class="btn ghost" type="button" @click="fileOpen = false">取消</button>
          <button class="btn primary" type="button" @click="saveFile">保存文件</button>
        </div>
      </div>
    </div>
  </div>
</template>
