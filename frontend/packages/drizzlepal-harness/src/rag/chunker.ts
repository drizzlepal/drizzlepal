/**
 * 文本分块（RAG 第一步）。
 * Markdown 优先按标题（# ~ ######）切块；超长段落再按段落滑窗细分；
 * 纯文本无标题时直接按段落滑窗。每块携带来源与行号，便于引用溯源。
 */
export interface Chunk {
  id: string
  /** 块文本 */
  text: string
  /** 来源标识（文件路径等） */
  source: string
  /** 起始行（1-based） */
  startLine: number
  /** 结束行（1-based，含） */
  endLine: number
}

export interface ChunkerOptions {
  /** 单块目标最大字符数，默认 1200 */
  maxChars?: number
  /** 块间重叠字符数（滑窗），默认 150 */
  overlapChars?: number
}

/** 标题行正则（# ~ ######） */
const HEADING_RE = /^(#{1,6})\s+/

/**
 * 按滑窗切分长文本段：以段落为单位聚合，超预算时开新块并携带重叠段。
 */
function slidingWindow(lines: string[], source: string, startOffset: number, maxChars: number, overlapChars: number): Chunk[] {
  if (lines.length === 0) return []
  const chunks: Chunk[] = []
  let buf: string[] = []
  let bufStart = 0
  let bufLen = 0
  let idx = 0
  let seq = 0

  const flush = () => {
    if (buf.length === 0) return
    seq += 1
    chunks.push({
      id: `${source}:L${startOffset + bufStart + 1}:${seq}`,
      text: buf.join("\n"),
      source,
      startLine: startOffset + bufStart + 1,
      endLine: startOffset + idx,
    })
    // 携带重叠：保留尾部若干行（约 overlapChars）
    const kept: string[] = []
    let keptLen = 0
    for (let i = buf.length - 1; i >= 0; i -= 1) {
      const line = buf[i] ?? ""
      keptLen += line.length + 1
      if (keptLen > overlapChars && kept.length > 0) break
      kept.unshift(line)
    }
    buf = kept
    bufStart = idx - kept.length
    bufLen = kept.reduce((s, l) => s + l.length + 1, 0)
  }

  while (idx < lines.length) {
    const line = lines[idx] ?? ""
    const lineLen = line.length + 1
    if (bufLen + lineLen > maxChars && buf.length > 0) {
      flush()
    }
    buf.push(line)
    bufLen += lineLen
    idx += 1
  }
  flush()
  return chunks
}

/** 对整个文本分块（markdown-aware） */
export function chunkText(text: string, source: string, opts: ChunkerOptions = {}): Chunk[] {
  const maxChars = opts.maxChars ?? 1200
  const overlapChars = opts.overlapChars ?? 150
  const lines = text.split(/\r?\n/)

  // 按标题切 section（标题行归 section）
  const sections: Array<{ start: number; lines: string[] }> = []
  let current: { start: number; lines: string[] } = { start: 0, lines: [] }
  for (let i = 0; i < lines.length; i += 1) {
    const line = lines[i] ?? ""
    if (HEADING_RE.test(line)) {
      if (current.lines.length > 0) sections.push(current)
      current = { start: i, lines: [line] }
    } else {
      current.lines.push(line)
    }
  }
  if (current.lines.length > 0) sections.push(current)

  const chunks: Chunk[] = []
  for (const section of sections) {
    const sectionText = section.lines.join("\n")
    if (sectionText.length <= maxChars) {
      chunks.push({
        id: `${source}:L${section.start + 1}`,
        text: sectionText,
        source,
        startLine: section.start + 1,
        endLine: section.start + section.lines.length,
      })
    } else {
      chunks.push(...slidingWindow(section.lines, source, section.start, maxChars, overlapChars))
    }
  }
  return chunks
}
