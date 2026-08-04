"use strict";
var __awaiter = (this && this.__awaiter) || function (thisArg, _arguments, P, generator) {
    function adopt(value) { return value instanceof P ? value : new P(function (resolve) { resolve(value); }); }
    return new (P || (P = Promise))(function (resolve, reject) {
        function fulfilled(value) { try { step(generator.next(value)); } catch (e) { reject(e); } }
        function rejected(value) { try { step(generator["throw"](value)); } catch (e) { reject(e); } }
        function step(result) { result.done ? resolve(result.value) : adopt(result.value).then(fulfilled, rejected); }
        step((generator = generator.apply(thisArg, _arguments || [])).next());
    });
};
var __generator = (this && this.__generator) || function (thisArg, body) {
    var _ = { label: 0, sent: function() { if (t[0] & 1) throw t[1]; return t[1]; }, trys: [], ops: [] }, f, y, t, g = Object.create((typeof Iterator === "function" ? Iterator : Object).prototype);
    return g.next = verb(0), g["throw"] = verb(1), g["return"] = verb(2), typeof Symbol === "function" && (g[Symbol.iterator] = function() { return this; }), g;
    function verb(n) { return function (v) { return step([n, v]); }; }
    function step(op) {
        if (f) throw new TypeError("Generator is already executing.");
        while (g && (g = 0, op[0] && (_ = 0)), _) try {
            if (f = 1, y && (t = op[0] & 2 ? y["return"] : op[0] ? y["throw"] || ((t = y["return"]) && t.call(y), 0) : y.next) && !(t = t.call(y, op[1])).done) return t;
            if (y = 0, t) op = [op[0] & 2, t.value];
            switch (op[0]) {
                case 0: case 1: t = op; break;
                case 4: _.label++; return { value: op[1], done: false };
                case 5: _.label++; y = op[1]; op = [0]; continue;
                case 7: op = _.ops.pop(); _.trys.pop(); continue;
                default:
                    if (!(t = _.trys, t = t.length > 0 && t[t.length - 1]) && (op[0] === 6 || op[0] === 2)) { _ = 0; continue; }
                    if (op[0] === 3 && (!t || (op[1] > t[0] && op[1] < t[3]))) { _.label = op[1]; break; }
                    if (op[0] === 6 && _.label < t[1]) { _.label = t[1]; t = op; break; }
                    if (t && _.label < t[2]) { _.label = t[2]; _.ops.push(op); break; }
                    if (t[2]) _.ops.pop();
                    _.trys.pop(); continue;
            }
            op = body.call(thisArg, _);
        } catch (e) { op = [6, e]; y = 0; } finally { f = t = 0; }
        if (op[0] & 5) throw op[1]; return { value: op[0] ? op[1] : void 0, done: true };
    }
};
var __spreadArray = (this && this.__spreadArray) || function (to, from, pack) {
    if (pack || arguments.length === 2) for (var i = 0, l = from.length, ar; i < l; i++) {
        if (ar || !(i in from)) {
            if (!ar) ar = Array.prototype.slice.call(from, 0, i);
            ar[i] = from[i];
        }
    }
    return to.concat(ar || Array.prototype.slice.call(from));
};
Object.defineProperty(exports, "__esModule", { value: true });
exports.generateWorkContent = generateWorkContent;
var schedule_api_1 = require("@/lib/schedule-api");
function generateWorkContent(options) {
    return __awaiter(this, void 0, void 0, function () {
        var schedules, categories, tags, formatDateRange, getTagName, getWorkTypeCategoryId, getOtherTags, getHospitalName, getStatusSortOrder, getDetailStatusSortOrder, isCompleted, formatStatus, groupedByTag, workContentLines, nextWeekPlansByTag, scheduleIndex, _loop_1, _i, _a, _b, tagName, tagSchedules, hasNextWeekPlans, nextPlanIndex, _c, _d, _e, tagName, hospitalGroups, _loop_2, _f, hospitalGroups_1, group;
        var _this = this;
        var _g, _h;
        return __generator(this, function (_j) {
            switch (_j.label) {
                case 0:
                    schedules = options.schedules, categories = options.categories, tags = options.tags;
                    if (schedules.length === 0)
                        return [2 /*return*/, ""];
                    formatDateRange = function () {
                        var minDate = new Date(Math.min.apply(Math, schedules.map(function (s) { return new Date(s.startTime).getTime(); })));
                        var maxDate = new Date(Math.max.apply(Math, schedules.map(function (s) { return new Date(s.endTime).getTime(); })));
                        var formatMMDD = function (d) {
                            return "".concat(String(d.getMonth() + 1).padStart(2, "0"), "-").concat(String(d.getDate()).padStart(2, "0"));
                        };
                        return "".concat(formatMMDD(minDate), "-").concat(formatMMDD(maxDate));
                    };
                    getTagName = function (schedule) {
                        var tagIds = schedule.tagIds || [];
                        if (tagIds.length === 0)
                            return "其他";
                        var _loop_3 = function (tagId) {
                            var isCategory = !tagId.startsWith("tag-");
                            if (isCategory) {
                                var category = categories.find(function (c) { return c.id === tagId; });
                                if (category)
                                    return { value: category.name };
                            }
                            else {
                                var realTagId_1 = tagId.replace("tag-", "");
                                var tag = tags.find(function (t) { return t.id === realTagId_1; });
                                if (tag)
                                    return { value: tag.name };
                            }
                        };
                        for (var _i = 0, tagIds_1 = tagIds; _i < tagIds_1.length; _i++) {
                            var tagId = tagIds_1[_i];
                            var state_1 = _loop_3(tagId);
                            if (typeof state_1 === "object")
                                return state_1.value;
                        }
                        return "其他";
                    };
                    getWorkTypeCategoryId = function () {
                        var workTypeCategory = categories.find(function (c) { return c.name === "工作类型"; });
                        return workTypeCategory ? workTypeCategory.id : null;
                    };
                    getOtherTags = function (schedule) {
                        var tagIds = schedule.tagIds || [];
                        var otherTags = [];
                        var workTypeCategoryId = getWorkTypeCategoryId();
                        var _loop_4 = function (tagId) {
                            if (tagId.startsWith("tag-")) {
                                var realTagId_2 = tagId.replace("tag-", "");
                                var tag = tags.find(function (t) { return t.id === realTagId_2; });
                                if (tag && tag.categoryId !== workTypeCategoryId) {
                                    otherTags.push(tag.name);
                                }
                            }
                        };
                        for (var _i = 0, tagIds_2 = tagIds; _i < tagIds_2.length; _i++) {
                            var tagId = tagIds_2[_i];
                            _loop_4(tagId);
                        }
                        return otherTags;
                    };
                    getHospitalName = function (schedule) {
                        var _a;
                        var otherTags = getOtherTags(schedule);
                        return (_a = otherTags[0]) !== null && _a !== void 0 ? _a : "";
                    };
                    getStatusSortOrder = function (schedule) {
                        var _a;
                        var statusName = schedule.statusTagId
                            ? ((_a = tags.find(function (t) { return t.id === schedule.statusTagId; })) === null || _a === void 0 ? void 0 : _a.name) || ""
                            : "";
                        if (statusName === "已完成")
                            return 0;
                        if (statusName === "已取消")
                            return 2;
                        return 1;
                    };
                    getDetailStatusSortOrder = function (detail) {
                        var _a;
                        var statusName = detail.statusTagId
                            ? ((_a = tags.find(function (t) { return t.id === detail.statusTagId; })) === null || _a === void 0 ? void 0 : _a.name) || ""
                            : "";
                        if (statusName === "已完成")
                            return 0;
                        if (statusName === "已取消")
                            return 2;
                        return 1;
                    };
                    isCompleted = function (statusName) {
                        return statusName === "已完成";
                    };
                    formatStatus = function (statusName) {
                        return statusName ? " [".concat(statusName === "进行中" ? "进行中,进度65%" : statusName, "]") : "";
                    };
                    groupedByTag = schedules.reduce(function (acc, schedule) {
                        var tagName = getTagName(schedule);
                        if (!acc[tagName]) {
                            acc[tagName] = [];
                        }
                        acc[tagName].push(schedule);
                        return acc;
                    }, {});
                    workContentLines = [];
                    nextWeekPlansByTag = {};
                    scheduleIndex = 0;
                    workContentLines.push("".concat(formatDateRange(), " \u5DE5\u4F5C\u5185\u5BB9\uFF1A"));
                    _loop_1 = function (tagName, tagSchedules) {
                        var sortedSchedules, groupedByHospital, _loop_5, _k, _l, _m, group;
                        return __generator(this, function (_o) {
                            switch (_o.label) {
                                case 0:
                                    sortedSchedules = __spreadArray([], tagSchedules, true).sort(function (a, b) { return getStatusSortOrder(a) - getStatusSortOrder(b); });
                                    workContentLines.push("".concat(tagName, "\uFF1A"));
                                    groupedByHospital = sortedSchedules.reduce(function (acc, schedule) {
                                        var hospitalName = getHospitalName(schedule);
                                        var key = hospitalName || "__other__".concat(schedule.id);
                                        if (!acc[key]) {
                                            acc[key] = {
                                                hospitalName: hospitalName,
                                                schedules: [],
                                            };
                                        }
                                        acc[key].schedules.push(schedule);
                                        return acc;
                                    }, {});
                                    _loop_5 = function (group) {
                                        var hospitalSchedules, hospitalName, hospitalSchedulesWithDetails, firstItem, firstSchedule, title, description, statusName, prefix, details, allDescriptions, mergedDescription, hospitalGroup;
                                        var _p;
                                        return __generator(this, function (_q) {
                                            switch (_q.label) {
                                                case 0:
                                                    hospitalSchedules = group.schedules;
                                                    hospitalName = group.hospitalName;
                                                    return [4 /*yield*/, Promise.all(hospitalSchedules.map(function (s) { return __awaiter(_this, void 0, void 0, function () {
                                                            var _a;
                                                            return __generator(this, function (_b) {
                                                                switch (_b.label) {
                                                                    case 0:
                                                                        _a = {
                                                                            schedule: s
                                                                        };
                                                                        return [4 /*yield*/, (0, schedule_api_1.fetchScheduleDetails)(s.id)];
                                                                    case 1: return [2 /*return*/, (_a.details = (_b.sent()).sort(function (a, b) { return getDetailStatusSortOrder(a) - getDetailStatusSortOrder(b); }),
                                                                            _a)];
                                                                }
                                                            });
                                                        }); }))];
                                                case 1:
                                                    hospitalSchedulesWithDetails = _q.sent();
                                                    if (hospitalSchedulesWithDetails.length === 0) {
                                                        scheduleIndex++;
                                                        return [2 /*return*/, "continue"];
                                                    }
                                                    firstItem = hospitalSchedulesWithDetails[0];
                                                    if (!firstItem) {
                                                        scheduleIndex++;
                                                        return [2 /*return*/, "continue"];
                                                    }
                                                    firstSchedule = firstItem.schedule;
                                                    title = firstSchedule.title || "";
                                                    description = firstSchedule.description || "";
                                                    statusName = firstSchedule.statusTagId
                                                        ? ((_g = tags.find(function (t) { return t.id === firstSchedule.statusTagId; })) === null || _g === void 0 ? void 0 : _g.name) || ""
                                                        : "";
                                                    prefix = hospitalName ? hospitalName + ":" : "";
                                                    if (isCompleted(statusName)) {
                                                        if (hospitalSchedulesWithDetails.length === 1) {
                                                            details = firstItem.details;
                                                            if (details.length > 0) {
                                                                workContentLines.push("    ".concat(scheduleIndex + 1, ". ").concat(prefix).concat(title, ",").concat(description).concat(formatStatus(statusName)));
                                                                details.forEach(function (detail, idx) {
                                                                    var _a;
                                                                    var detailTitle = detail.title || "";
                                                                    var detailDescription = detail.description || "";
                                                                    var detailStatusName = detail.statusTagId
                                                                        ? ((_a = tags.find(function (t) { return t.id === detail.statusTagId; })) === null || _a === void 0 ? void 0 : _a.name) || ""
                                                                        : "";
                                                                    if (isCompleted(detailStatusName)) {
                                                                        if (detailDescription) {
                                                                            workContentLines.push("        (".concat(idx + 1, ") ").concat(detailTitle, ",").concat(detailDescription).concat(formatStatus(detailStatusName)));
                                                                        }
                                                                        else {
                                                                            workContentLines.push("        (".concat(idx + 1, ") ").concat(detailTitle).concat(formatStatus(detailStatusName)));
                                                                        }
                                                                    }
                                                                    else {
                                                                        if (!nextWeekPlansByTag[tagName]) {
                                                                            nextWeekPlansByTag[tagName] = [];
                                                                        }
                                                                        var hospitalGroup = nextWeekPlansByTag[tagName].find(function (g) { return g.hospitalName === hospitalName; });
                                                                        if (!hospitalGroup) {
                                                                            hospitalGroup = { hospitalName: hospitalName, schedules: [] };
                                                                            nextWeekPlansByTag[tagName].push(hospitalGroup);
                                                                        }
                                                                        hospitalGroup.schedules.push({ schedule: firstSchedule, details: [detail] });
                                                                    }
                                                                });
                                                            }
                                                            else {
                                                                workContentLines.push("    ".concat(scheduleIndex + 1, ". ").concat(prefix).concat(title, ",").concat(description).concat(formatStatus(statusName)));
                                                            }
                                                        }
                                                        else {
                                                            allDescriptions = hospitalSchedulesWithDetails.map(function (_a) {
                                                                var _b;
                                                                var schedule = _a.schedule, details = _a.details;
                                                                var t = schedule.title || "";
                                                                var d = schedule.description || "";
                                                                var s = schedule.statusTagId
                                                                    ? ((_b = tags.find(function (tag) { return tag.id === schedule.statusTagId; })) === null || _b === void 0 ? void 0 : _b.name) || ""
                                                                    : "";
                                                                if (details.length > 0) {
                                                                    var detailParts = details.map(function (detail) {
                                                                        var _a;
                                                                        var dt = detail.title || "";
                                                                        var dd = detail.description || "";
                                                                        var ds = detail.statusTagId
                                                                            ? ((_a = tags.find(function (tag) { return tag.id === detail.statusTagId; })) === null || _a === void 0 ? void 0 : _a.name) || ""
                                                                            : "";
                                                                        return dd ? "".concat(dt, ",").concat(dd).concat(formatStatus(ds)) : "".concat(dt).concat(formatStatus(ds));
                                                                    });
                                                                    return d ? "".concat(t, ",").concat(d, ";").concat(detailParts.join(";")).concat(formatStatus(s)) : "".concat(t, ";").concat(detailParts.join(";")).concat(formatStatus(s));
                                                                }
                                                                return d ? "".concat(t, ",").concat(d).concat(formatStatus(s)) : "".concat(t).concat(formatStatus(s));
                                                            });
                                                            mergedDescription = allDescriptions.join(";");
                                                            workContentLines.push("    ".concat(scheduleIndex + 1, ". ").concat(prefix).concat(mergedDescription).concat(formatStatus(statusName)));
                                                            hospitalSchedulesWithDetails.forEach(function (_a, idx) {
                                                                var _b;
                                                                var schedule = _a.schedule, details = _a.details;
                                                                var st = schedule.title || "";
                                                                var sd = schedule.description || "";
                                                                var ss = schedule.statusTagId
                                                                    ? ((_b = tags.find(function (t) { return t.id === schedule.statusTagId; })) === null || _b === void 0 ? void 0 : _b.name) || ""
                                                                    : "";
                                                                if (details.length > 0) {
                                                                    details.forEach(function (detail, detailIdx) {
                                                                        var _a;
                                                                        var dt = detail.title || "";
                                                                        var dd = detail.description || "";
                                                                        var ds = detail.statusTagId
                                                                            ? ((_a = tags.find(function (t) { return t.id === detail.statusTagId; })) === null || _a === void 0 ? void 0 : _a.name) || ""
                                                                            : "";
                                                                        if (isCompleted(ds)) {
                                                                            if (dd) {
                                                                                workContentLines.push("        (".concat(idx + 1, ".").concat(detailIdx + 1, ") ").concat(dt, ",").concat(dd).concat(formatStatus(ds)));
                                                                            }
                                                                            else {
                                                                                workContentLines.push("        (".concat(idx + 1, ".").concat(detailIdx + 1, ") ").concat(dt).concat(formatStatus(ds)));
                                                                            }
                                                                        }
                                                                        else {
                                                                            if (!nextWeekPlansByTag[tagName]) {
                                                                                nextWeekPlansByTag[tagName] = [];
                                                                            }
                                                                            var hospitalGroup = nextWeekPlansByTag[tagName].find(function (g) { return g.hospitalName === hospitalName; });
                                                                            if (!hospitalGroup) {
                                                                                hospitalGroup = { hospitalName: hospitalName, schedules: [] };
                                                                                nextWeekPlansByTag[tagName].push(hospitalGroup);
                                                                            }
                                                                            hospitalGroup.schedules.push({ schedule: schedule, details: [detail] });
                                                                        }
                                                                    });
                                                                }
                                                                else {
                                                                    if (isCompleted(ss)) {
                                                                        if (sd) {
                                                                            workContentLines.push("        (".concat(idx + 1, ") ").concat(st, ",").concat(sd).concat(formatStatus(ss)));
                                                                        }
                                                                        else {
                                                                            workContentLines.push("        (".concat(idx + 1, ") ").concat(st).concat(formatStatus(ss)));
                                                                        }
                                                                    }
                                                                    else {
                                                                        if (!nextWeekPlansByTag[tagName]) {
                                                                            nextWeekPlansByTag[tagName] = [];
                                                                        }
                                                                        var hospitalGroup = nextWeekPlansByTag[tagName].find(function (g) { return g.hospitalName === hospitalName; });
                                                                        if (!hospitalGroup) {
                                                                            hospitalGroup = { hospitalName: hospitalName, schedules: [] };
                                                                            nextWeekPlansByTag[tagName].push(hospitalGroup);
                                                                        }
                                                                        hospitalGroup.schedules.push({ schedule: schedule, details: [] });
                                                                    }
                                                                }
                                                            });
                                                        }
                                                        scheduleIndex++;
                                                    }
                                                    else {
                                                        if (!nextWeekPlansByTag[tagName]) {
                                                            nextWeekPlansByTag[tagName] = [];
                                                        }
                                                        hospitalGroup = nextWeekPlansByTag[tagName].find(function (g) { return g.hospitalName === hospitalName; });
                                                        if (!hospitalGroup) {
                                                            hospitalGroup = { hospitalName: hospitalName, schedules: [] };
                                                            nextWeekPlansByTag[tagName].push(hospitalGroup);
                                                        }
                                                        (_p = hospitalGroup.schedules).push.apply(_p, hospitalSchedulesWithDetails);
                                                    }
                                                    return [2 /*return*/];
                                            }
                                        });
                                    };
                                    _k = 0, _l = Object.entries(groupedByHospital);
                                    _o.label = 1;
                                case 1:
                                    if (!(_k < _l.length)) return [3 /*break*/, 4];
                                    _m = _l[_k], group = _m[1];
                                    return [5 /*yield**/, _loop_5(group)];
                                case 2:
                                    _o.sent();
                                    _o.label = 3;
                                case 3:
                                    _k++;
                                    return [3 /*break*/, 1];
                                case 4: return [2 /*return*/];
                            }
                        });
                    };
                    _i = 0, _a = Object.entries(groupedByTag);
                    _j.label = 1;
                case 1:
                    if (!(_i < _a.length)) return [3 /*break*/, 4];
                    _b = _a[_i], tagName = _b[0], tagSchedules = _b[1];
                    return [5 /*yield**/, _loop_1(tagName, tagSchedules)];
                case 2:
                    _j.sent();
                    _j.label = 3;
                case 3:
                    _i++;
                    return [3 /*break*/, 1];
                case 4:
                    workContentLines.push("");
                    workContentLines.push("下周工作计划：");
                    hasNextWeekPlans = Object.values(nextWeekPlansByTag).some(function (groups) { return groups.length > 0; });
                    if (!hasNextWeekPlans) {
                        workContentLines.push("    1. 现场技术支持");
                        workContentLines.push("    2. ");
                    }
                    else {
                        workContentLines.push("    1. 现场技术支持");
                        nextPlanIndex = 2;
                        for (_c = 0, _d = Object.entries(nextWeekPlansByTag); _c < _d.length; _c++) {
                            _e = _d[_c], tagName = _e[0], hospitalGroups = _e[1];
                            if (hospitalGroups.length === 0)
                                continue;
                            workContentLines.push("".concat(tagName, "\uFF1A"));
                            _loop_2 = function (group) {
                                var hospitalName = group.hospitalName, schedules_1 = group.schedules;
                                if (schedules_1.length === 0)
                                    return "continue";
                                var prefix = hospitalName ? hospitalName + ":" : "";
                                var firstItem = schedules_1[0];
                                if (!firstItem)
                                    return "continue";
                                var firstSchedule = firstItem.schedule;
                                var firstTitle = firstSchedule.title || "";
                                var firstDesc = firstSchedule.description || "";
                                var firstStatus = firstSchedule.statusTagId
                                    ? ((_h = tags.find(function (t) { return t.id === firstSchedule.statusTagId; })) === null || _h === void 0 ? void 0 : _h.name) || ""
                                    : "";
                                if (schedules_1.length === 1) {
                                    var details = firstItem.details;
                                    if (details.length > 0) {
                                        workContentLines.push("  ".concat(nextPlanIndex, ". ").concat(prefix).concat(firstTitle, ",").concat(firstDesc).concat(formatStatus(firstStatus)));
                                        details.forEach(function (detail, idx) {
                                            var _a;
                                            var dt = detail.title || "";
                                            var dd = detail.description || "";
                                            var ds = detail.statusTagId
                                                ? ((_a = tags.find(function (t) { return t.id === detail.statusTagId; })) === null || _a === void 0 ? void 0 : _a.name) || ""
                                                : "";
                                            if (dd) {
                                                workContentLines.push("      (".concat(idx + 1, ") ").concat(dt, ",").concat(dd).concat(formatStatus(ds)));
                                            }
                                            else {
                                                workContentLines.push("      (".concat(idx + 1, ") ").concat(dt).concat(formatStatus(ds)));
                                            }
                                        });
                                    }
                                    else {
                                        workContentLines.push("  ".concat(nextPlanIndex, ". ").concat(prefix).concat(firstTitle, ",").concat(firstDesc).concat(formatStatus(firstStatus)));
                                    }
                                }
                                else {
                                    var allDescs = schedules_1.map(function (_a) {
                                        var _b;
                                        var schedule = _a.schedule, details = _a.details;
                                        var t = schedule.title || "";
                                        var d = schedule.description || "";
                                        var s = schedule.statusTagId
                                            ? ((_b = tags.find(function (tag) { return tag.id === schedule.statusTagId; })) === null || _b === void 0 ? void 0 : _b.name) || ""
                                            : "";
                                        if (details.length > 0) {
                                            var detailParts = details.map(function (detail) {
                                                var _a;
                                                var dt = detail.title || "";
                                                var dd = detail.description || "";
                                                var ds = detail.statusTagId
                                                    ? ((_a = tags.find(function (tag) { return tag.id === detail.statusTagId; })) === null || _a === void 0 ? void 0 : _a.name) || ""
                                                    : "";
                                                return dd ? "".concat(dt, ",").concat(dd).concat(formatStatus(ds)) : "".concat(dt).concat(formatStatus(ds));
                                            });
                                            return d ? "".concat(t, ",").concat(d, ";").concat(detailParts.join(";")).concat(formatStatus(s)) : "".concat(t, ";").concat(detailParts.join(";")).concat(formatStatus(s));
                                        }
                                        return d ? "".concat(t, ",").concat(d).concat(formatStatus(s)) : "".concat(t).concat(formatStatus(s));
                                    });
                                    var mergedDesc = allDescs.join(";");
                                    workContentLines.push("  ".concat(nextPlanIndex, ". ").concat(prefix).concat(mergedDesc).concat(formatStatus(firstStatus)));
                                    schedules_1.forEach(function (_a, idx) {
                                        var _b;
                                        var schedule = _a.schedule, details = _a.details;
                                        var st = schedule.title || "";
                                        var sd = schedule.description || "";
                                        var ss = schedule.statusTagId
                                            ? ((_b = tags.find(function (t) { return t.id === schedule.statusTagId; })) === null || _b === void 0 ? void 0 : _b.name) || ""
                                            : "";
                                        if (details.length > 0) {
                                            details.forEach(function (detail, detailIdx) {
                                                var _a;
                                                var dt = detail.title || "";
                                                var dd = detail.description || "";
                                                var ds = detail.statusTagId
                                                    ? ((_a = tags.find(function (t) { return t.id === detail.statusTagId; })) === null || _a === void 0 ? void 0 : _a.name) || ""
                                                    : "";
                                                if (dd) {
                                                    workContentLines.push("      (".concat(idx + 1, ".").concat(detailIdx + 1, ") ").concat(dt, ",").concat(dd).concat(formatStatus(ds)));
                                                }
                                                else {
                                                    workContentLines.push("      (".concat(idx + 1, ".").concat(detailIdx + 1, ") ").concat(dt).concat(formatStatus(ds)));
                                                }
                                            });
                                        }
                                        else {
                                            if (sd) {
                                                workContentLines.push("      (".concat(idx + 1, ") ").concat(st, ",").concat(sd).concat(formatStatus(ss)));
                                            }
                                            else {
                                                workContentLines.push("      (".concat(idx + 1, ") ").concat(st).concat(formatStatus(ss)));
                                            }
                                        }
                                    });
                                }
                                nextPlanIndex++;
                            };
                            for (_f = 0, hospitalGroups_1 = hospitalGroups; _f < hospitalGroups_1.length; _f++) {
                                group = hospitalGroups_1[_f];
                                _loop_2(group);
                            }
                        }
                        return [2 /*return*/, workContentLines.join("\n")];
                    }
                    return [2 /*return*/];
            }
        });
    });
}
