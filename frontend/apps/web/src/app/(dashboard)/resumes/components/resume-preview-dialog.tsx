"use client";

import * as React from "react";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Badge } from "@workspace/ui/components/badge";
import { Mail, MapPin, Phone, User } from "lucide-react";
import {
  EMPTY_RESUME_PROFILE,
  EMPTY_TEMPLATE_LAYOUT,
  PROFICIENCY_LABELS,
  TEMPLATE_SECTION_LABELS,
  parseResumeProfile,
  parseTemplateLayout,
  projectPeriod,
} from "@workspace/domains-resume/domain";
import type { Resume, TemplateItem } from "@/lib/client/apis/resume-api";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
// import { ResumeFileViewer } from "@workspace/business-ui/components"; // 后续启用附件预览时取消注释

interface ResumePreviewDialogProps {
  resume: Resume;
  templates: TemplateItem[];
  onOpenChange: (open: boolean) => void;
}

/** 按模板 layout 的章节顺序渲染简历预览（打印友好）。 */
export function ResumePreviewDialog({
  resume,
  templates,
  onOpenChange,
}: ResumePreviewDialogProps) {
  const profile = parseResumeProfile(resume.profile) || EMPTY_RESUME_PROFILE;
  const template = templates.find((item) => item.id === resume.templateId);
  const layout = parseTemplateLayout(template?.layout);
  const accent = layout.accentColor || EMPTY_TEMPLATE_LAYOUT.accentColor;

  const sections: Record<string, React.ReactNode> = {
    profile: (
      <section key="profile" className="flex flex-col gap-2">
        <SectionTitle accent={accent}>基本信息</SectionTitle>
        <div className="grid gap-1.5 text-dp-sm text-muted-foreground sm:grid-cols-2">
          <span className="flex items-center gap-1.5">
            <User className="h-3.5 w-3.5" />
            {profile.fullName || "-"}
          </span>
          <span className="flex items-center gap-1.5">
            <Phone className="h-3.5 w-3.5" />
            {profile.phone || "-"}
          </span>
          <span className="flex items-center gap-1.5">
            <Mail className="h-3.5 w-3.5" />
            {profile.email || "-"}
          </span>
          <span className="flex items-center gap-1.5">
            <MapPin className="h-3.5 w-3.5" />
            {profile.location || "-"}
          </span>
        </div>
        {profile.summary && (
          <p className="whitespace-pre-wrap text-dp-sm">{profile.summary}</p>
        )}
      </section>
    ),
    educations: profile.educations ? (
      <section key="educations" className="flex flex-col gap-2">
        <SectionTitle accent={accent}>教育背景</SectionTitle>
        <p className="whitespace-pre-wrap text-dp-sm">{profile.educations}</p>
      </section>
    ) : null,
    skills: resume.skills.length > 0 ? (
      <section key="skills" className="flex flex-col gap-2">
        <SectionTitle accent={accent}>技能清单</SectionTitle>
        <ul className="flex flex-col gap-1.5">
          {resume.skills.map((skill) => (
            <li key={skill.id} className="flex items-start gap-2 text-dp-sm">
              <span className="font-medium">{skill.name}</span>
              <Badge variant="secondary" className="shrink-0">
                {PROFICIENCY_LABELS[skill.proficiency] ?? skill.proficiency}
              </Badge>
              {skill.years > 0 && (
                <span className="text-dp-xs text-muted-foreground">
                  {skill.years} 年
                </span>
              )}
              {skill.description && (
                <span className="min-w-0 flex-1 text-dp-xs text-muted-foreground">
                  {skill.description}
                </span>
              )}
            </li>
          ))}
        </ul>
      </section>
    ) : null,
    projects: resume.projects.length > 0 ? (
      <section key="projects" className="flex flex-col gap-2">
        <SectionTitle accent={accent}>项目经验</SectionTitle>
        <ul className="flex flex-col gap-3">
          {resume.projects.map((project) => (
            <li key={project.id} className="flex flex-col gap-1">
              <div className="flex flex-wrap items-baseline gap-2">
                <span className="text-dp-sm font-medium">{project.name}</span>
                <span className="text-dp-xs text-muted-foreground">
                  {project.organization}
                  {project.role ? ` · ${project.role}` : ""}
                </span>
                <span
                  className="ml-auto text-dp-xs"
                  style={{ color: accent }}
                >
                  {projectPeriod(project)}
                </span>
              </div>
              {project.techStack && (
                <p className="text-dp-xs text-muted-foreground">
                  技术栈：{project.techStack}
                </p>
              )}
              {project.highlights && (
                <p className="whitespace-pre-wrap text-dp-sm">{project.highlights}</p>
              )}
              {project.description && (
                <p className="whitespace-pre-wrap text-dp-xs text-muted-foreground">
                  {project.description}
                </p>
              )}
            </li>
          ))}
        </ul>
      </section>
    ) : null,
  };

  return (
    <Dialog open onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-3xl">
        <DialogHeader>
          <DialogTitle>简历预览 · {resume.name}</DialogTitle>
          <DialogDescription>
            {template ? `模板「${template.name}」` : "未选择模板"}
            {resume.targetPosition ? ` · ${resume.targetPosition}` : ""}
          </DialogDescription>
        </DialogHeader>

        <div className="flex flex-col h-[65vh]">
          <Tabs defaultValue="preview" className="flex-1">
            <TabsList className="border-b border-border">
              <TabsTrigger value="preview">结构化预览</TabsTrigger>
              <TabsTrigger value="file" disabled>原文件预览</TabsTrigger>
            </TabsList>

            <TabsContent value="preview" className="flex-1 overflow-hidden">
              <div className="max-h-[65vh] overflow-y-auto rounded-dp-md border border-border/60 bg-background p-6">
                <header
                  className="mb-4 border-b-2 pb-3"
                  style={{ borderColor: accent }}
                >
                  <h2 className="text-dp-lg font-semibold" style={{ color: accent }}>
                    {profile.fullName || resume.name}
                  </h2>
                  {resume.targetPosition && (
                    <p className="mt-0.5 text-dp-sm text-muted-foreground">
                      求职意向：{resume.targetPosition}
                    </p>
                  )}
                </header>

                <div className="flex flex-col gap-5">
                  {layout.sections.map((sectionKey) => {
                    const node = sections[sectionKey];
                    if (!node) return null;
                    return (
                      <div key={sectionKey} title={sectionKey}>
                        {node}
                      </div>
                    );
                  })}
                  {layout.sections.length === 0 && (
                    <p className="text-dp-sm text-muted-foreground">
                      当前模板未配置任何章节（可用章节：
                      {Object.keys(TEMPLATE_SECTION_LABELS).join("、")}）
                    </p>
                  )}
                </div>
              </div>
            </TabsContent>

            <TabsContent value="file" className="flex-1 overflow-hidden">
              <div className="flex items-center justify-center h-full text-muted-foreground">
                暂无简历附件（后续支持上传 PDF/Word 后将在此预览）
              </div>
            </TabsContent>
          </Tabs>
        </div>
      </DialogContent>
    </Dialog>
  );
}

function SectionTitle({
  accent,
  children,
}: {
  accent: string;
  children: React.ReactNode;
}) {
  return (
    <h3
      className="border-l-2 pl-2 text-dp-md font-semibold"
      style={{ borderColor: accent, color: accent }}
    >
      {children}
    </h3>
  );
}