import { Card } from "@workspace/ui/components/card";

export default function ChatPage() {
  return (
    <div className="flex h-full items-center justify-center p-6">
      <Card className="max-w-md p-6 text-center">
        <h1 className="text-lg font-semibold">对话功能即将上线</h1>
        <p className="mt-2 text-sm text-muted-foreground">
          后端尚未提供对话接口，敬请期待。
        </p>
      </Card>
    </div>
  );
}
