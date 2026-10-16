"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import type { Resume, SkillItem, KnowledgeItem, ProjectItem, TemplateItem, ResumeStatus } from "@/lib/resume-api";
import { ResumesPanel } from "./resumes-panel";
import { SkillsPanel } from "./skills-panel";
import { KnowledgePanel } from "./knowledge-panel";
import { ProjectsPanel } from "./projects-panel";
import { TemplatesPanel } from "./templates-panel";

type Tab = "resumes" | "skills" | "knowledge" | "projects" | "templates";

interface ResumesClientProps {
  initialTab: Tab;
  initialRecords: Resume[];
  initialTotal: number;
  initialPage: number;
  initialSize: number;
  initialKeyword: string;
  initialStatus: ResumeStatus | null;
  initialSkills: SkillItem[];
  initialKnowledge: KnowledgeItem[];
  initialProjects: ProjectItem[];
  initialTemplates: TemplateItem[];
}

const TAB_LABELS: Array<{ value: Tab; label: string }> = [
  { value: "resumes", label: "我的简历" },
  { value: "skills", label: "技能管理" },
  { value: "knowledge", label: "知识库" },
  { value: "projects", label: "项目经验" },
  { value: "templates", label: "简历模板" },
];

export function ResumesClient({
  initialTab,
  initialRecords,
  initialTotal,
  initialPage,
  initialSize,
  initialKeyword,
  initialStatus,
  initialSkills,
  initialKnowledge,
  initialProjects,
  initialTemplates,
}: ResumesClientProps) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();
  const [tab, setTab] = React.useState<Tab>(initialTab);

  const refresh = React.useCallback(() => {
    startTransition(() => router.refresh());
  }, [router]);

  const handleTabChange = React.useCallback(
    (next: string) => {
      setTab(next as Tab);
      startTransition(() => {
        router.replace(next === "resumes" ? pathname : `${pathname}?tab=${next}`, {
          scroll: false,
        });
      });
    },
    [pathname, router],
  );

  return (
    <Tabs value={tab} onValueChange={handleTabChange} className="flex h-full flex-col gap-4 p-0">
      <TabsList>
        {TAB_LABELS.map((item) => (
          <TabsTrigger key={item.value} value={item.value}>
            {item.label}
          </TabsTrigger>
        ))}
      </TabsList>

      <TabsContent value="resumes" className="min-h-0 flex-1 w-full">
        <ResumesPanel
          records={initialRecords}
          total={initialTotal}
          page={initialPage}
          size={initialSize}
          keyword={initialKeyword}
          status={initialStatus}
          skills={initialSkills}
          projects={initialProjects}
          templates={initialTemplates}
          loading={isPending}
          refresh={refresh}
        />
      </TabsContent>

      <TabsContent value="skills" className="min-h-0 flex-1 w-full">
        <SkillsPanel
          skills={initialSkills}
          knowledge={initialKnowledge}
          loading={isPending}
          refresh={refresh}
        />
      </TabsContent>

      <TabsContent value="knowledge" className="min-h-0 flex-1 w-full">
        <KnowledgePanel
          knowledge={initialKnowledge}
          skills={initialSkills}
          loading={isPending}
          refresh={refresh}
        />
      </TabsContent>

      <TabsContent value="projects" className="min-h-0 flex-1 w-full">
        <ProjectsPanel projects={initialProjects} loading={isPending} refresh={refresh} />
      </TabsContent>

      <TabsContent value="templates" className="min-h-0 flex-1 w-full">
        <TemplatesPanel
          templates={initialTemplates}
          loading={isPending}
          refresh={refresh}
        />
      </TabsContent>
    </Tabs>
  );
}
