<script setup lang="ts">
import type { TreeEntryView } from "~/types";

const props = defineProps<{
  node: TreeEntryView;
  depth: number;
  workspace: string;
  expanded: Set<string>;
}>();

const emit = defineEmits<{
  toggle: [path: string];
  openFile: [path: string];
  setWorkspace: [path: string];
}>();

const isDir = computed(() => props.node.type === "directory");
const isOpen = computed(() => props.expanded.has(props.node.path));
const icon = computed(() => (isDir.value ? (isOpen.value ? "▾" : "▸") : "·"));
const label = computed(() => props.node.name + (props.node.truncated ? " …" : ""));

function onNameClick() {
  if (isDir.value) emit("toggle", props.node.path);
  else if (props.node.type === "file") emit("openFile", props.node.path);
}
</script>

<template>
  <li>
    <div :style="{ paddingLeft: `${depth * 2}px` }">
      <span :class="isDir ? 'dir' : 'file'">{{ icon }}</span>
      <span
        class="node-name"
        :class="{ dir: isDir }"
        :title="node.path"
        @click="onNameClick"
      >{{ label }}</span>
      <button
        v-if="isDir"
        class="set-ws"
        type="button"
        @click="emit('setWorkspace', node.path)"
      >工作区</button>
      <span v-if="node.path === workspace" class="ws">当前</span>
    </div>
    <ul v-if="isDir && isOpen && node.children && node.children.length">
      <TreeNode
        v-for="child in node.children"
        :key="child.path"
        :node="child"
        :depth="depth + 1"
        :workspace="workspace"
        :expanded="expanded"
        @toggle="(path: string) => emit('toggle', path)"
        @open-file="(path: string) => emit('openFile', path)"
        @set-workspace="(path: string) => emit('setWorkspace', path)"
      />
    </ul>
  </li>
</template>
