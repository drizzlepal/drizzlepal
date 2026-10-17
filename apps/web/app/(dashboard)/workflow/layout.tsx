import { WorkflowShell } from "./components/workflow-shell";

export default function WorkflowLayout({ children }: { children: React.ReactNode }) {
  return <WorkflowShell>{children}</WorkflowShell>;
}
