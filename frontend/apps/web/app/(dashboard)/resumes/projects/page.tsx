import { fetchProjectList } from "@/lib/resume-api";
import { ProjectsClient } from "../components/panel-clients";

export const dynamic = "force-dynamic";

export default async function ProjectsPage() {
  const projects = await fetchProjectList();
  return <ProjectsClient projects={projects} />;
}
