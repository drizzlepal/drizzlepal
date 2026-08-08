import { ModulePage } from "@/components/module-page";
import { uiComponents } from "@/lib/registry";

export default function UiComponentsPage() {
  return (
    <ModulePage
      title="UI 基础组件"
      description="@workspace/ui 提供的基础 UI 组件接口文档。每个页面包含 MDX 说明、属性表格与可实时编辑预览的示例。"
      docs={uiComponents}
    />
  );
}
