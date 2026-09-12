/**
 * Workaround for https://github.com/vercel/next.js/issues/86060
 * Next 16.3.0 Turbopack dev RSC instrumentation calls
 * performance.measure(name, { start, end }) where end can be negative.
 * Patch in dev only to swallow the TypeError.
 */
if (typeof window !== "undefined" && typeof window.performance?.measure === "function") {
  const originalMeasure = window.performance.measure.bind(window.performance);
  window.performance.measure = function () {
    try {
      return originalMeasure.apply(window.performance, arguments);
    } catch (e) {
      return undefined;
    }
  };
}
