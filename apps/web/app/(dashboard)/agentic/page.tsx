import { fetchProviders } from "@/lib/agentic-api";
import { AgenticWorkspace } from "./components/agentic-workspace";

export default async function AgenticPage() {
  const result = await fetchProviders({ page: 1, size: 100 });
  return <AgenticWorkspace initialProviders={result.records} />;
}
