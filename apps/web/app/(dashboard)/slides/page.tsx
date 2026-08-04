'use client';

import dynamic from 'next/dynamic';
import { parseSlides, getDefaultSlides } from '@workspace/ui/lib/markdown-parser';

const SlideDeck = dynamic(
  () => import('@workspace/ui/components/slide-deck').then((mod) => mod.SlideDeck),
  { 
    ssr: false,
    loading: () => (
      <div className="w-full h-screen flex items-center justify-center bg-black text-white">
        <div className="text-xl">Loading slides...</div>
      </div>
    ),
  }
);

export default function SlidesPage() {
  const markdown = getDefaultSlides();
  const { slides } = parseSlides(markdown);

  return (
    <div className="fixed inset-0">
      <SlideDeck slides={slides} theme="black" transition="slide" />
    </div>
  );
}
