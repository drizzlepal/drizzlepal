import { describe, expect, it, vi, beforeEach } from "vitest";
import { render, screen, fireEvent } from "@testing-library/react";

vi.mock("@/lib/client/apis/message-api", () => ({
  markMessageRead: vi.fn(),
  markAllMessagesRead: vi.fn(),
}));

import { markMessageRead, markAllMessagesRead } from "@/lib/client/apis/message-api";
import { MessageList } from "@/components/message-list";

const baseMessage = (overrides: Partial<{
  id: string;
  readStatus: boolean;
  content: string;
  type: string;
  relatedId: string | null;
}>) => ({
  id: "1",
  receiverId: "1",
  senderId: "2",
  content: "您有一条新的系统通知",
  type: "SYSTEM",
  readStatus: false,
  relatedId: null,
  createdAt: "2026-10-22T10:15:30",
  ...overrides,
});

const mockedMarkMessageRead = markMessageRead as ReturnType<typeof vi.fn>;
const mockedMarkAllMessagesRead = markAllMessagesRead as ReturnType<
  typeof vi.fn
>;

beforeEach(() => {
  vi.resetAllMocks();
});

function renderMessages(messages: any[]) {
  return render(
    <MessageList
      initialMessages={messages}
      initialTotal={messages.length}
      initialPage={1}
      initialSize={20}
    />,
  );
}

describe("MessageList", () => {
  it("renders messages with unread badge and mark-as-read button", () => {
    const messages = [baseMessage({ id: "1", readStatus: false, content: "新消息 A" })];
    renderMessages(messages);

    expect(screen.getByText("新消息 A")).toBeInTheDocument();
    expect(screen.getAllByText("未读")).toHaveLength(2);
    expect(screen.getByRole("button", { name: /标已读/ })).toBeInTheDocument();
    expect(screen.getByText("站内消息")).toBeInTheDocument();
    expect(screen.getByText(/未读 1 条/)).toBeInTheDocument();
  });

  it("marks a single message as read and replaces the list item", async () => {
    const updated = { ...baseMessage({ id: "1" }), readStatus: true };
    mockedMarkMessageRead.mockResolvedValue(updated);

    const messages = [baseMessage({ id: "1", readStatus: false, content: "新消息 A" })];
    renderMessages(messages);

    fireEvent.click(screen.getByRole("button", { name: /标已读/ }));

    await expect(mockedMarkMessageRead).toHaveBeenCalledWith("1");
    await waitForElement(() =>
      expect(screen.getByText("已读")).toBeInTheDocument(),
    );
    expect(screen.queryByText(/标已读/)).not.toBeInTheDocument();
  });

  it("marks all messages as read", async () => {
    mockedMarkAllMessagesRead.mockResolvedValue({ success: true, processedCount: 2 });

    const messages = [
      baseMessage({ id: "1", readStatus: false, content: "未读 A" }),
      baseMessage({ id: "2", readStatus: false, content: "未读 B" }),
    ];
    renderMessages(messages);

    fireEvent.click(screen.getByRole("button", { name: /标全部已读/ }));

    await expect(mockedMarkAllMessagesRead).toHaveBeenCalled();
    await waitForElement(() => {
      expect(screen.getAllByText("已读")).toHaveLength(3);
    });
  });

  it("filters by unread tab", () => {
    const messages = [
      baseMessage({ id: "1", readStatus: false, content: "未读 A" }),
      baseMessage({ id: "2", readStatus: true, content: "已读 B" }),
    ];
    renderMessages(messages);

    fireEvent.click(screen.getByRole("button", { name: /未读/ }));

    expect(screen.getByText("未读 A")).toBeInTheDocument();
    expect(screen.queryByText("已读 B")).not.toBeInTheDocument();
  });
});

async function waitForElement(fn: () => void) {
  for (let i = 0; i < 50; i++) {
    try {
      fn();
      return;
    } catch {
      await new Promise((r) => setTimeout(r, 50));
    }
  }
  fn();
}
