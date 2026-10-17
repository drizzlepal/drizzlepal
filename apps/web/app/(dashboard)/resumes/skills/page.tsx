import { fetchKnowledgeList, fetchSkillList } from "@/lib/resume-api";
import { SkillsClient } from "../components/panel-clients";

export const dynamic = "force-dynamic";

export default async function SkillsPage() {
  const [skills, knowledge] = await Promise.all([fetchSkillList(), fetchKnowledgeList()]);
  return <SkillsClient skills={skills} knowledge={knowledge} />;
}
