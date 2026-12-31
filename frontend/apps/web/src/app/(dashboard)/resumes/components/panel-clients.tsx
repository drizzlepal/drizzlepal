"use client";

import * as React from "react";
import { useRouter } from "next/navigation";
import type {
  Resume,
  ResumeStatus,
  SkillItem,
  KnowledgeItem,
  ProjectItem,
  TemplateItem,
} from "@/lib/client/apis/resume-api";
import { ResumesPanel } from "./resumes-panel";
import { SkillsPanel } from "./skills-panel";
import { KnowledgePanel } from "./knowledge-panel";
import { ProjectsPanel } from "./projects-panel";
import { TemplatesPanel } from "./templates-panel";

function usePanelRefresh() {
  const router = useRouter();
  const [isPending, startTransition] = React.useTransition();
  const refresh = React.useCallback(() => {
    startTransition(() => router.refresh());
  }, [router]);
  return { refresh, loading: isPending };
}

interface ResumesListClientProps {
  records: Resume[];
  total: number;
  page: number;
  size: number;
  keyword: string;
  status: ResumeStatus | null;
  skills: SkillItem[];
  projects: ProjectItem[];
  templates: TemplateItem[];
}

export function ResumesListClient({
  records,
  total,
  page,
  size,
  keyword,
  status,
  skills,
  projects,
  templates,
}: ResumesListClientProps) {
  const { refresh, loading } = usePanelRefresh();
  return (
    <ResumesPanel
      records={records}
      total={total}
      page={page}
      size={size}
      keyword={keyword}
      status={status}
      skills={skills}
      projects={projects}
      templates={templates}
      loading={loading}
      refresh={refresh}
    />
  );
}

export function SkillsClient({ skills, knowledge }: { skills: SkillItem[]; knowledge: KnowledgeItem[] }) {
  const { refresh, loading } = usePanelRefresh();
  return <SkillsPanel skills={skills} knowledge={knowledge} loading={loading} refresh={refresh} />;
}

export function KnowledgeClient({ knowledge, skills }: { knowledge: KnowledgeItem[]; skills: SkillItem[] }) {
  const { refresh, loading } = usePanelRefresh();
  return <KnowledgePanel knowledge={knowledge} skills={skills} loading={loading} refresh={refresh} />;
}

export function ProjectsClient({ projects }: { projects: ProjectItem[] }) {
  const { refresh, loading } = usePanelRefresh();
  return <ProjectsPanel projects={projects} loading={loading} refresh={refresh} />;
}

export function TemplatesClient({ templates }: { templates: TemplateItem[] }) {
  const { refresh, loading } = usePanelRefresh();
  return <TemplatesPanel templates={templates} loading={loading} refresh={refresh} />;
}
