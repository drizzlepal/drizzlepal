import { fetchToolPageWithIcons } from "@/lib/tool-api";
import { ToolsClient } from "./components/tools-client";

export const dynamic = "force-dynamic";

const PAGE_SIZE = 24;

export default async function ToolsPage() {
  const { records, total } = await fetchToolPageWithIcons({
    page: 1,
    size: PAGE_SIZE,
  });

  return <ToolsClient initialTools={records} initialTotal={total} />;
}
