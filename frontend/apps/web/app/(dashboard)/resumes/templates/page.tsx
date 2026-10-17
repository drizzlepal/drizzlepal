import { fetchTemplateList } from "@/lib/resume-api";
import { TemplatesClient } from "../components/panel-clients";

export const dynamic = "force-dynamic";

export default async function TemplatesPage() {
  const templates = await fetchTemplateList();
  return <TemplatesClient templates={templates} />;
}
