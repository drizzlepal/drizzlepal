import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";

import { StepScrollButtons } from "@/components/step-scroll-buttons";

function setDocumentScroll({
  scrollY,
  scrollHeight,
  innerHeight,
}: {
  scrollY: number;
  scrollHeight: number;
  innerHeight: number;
}) {
  Object.defineProperty(window, "innerHeight", {
    configurable: true,
    value: innerHeight,
  });
  Object.defineProperty(window, "scrollY", {
    configurable: true,
    value: scrollY,
  });
  Object.defineProperty(document.documentElement, "scrollHeight", {
    configurable: true,
    value: scrollHeight,
  });
}

describe("StepScrollButtons", () => {
  const scrollTo = vi.fn();

  beforeEach(() => {
    scrollTo.mockReset();
    Object.defineProperty(window, "scrollTo", {
      configurable: true,
      writable: true,
      value: scrollTo,
    });
    setDocumentScroll({ scrollY: 0, scrollHeight: 3000, innerHeight: 1000 });
  });

  it("在页首隐藏上按钮、显示下按钮，在页尾相反", () => {
    render(<StepScrollButtons />);

    expect(screen.queryByLabelText(/向上滚动一屏/)).not.toBeInTheDocument();
    expect(screen.getByLabelText(/向下滚动一屏/)).toBeInTheDocument();

    setDocumentScroll({ scrollY: 2000, scrollHeight: 3000, innerHeight: 1000 });
    fireEvent.scroll(window);

    expect(screen.getByLabelText(/向上滚动一屏/)).toBeInTheDocument();
    expect(screen.queryByLabelText(/向下滚动一屏/)).not.toBeInTheDocument();
  });

  it("内容不足一屏时两个按钮都不显示", () => {
    setDocumentScroll({ scrollY: 0, scrollHeight: 600, innerHeight: 1000 });
    render(<StepScrollButtons />);

    expect(screen.queryByLabelText(/向上滚动一屏/)).not.toBeInTheDocument();
    expect(screen.queryByLabelText(/向下滚动一屏/)).not.toBeInTheDocument();
  });

  it("单击向下滚动约 80% 视口高度", async () => {
    render(<StepScrollButtons />);

    fireEvent.click(screen.getByLabelText(/向下滚动一屏/), { detail: 1 });

    await waitFor(() =>
      expect(scrollTo).toHaveBeenCalledWith({ top: 800, behavior: "smooth" }),
    );
  });

  it("双击向下直达页尾，双击向上回到页首", () => {
    render(<StepScrollButtons />);
    const down = screen.getByLabelText(/向下滚动一屏/);
    fireEvent.click(down, { detail: 1 });
    fireEvent.click(down, { detail: 2 });

    expect(scrollTo).toHaveBeenLastCalledWith({
      top: 2000,
      behavior: "smooth",
    });

    setDocumentScroll({ scrollY: 2000, scrollHeight: 3000, innerHeight: 1000 });
    fireEvent.scroll(window);
    const up = screen.getByLabelText(/向上滚动一屏/);
    fireEvent.click(up, { detail: 1 });
    fireEvent.click(up, { detail: 2 });

    expect(scrollTo).toHaveBeenLastCalledWith({ top: 0, behavior: "smooth" });
  });

  it("在内部滚动容器中按容器高度步进", () => {
    render(
      <div>
        <div data-testid="scroller" style={{ overflowY: "auto" }}>
          <div style={{ height: 2000 }}>
            <StepScrollButtons />
          </div>
        </div>
      </div>,
    );
    const scroller = screen.getByTestId("scroller");
    Object.defineProperty(scroller, "clientHeight", {
      configurable: true,
      value: 500,
    });
    Object.defineProperty(scroller, "scrollHeight", {
      configurable: true,
      value: 2500,
    });
    Object.defineProperty(scroller, "scrollTop", {
      configurable: true,
      writable: true,
      value: 100,
    });
    const scrollToContainer = vi.fn();
    scroller.scrollTo = scrollToContainer;

    fireEvent.scroll(scroller);
    const up = screen.getByLabelText(/向上滚动一屏/);
    fireEvent.click(up, { detail: 2 });

    expect(scrollToContainer).toHaveBeenLastCalledWith({
      top: 0,
      behavior: "smooth",
    });
  });
});
