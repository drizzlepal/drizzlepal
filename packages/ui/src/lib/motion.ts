import { animate } from "animejs"

export function motionAllowed() {
  if (typeof window === "undefined") return false
  return !window.matchMedia("(prefers-reduced-motion: reduce)").matches
}

export function animateIfAllowed(
  target: Parameters<typeof animate>[0] | null | undefined,
  parameters: Parameters<typeof animate>[1]
) {
  if (!target || !motionAllowed()) return null
  return animate(target, parameters)
}

export function stopAnimation(animation: ReturnType<typeof animate> | null | undefined) {
  if (!animation) return
  animation.pause()
  animation.revert()
}
