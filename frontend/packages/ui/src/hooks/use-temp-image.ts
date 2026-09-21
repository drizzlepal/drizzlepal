"use client";

import { useCallback, useRef } from "react";

export interface TempImage {
  id: string;
  file: File;
  objectUrl: string;
}

export function useTempImage() {
  const imagesRef = useRef<Map<string, TempImage>>(new Map());

  const addTempImage = useCallback((file: File): TempImage => {
    const id = `${Date.now()}-${Math.random().toString(36).substr(2, 9)}`;
    const objectUrl = URL.createObjectURL(file);
    const tempImage: TempImage = { id, file, objectUrl };
    imagesRef.current.set(id, tempImage);
    return tempImage;
  }, []);

  const getTempImage = useCallback((id: string): TempImage | undefined => {
    return imagesRef.current.get(id);
  }, []);

  const removeTempImage = useCallback((id: string) => {
    const image = imagesRef.current.get(id);
    if (image) {
      URL.revokeObjectURL(image.objectUrl);
      imagesRef.current.delete(id);
    }
  }, []);

  const clearAllTempImages = useCallback(() => {
    imagesRef.current.forEach((image) => {
      URL.revokeObjectURL(image.objectUrl);
    });
    imagesRef.current.clear();
  }, []);

  const replaceTempUrlsWithFinal = useCallback((content: string): string => {
    let result = content;
    imagesRef.current.forEach((image, id) => {
      result = result.replace(`![${id}]()`, `![${image.file.name}]()`);
    });
    return result;
  }, []);

  return {
    addTempImage,
    getTempImage,
    removeTempImage,
    clearAllTempImages,
    replaceTempUrlsWithFinal,
  };
}
