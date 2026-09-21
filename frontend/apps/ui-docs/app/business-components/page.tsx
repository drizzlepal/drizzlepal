import { ModulePage } from "@/components/module-page";
import { businessComponents } from "@/lib/registry";

export default function BusinessComponentsPage() {
  return (
    <ModulePage
      title="业务组件"
      description="@workspace/business-ui 提供的业务组件接口文档。业务组件基于基础 UI 组件二次封装，面向具体业务场景。"
      docs={businessComponents}
    />
  );
}
