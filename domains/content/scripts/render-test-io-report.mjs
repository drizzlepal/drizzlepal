#!/usr/bin/env node
/**
 * 渲染器：读取 surefire XML + test-io.json，为每个测试类生成带「输入/输出」的独立 HTML 报告。
 *
 * 用法:
 *   node scripts/render-test-io-report.mjs [模块目录] [报告目录]
 *   默认: node scripts/render-test-io-report.mjs domains/auth/infrastructure doc/test-report
 *
 * 数据源:
 *   <模块>/target/surefire-reports/TEST-*.xml    —— 测试类汇总 + 每个 testcase 的状态/耗时/失败信息
 *   <模块>/target/test-io/test-io.json           —— TestIoExtension 记录的输入输出（JSON Lines，可缺失）
 *
 * 输出: <项目根>/doc/test-report/<模块路径>/<简单类名>.html（自包含 HTML，无外部资源依赖）
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const rootDir = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const moduleDir = path.resolve(rootDir, process.argv[2] || "domains/auth/infrastructure");
const reportBaseDir = path.resolve(rootDir, process.argv[3] || "doc/test-report");
const moduleRelativePath = path.relative(rootDir, moduleDir);
const reportDir = path.join(reportBaseDir, moduleRelativePath);

const xmlDir = path.join(moduleDir, "target", "surefire-reports");
const ioFile = path.join(moduleDir, "target", "test-io", "test-io.json");

const ESCAPE = (s) =>
  String(s ?? "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");

function parseAttr(attrs, name) {
  const m = String(attrs).match(new RegExp(`\\b${name}="([^"]*)"`));
  return m ? m[1] : "";
}

function readIoRecords() {
  if (!fs.existsSync(ioFile)) {
    return [];
  }
  const records = [];
  for (const line of fs.readFileSync(ioFile, "utf-8").split(/\r?\n/)) {
    if (line.trim()) {
      try {
        records.push(JSON.parse(line));
      } catch {
        // 忽略单行解析失败
      }
    }
  }
  const byClass = new Map();
  for (const r of records) {
    const list = byClass.get(r.class) || [];
    list.push(r);
    byClass.set(r.class, list);
  }
  for (const list of byClass.values()) {
    const seen = new Map();
    for (const r of list) {
      seen.set(`${r.method}\u0000${r.displayName}`, r);
    }
    byClass.set(list[0].class, [...seen.values()]);
  }
  return byClass;
}

function findIoRecord(byClass, className, testcaseName) {
  const list = byClass.get(className) || [];
  if (!list.length) {
    return null;
  }
  return (
    list.find((r) => r.displayName === testcaseName) ||
    list.find((r) => r.method === testcaseName) ||
    list.find((r) => r.method && testcaseName.startsWith(r.method + "(")) ||
    null
  );
}

function renderKv(map) {
  const entries = Object.entries(map || {});
  if (!entries.length) {
    return '<span class="muted">—</span>';
  }
  return entries
    .map(([k, v]) => `<div class="kv"><span class="k">${ESCAPE(k)}</span><span class="v">${ESCAPE(v)}</span></div>`)
    .join("");
}

function renderParams(params) {
  if (!params || !params.length) {
    return '<span class="muted">—</span>';
  }
  return `<code>${ESCAPE(params.join(", "))}</code>`;
}

function successRate(testsuite) {
  const total = Number(testsuite.tests);
  if (!total) {
    return "—";
  }
  const failed = Number(testsuite.errors) + Number(testsuite.failures);
  return `${((total - failed) / total * 100).toFixed(1)}%`;
}

function renderReport(simpleName, fqcn, testsuite, testcases, byClass) {
  const rows = testcases
    .map((tc, i) => {
      const rec = findIoRecord(byClass, fqcn, tc.name);
      const failed = tc.status === "FAILED";
      return `<tr class="${failed ? "row-fail" : ""}">
<td class="num">${i + 1}</td>
<td><code class="tc-name">${ESCAPE(tc.name)}</code></td>
<td>${renderParams(rec ? rec.parameters : null)}</td>
<td>${renderKv(rec ? rec.inputs : null)}</td>
<td>${renderKv(rec ? rec.outputs : null)}</td>
<td class="status ${failed ? "fail" : "pass"}">${failed ? "FAILED" : "PASSED"}</td>
<td class="num">${tc.time}</td>
<td class="err">${tc.error ? `<pre>${ESCAPE(tc.error)}</pre>` : ""}</td>
</tr>`;
    })
    .join("\n");

  const summary = [
    ["Tests", testsuite.tests],
    ["Errors", testsuite.errors],
    ["Failures", testsuite.failures],
    ["Skipped", testsuite.skipped],
    ["Success Rate", successRate(testsuite)],
    ["Time", `${testsuite.time} s`],
  ]
    .map(([k, v]) => `<div class="stat"><span class="label">${k}</span><span class="value">${ESCAPE(v)}</span></div>`)
    .join("");

  return `<!DOCTYPE html>
<html lang="zh">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>${ESCAPE(simpleName)} 测试报告</title>
<style>
body{font-family:-apple-system,"Segoe UI",Roboto,"PingFang SC","Microsoft YaHei",sans-serif;margin:24px;color:#24292f}
h1{font-size:20px;margin:0 0 4px}
h2{font-size:16px;color:#57606a;font-weight:400;margin:0 0 16px}
.stats{display:flex;gap:24px;flex-wrap:wrap;background:#f6f8fa;border:1px solid #d0d7de;border-radius:6px;padding:12px 16px;margin-bottom:20px}
.stat .label{color:#57606a;margin-right:6px;font-size:12px}
.stat .value{font-weight:600}
table{border-collapse:collapse;width:100%;font-size:13px}
th,td{border:1px solid #d0d7de;padding:6px 10px;text-align:left;vertical-align:top}
th{background:#f6f8fa;font-weight:600;white-space:nowrap}
td.num{text-align:center;white-space:nowrap}
.row-fail{background:#fff5f5}
.status{font-weight:600;white-space:nowrap}
.status.pass{color:#1a7f37}
.status.fail{color:#cf222e}
.kv{display:flex;gap:6px;margin:2px 0}
.kv .k{color:#57606a;font-size:12px;white-space:nowrap}
.kv .v{word-break:break-all}
.muted{color:#8c959f}
.tc-name{word-break:break-all}
pre{white-space:pre-wrap;word-break:break-all;margin:0;font-size:12px;color:#cf222e}
code{background:#f6f8fa;padding:1px 4px;border-radius:4px;font-size:12px}
</style>
</head>
<body>
<h1>${ESCAPE(simpleName)} 测试报告</h1>
<h2>${ESCAPE(fqcn)}</h2>
<div class="stats">${summary}</div>
<table>
<tr><th>#</th><th>用例</th><th>参数</th><th>输入</th><th>输出</th><th>状态</th><th>耗时(s)</th><th>失败信息</th></tr>
${rows}
</table>
</body>
</html>
`;
}

function main() {
  if (!fs.existsSync(xmlDir)) {
    console.error(`未找到 surefire XML 目录: ${xmlDir}（请先运行测试）`);
    process.exit(1);
  }
  const xmlFiles = fs.readdirSync(xmlDir).filter((f) => f.startsWith("TEST-") && f.endsWith(".xml"));
  if (!xmlFiles.length) {
    console.error(`目录下没有 TEST-*.xml: ${xmlDir}`);
    process.exit(1);
  }
  const byClass = readIoRecords();
  fs.mkdirSync(reportDir, { recursive: true });

  for (const xmlFile of xmlFiles.sort()) {
    const content = fs.readFileSync(path.join(xmlDir, xmlFile), "utf-8");
    const suiteMatch = content.match(/<testsuite\b([^>]*)>/);
    if (!suiteMatch) {
      continue;
    }
    const suiteAttrs = suiteMatch[1];
    const fqcn = parseAttr(suiteAttrs, "name");
    const testsuite = {
      name: fqcn,
      time: parseAttr(suiteAttrs, "time"),
      tests: parseAttr(suiteAttrs, "tests"),
      errors: parseAttr(suiteAttrs, "errors"),
      skipped: parseAttr(suiteAttrs, "skipped"),
      failures: parseAttr(suiteAttrs, "failures"),
    };
    const testcases = [];
    const tcRe = /<testcase\b([^>]*)(?:\/>|>(.*?)<\/testcase>)/gs;
    let tcMatch;
    while ((tcMatch = tcRe.exec(content)) !== null) {
      const name = parseAttr(tcMatch[1], "name");
      const time = parseAttr(tcMatch[1], "time");
      const inner = tcMatch[2] || "";
      const failMatch = inner.match(/<(failure|error)\b[^>]*message="([^"]*)"/);
      testcases.push({
        name,
        time,
        status: failMatch ? "FAILED" : "PASSED",
        error: failMatch ? failMatch[2] : "",
      });
    }
    const simpleName = fqcn.substring(fqcn.lastIndexOf(".") + 1);
    const outFile = path.join(reportDir, `${simpleName}.html`);
    fs.writeFileSync(outFile, renderReport(simpleName, fqcn, testsuite, testcases, byClass), "utf-8");
    console.log(`生成: ${outFile}（${testcases.length} 个用例）`);
  }
}

main();
