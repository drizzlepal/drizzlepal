import { asString, parsePositiveInt } from "@workspace/commons/utils/parse";
import {
  fetchKnowledgeList,
  fetchProjectList,
  fetchResumePage,
  fetchSkillList,
  fetchTemplateList,
} from "@/lib/resume-api";
import { asResumeStatus } from "@workspace/domains-resume/domain";
import { ResumesClient } from "./components/resumes-client";

export const dynamic = "force-dynamic";

const TABS = ["resumes", "skills", "knowledge", "projects", "templates"] as const;
type Tab = (typeof TABS)[number];

const DEFAULT_SIZE = 20;

interface PageProps {
  searchParams: Promise<{ [key: string]: string | string[] | undefined }>;
}

export default async function ResumesPage({ searchParams }: PageProps) {
  const params = await searchParams;
  const rawTab = asString(params.tab);
  const tab: Tab = TABS.includes(rawTab as Tab) ? (rawTab as Tab) : "resumes";
  const keyword = asString(params.keyword) ?? "";
  const status = asResumeStatus(asString(params.status));
  const page = Math.max(1, parsePositiveInt(asString(params.page)) ?? 1);
  const size = Math.max(1, parsePositiveInt(asString(params.size)) ?? DEFAULT_SIZE);

  const [resumePage, skills, knowledge, projects, templates] =
    await Promise.all([
      fetchResumePage({ page, size, keyword: keyword || undefined, status }),
      fetchSkillList(),
      fetchKnowledgeList(),
      fetchProjectList(),
      fetchTemplateList(),
    ]);

  return (
    <ResumesClient
      initialTab={tab}
      initialRecords={resumePage.records}
      initialTotal={resumePage.total}
      initialPage={resumePage.page}
      initialSize={resumePage.size}
      initialKeyword={keyword}
      initialStatus={status ?? null}
      initialSkills={skills}
      initialKnowledge={knowledge}
      initialProjects={projects}
      initialTemplates={templates}
    />
  );
}
