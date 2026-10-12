import { fetchProviders, fetchSessions } from "@/lib/agentic-api";
import { AgenticWorkspace } from "./components/agentic-workspace";

export default async function AgenticPage() {
  const [providerResult, sessionResult] = await Promise.all([
    fetchProviders({ page: 1, size: 100 }),
    fetchSessions({ page: 1, size: 50, status: "ACTIVE" }),
  ]);
  return (
    <AgenticWorkspace
      initialProviders={providerResult.records}
      initialSessions={sessionResult.records}
    />
  );
}
