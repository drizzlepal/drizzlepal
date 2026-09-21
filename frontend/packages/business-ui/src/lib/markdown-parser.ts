/**
 * Slide Markdown Parser
 * Parses Markdown content separated by "---" into individual slides
 * Supports YAML front matter for layout declarations
 */

export type SlideLayout = 
  | 'title' 
  | 'two-column' 
  | 'image-left' 
  | 'image-right' 
  | 'center' 
  | 'list';

export interface SlideData {
  index: number;
  layout: SlideLayout;
  content: string;
  image?: string;
  title?: string;
  metadata: Record<string, string>;
}

export interface ParsedSlides {
  slides: SlideData[];
  globalTheme?: string;
}

/**
 * Parse YAML front matter from slide content
 */
function parseFrontMatter(content: string): { metadata: Record<string, string>; body: string } {
  const metadata: Record<string, string> = {};
  let body = content;

  // Check if content starts with ---
  if (content.trim().startsWith('---')) {
    const endIndex = content.indexOf('---', 3);
    if (endIndex !== -1) {
      const frontMatter = content.slice(3, endIndex).trim();
      body = content.slice(endIndex + 3).trim();

      // Parse YAML-like key-value pairs
      const lines = frontMatter.split('\n');
      for (const line of lines) {
        const colonIndex = line.indexOf(':');
        if (colonIndex !== -1) {
          const key = line.slice(0, colonIndex).trim().toLowerCase();
          const value = line.slice(colonIndex + 1).trim();
          if (key && value) {
            metadata[key] = value;
          }
        }
      }
    }
  }

  return { metadata, body };
}

/**
 * Extract title from slide content (first heading)
 */
function extractTitle(content: string): string | undefined {
  const match = content.match(/^#\s+(.+)$/m);
  return match?.[1]?.trim();
}

/**
 * Parse a single slide content
 */
function parseSlideContent(index: number, content: string): SlideData {
  const { metadata, body } = parseFrontMatter(content);
  
  const layout = (metadata.layout as SlideLayout) || 'center';
  const image = metadata.image;

  return {
    index,
    layout,
    content: body,
    image,
    title: extractTitle(body),
    metadata,
  };
}

/**
 * Parse markdown content into slides
 * Uses "---" as slide delimiter
 */
export function parseSlides(markdown: string): ParsedSlides {
  if (!markdown || !markdown.trim()) {
    return { slides: [] };
  }

  // Split by --- delimiter (but not --- in code blocks)
  const slideContents: string[] = [];
  let currentSlide = '';
  const lines = markdown.split('\n');
  let inCodeBlock = false;

  for (const line of lines) {
    // Track code blocks
    if (line.trim().startsWith('```')) {
      inCodeBlock = !inCodeBlock;
    }

    // Check for delimiter (only outside code blocks)
    if (line.trim() === '---' && !inCodeBlock) {
      if (currentSlide.trim()) {
        slideContents.push(currentSlide.trim());
      }
      currentSlide = '';
    } else {
      currentSlide += line + '\n';
    }
  }

  // Add last slide
  if (currentSlide.trim()) {
    slideContents.push(currentSlide.trim());
  }

  // If no delimiter found, treat entire content as one slide
  if (slideContents.length === 0 && markdown.trim()) {
    slideContents.push(markdown.trim());
  }

  const slides = slideContents.map((content, index) => 
    parseSlideContent(index, content)
  );

  return { slides };
}

/**
 * Get default slide content for testing
 */
export function getDefaultSlides(): string {
  return `---
layout: title
theme: dark
---

# Welcome to Slide Deck

A powerful presentation tool

---

layout: two-column

## Features

- Rich layouts
- Beautiful animations
- Code highlighting
- And more...

## Getting Started

Just write Markdown

---

layout: image-left
image: /api/placeholder/400/300

# Image Left Layout

Content on the right side

---

layout: image-right
image: /api/placeholder/400/300

# Image Right Layout

Content on the left side

---

layout: center

# Center Layout

All content centered

---

layout: list

# Key Points

- First important point
- Second important point
- Third important point

---

\`\`\`javascript
// Code highlighting example
function greet(name) {
  return \`Hello, \${name}!\`;
}

console.log(greet('World'));
\`\`\`
`;
}
