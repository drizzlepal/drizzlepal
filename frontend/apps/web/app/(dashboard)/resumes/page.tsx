import { redirect } from "next/navigation";
import { asString, parsePositiveInt } from "@workspace/commons/utils/parse";
import {
  fetchProjectList,
  fetchResumePage,
  fetchSkillList,
  fetchTemplateList,
} from "@/lib/resume-api";
import { asResumeStatus } from "@workspace/domains-resume/domain";
import { ResumesListClient } from "./components/panel-clients";

export const dynamic = "force-dynamic";

const DEFAULT_SIZE = 20;

interface PageProps {
  searchParams: Promise<{ [key: string]: string | string[] | undefined }>;
}

export default async function ResumesPage({ searchParams }: PageProps) {
  const params = await searchParams;

  // 旧 ?tab=… 链接兼容跳转到子路由
  const legacyTab = asString(params.tab);
  if (legacyTab && ["skills", "knowledge", "projects", "templates"].includes(legacyTab)) {
    redirect(`/resumes/${legacyTab}`);
  }

  const keyword = asString(params.keyword) ?? "";
  const status = asResumeStatus(asString(params.status));
  const page = Math.max(1, parsePositiveInt(asString(params.page)) ?? 1);
  const size = Math.max(1, parsePositiveInt(asString(params.size)) ?? DEFAULT_SIZE);

  const [resumePage, skills, projects, templates] = await Promise.all([
    fetchResumePage({ page, size, keyword: keyword || undefined, status }),
    fetchSkillList(),
    fetchProjectList(),
    fetchTemplateList(),
  ]);

  return (
    <ResumesListClient
      records={resumePage.records}
      total={resumePage.total}
      page={resumePage.page}
      size={resumePage.size}
      keyword={keyword}
      status={status ?? null}
      skills={skills}
      projects={projects}
      templates={templates}
    />
  );
}
