import { fetchKnowledgeList, fetchSkillList } from "@/lib/resume-api";
import { KnowledgeClient } from "../components/panel-clients";

export const dynamic = "force-dynamic";

export default async function KnowledgePage() {
  const [knowledge, skills] = await Promise.all([fetchKnowledgeList(), fetchSkillList()]);
  return <KnowledgeClient knowledge={knowledge} skills={skills} />;
}
