import { Schedule, ScheduleDetail } from "@/lib/schedule-api";
import { fetchScheduleDetails } from "@/lib/schedule-api";
import type { TagCategory, Tag } from "@/lib/models";

interface ScheduleWithDetails {
  schedule: Schedule;
  details: ScheduleDetail[];
}

interface HospitalGroup {
  hospitalName: string;
  schedules: ScheduleWithDetails[];
}

export interface WorkContentOptions {
  schedules: Schedule[];
  categories: TagCategory[];
  tags: Tag[];
}

export async function generateWorkContent(options: WorkContentOptions): Promise<string> {
  const { schedules, categories, tags } = options;

  if (schedules.length === 0) return "";

  const formatDateRange = () => {
    const minDate = new Date(
      Math.min(...schedules.map((s) => new Date(s.startTime).getTime())),
    );
    const maxDate = new Date(
      Math.max(...schedules.map((s) => new Date(s.endTime).getTime())),
    );
    const formatMMDD = (d: Date) =>
      `${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
    return `${formatMMDD(minDate)}-${formatMMDD(maxDate)}`;
  };

  const getTagName = (schedule: Schedule): string => {
    const tagIds = schedule.tagIds || [];
    if (tagIds.length === 0) return "其他";
    for (const tagId of tagIds) {
      const isCategory = !tagId.startsWith("tag-");
      if (isCategory) {
        const category = categories.find((c) => c.id === tagId);
        if (category) return category.name;
      } else {
        const realTagId = tagId.replace("tag-", "");
        const tag = tags.find((t) => t.id === realTagId);
        if (tag) return tag.name;
      }
    }
    return "其他";
  };

  const getWorkTypeCategoryId = (): string | null => {
    const workTypeCategory = categories.find((c) => c.name === "工作类型");
    return workTypeCategory ? workTypeCategory.id : null;
  };

  const getOtherTags = (schedule: Schedule): string[] => {
    const tagIds = schedule.tagIds || [];
    const otherTags: string[] = [];
    const workTypeCategoryId = getWorkTypeCategoryId();
    for (const tagId of tagIds) {
      if (tagId.startsWith("tag-")) {
        const realTagId = tagId.replace("tag-", "");
        const tag = tags.find((t) => t.id === realTagId);
        if (tag && tag.categoryId !== workTypeCategoryId) {
          otherTags.push(tag.name);
        }
      }
    }
    return otherTags;
  };

  const getHospitalName = (schedule: Schedule): string => {
    const otherTags = getOtherTags(schedule);
    return otherTags[0] ?? "";
  };

  const getStatusSortOrder = (schedule: Schedule): number => {
    const statusName = schedule.statusTagId
      ? tags.find((t) => t.id === schedule.statusTagId)?.name || ""
      : "";
    if (statusName === "已完成") return 0;
    if (statusName === "已取消") return 2;
    return 1;
  };

  const getDetailStatusSortOrder = (detail: ScheduleDetail): number => {
    const statusName = detail.statusTagId
      ? tags.find((t) => t.id === detail.statusTagId)?.name || ""
      : "";
    if (statusName === "已完成") return 0;
    if (statusName === "已取消") return 2;
    return 1;
  };

  const isCompleted = (statusName: string): boolean => {
    return statusName === "已完成";
  };

  const formatStatus = (statusName: string): string => {
    return statusName ? ` [${statusName === "进行中" ? "进行中,进度65%" : statusName}]` : "";
  };

  const groupedByTag = schedules.reduce(
    (acc, schedule) => {
      const tagName = getTagName(schedule);
      if (!acc[tagName]) {
        acc[tagName] = [];
      }
      acc[tagName].push(schedule);
      return acc;
    },
    {} as Record<string, Schedule[]>,
  );

  const workContentLines: string[] = [];
  const nextWeekPlansByTag: Record<string, HospitalGroup[]> = {};
  let scheduleIndex = 0;

  workContentLines.push(`${formatDateRange()} 工作内容：`);

  for (const [tagName, tagSchedules] of Object.entries(groupedByTag)) {
    const sortedSchedules = [...tagSchedules].sort(
      (a, b) => getStatusSortOrder(a) - getStatusSortOrder(b),
    );
    workContentLines.push(`${tagName}：`);

    const groupedByHospital = sortedSchedules.reduce(
      (acc, schedule) => {
        const hospitalName = getHospitalName(schedule);
        const key = hospitalName || `__other__${schedule.id}`;
        if (!acc[key]) {
          acc[key] = {
            hospitalName,
            schedules: [],
          };
        }
        acc[key].schedules.push(schedule);
        return acc;
      },
      {} as Record<string, { hospitalName: string; schedules: Schedule[] }>,
    );

    for (const [, group] of Object.entries(groupedByHospital)) {
      const hospitalSchedules = group.schedules;
      const hospitalName = group.hospitalName;
      
      const hospitalSchedulesWithDetails = await Promise.all(
        hospitalSchedules.map(async (s) => ({
          schedule: s,
          details: (await fetchScheduleDetails(s.id)).sort(
            (a, b) => getDetailStatusSortOrder(a) - getDetailStatusSortOrder(b),
          ),
        }))
      );

      if (hospitalSchedulesWithDetails.length === 0) {
        scheduleIndex++;
        continue;
      }

      const firstItem = hospitalSchedulesWithDetails[0];
      if (!firstItem) {
        scheduleIndex++;
        continue;
      }

      const firstSchedule = firstItem.schedule;
      const title = firstSchedule.title || "";
      const description = firstSchedule.description || "";
      const statusName = firstSchedule.statusTagId
        ? tags.find((t) => t.id === firstSchedule.statusTagId)?.name || ""
        : "";
      const prefix = hospitalName ? hospitalName + ":" : "";

      if (isCompleted(statusName)) {
        if (hospitalSchedulesWithDetails.length === 1) {
          const details = firstItem.details;
          if (details.length > 0) {
            workContentLines.push(`    ${scheduleIndex + 1}. ${prefix}${title},${description}${formatStatus(statusName)}`);
            details.forEach((detail: ScheduleDetail, idx: number) => {
              const detailTitle = detail.title || "";
              const detailDescription = detail.description || "";
              const detailStatusName = detail.statusTagId
                ? tags.find((t) => t.id === detail.statusTagId)?.name || ""
                : "";
              if (isCompleted(detailStatusName)) {
                if (detailDescription) {
                  workContentLines.push(`        (${idx + 1}) ${detailTitle},${detailDescription}${formatStatus(detailStatusName)}`);
                } else {
                  workContentLines.push(`        (${idx + 1}) ${detailTitle}${formatStatus(detailStatusName)}`);
                }
              } else {
                if (!nextWeekPlansByTag[tagName]) {
                  nextWeekPlansByTag[tagName] = [];
                }
                let hospitalGroup = nextWeekPlansByTag[tagName].find(
                  (g) => g.hospitalName === hospitalName
                );
                if (!hospitalGroup) {
                  hospitalGroup = { hospitalName, schedules: [] };
                  nextWeekPlansByTag[tagName].push(hospitalGroup);
                }
                hospitalGroup.schedules.push({ schedule: firstSchedule, details: [detail] });
              }
            });
          } else {
            workContentLines.push(`    ${scheduleIndex + 1}. ${prefix}${title},${description}${formatStatus(statusName)}`);
          }
        } else {
          workContentLines.push(`    ${scheduleIndex + 1}. ${prefix}${formatStatus(statusName)}`);
          hospitalSchedulesWithDetails.forEach(({ schedule, details }, idx) => {
            const st = schedule.title || "";
            const sd = schedule.description || "";
            const ss = schedule.statusTagId
              ? tags.find((t) => t.id === schedule.statusTagId)?.name || ""
              : "";
            if (details.length > 0) {
              details.forEach((detail, detailIdx) => {
                const dt = detail.title || "";
                const dd = detail.description || "";
                const ds = detail.statusTagId
                  ? tags.find((t) => t.id === detail.statusTagId)?.name || ""
                  : "";
                if (isCompleted(ds)) {
                  if (dd) {
                    workContentLines.push(`        (${idx + 1}.${detailIdx + 1}) ${dt},${dd}${formatStatus(ds)}`);
                  } else {
                    workContentLines.push(`        (${idx + 1}.${detailIdx + 1}) ${dt}${formatStatus(ds)}`);
                  }
                } else {
                  if (!nextWeekPlansByTag[tagName]) {
                    nextWeekPlansByTag[tagName] = [];
                  }
                  let hospitalGroup = nextWeekPlansByTag[tagName].find(
                    (g) => g.hospitalName === hospitalName
                  );
                  if (!hospitalGroup) {
                    hospitalGroup = { hospitalName, schedules: [] };
                    nextWeekPlansByTag[tagName].push(hospitalGroup);
                  }
                  hospitalGroup.schedules.push({ schedule, details: [detail] });
                }
              });
            } else {
              if (isCompleted(ss)) {
                if (sd) {
                  workContentLines.push(`        (${idx + 1}) ${st},${sd}${formatStatus(ss)}`);
                } else {
                  workContentLines.push(`        (${idx + 1}) ${st}${formatStatus(ss)}`);
                }
              } else {
                if (!nextWeekPlansByTag[tagName]) {
                  nextWeekPlansByTag[tagName] = [];
                }
                let hospitalGroup = nextWeekPlansByTag[tagName].find(
                  (g) => g.hospitalName === hospitalName
                );
                if (!hospitalGroup) {
                  hospitalGroup = { hospitalName, schedules: [] };
                  nextWeekPlansByTag[tagName].push(hospitalGroup);
                }
                hospitalGroup.schedules.push({ schedule, details: [] });
              }
            }
          });
        }
      } else {
        if (!nextWeekPlansByTag[tagName]) {
          nextWeekPlansByTag[tagName] = [];
        }
        let hospitalGroup = nextWeekPlansByTag[tagName].find(
          (g) => g.hospitalName === hospitalName
        );
        if (!hospitalGroup) {
          hospitalGroup = { hospitalName, schedules: [] };
          nextWeekPlansByTag[tagName].push(hospitalGroup);
        }
        hospitalGroup.schedules.push(...hospitalSchedulesWithDetails);
      }
      scheduleIndex++;
    }
  }

  workContentLines.push("");
  workContentLines.push("下周工作计划：");

  const hasNextWeekPlans = Object.values(nextWeekPlansByTag).some((groups) => groups.length > 0);
  
  if (!hasNextWeekPlans) {
    workContentLines.push("    1. 现场技术支持");
    workContentLines.push("    2. ");
  } else {
    let nextPlanIndex = 1;
    for (const [tagName, hospitalGroups] of Object.entries(nextWeekPlansByTag)) {
      if (hospitalGroups.length === 0) continue;
      
      workContentLines.push(`    ${tagName}：`);

      for (const group of hospitalGroups) {
        const { hospitalName, schedules } = group;
        if (schedules.length === 0) continue;
        
        const prefix = hospitalName ? hospitalName + ":" : "";
        const firstItem = schedules[0];
        if (!firstItem) continue;
        
        const firstSchedule = firstItem.schedule;
        const firstTitle = firstSchedule.title || "";
        const firstDesc = firstSchedule.description || "";
        const firstStatus = firstSchedule.statusTagId
          ? tags.find((t) => t.id === firstSchedule.statusTagId)?.name || ""
          : "";

        if (schedules.length === 1) {
          const details = firstItem.details;
          if (details.length > 0) {
            workContentLines.push(`        ${nextPlanIndex}. ${prefix}${firstTitle},${firstDesc}${formatStatus(firstStatus)}`);
            details.forEach((detail: ScheduleDetail, idx: number) => {
              const dt = detail.title || "";
              const dd = detail.description || "";
              const ds = detail.statusTagId
                ? tags.find((t) => t.id === detail.statusTagId)?.name || ""
                : "";
              if (dd) {
                workContentLines.push(`            (${idx + 1}) ${dt},${dd}${formatStatus(ds)}`);
              } else {
                workContentLines.push(`            (${idx + 1}) ${dt}${formatStatus(ds)}`);
              }
            });
          } else {
            workContentLines.push(`        ${nextPlanIndex}. ${prefix}${firstTitle},${firstDesc}${formatStatus(firstStatus)}`);
          }
        } else {
          const allDescs = schedules.map(({ schedule, details }) => {
            const t = schedule.title || "";
            const d = schedule.description || "";
            if (details.length > 0) {
              const detailParts = details.map((detail: ScheduleDetail) => {
                const dt = detail.title || "";
                const dd = detail.description || "";
                const ds = detail.statusTagId
                  ? tags.find((tag) => tag.id === detail.statusTagId)?.name || ""
                  : "";
                return dd ? `${dt},${dd}${formatStatus(ds)}` : `${dt}${formatStatus(ds)}`;
              });
              return d ? `${t},${d};${detailParts.join(";")}` : `${t};${detailParts.join(";")}`;
            }
            return d ? `${t},${d}` : `${t}`;
          });
          const mergedDesc = allDescs.join(";");
          workContentLines.push(`        ${nextPlanIndex}. ${prefix}${mergedDesc}${formatStatus(firstStatus)}`);

          nextPlanIndex++;
        }
      }
    }
  }

  return workContentLines.join("\n");
}
