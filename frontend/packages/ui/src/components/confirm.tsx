"use client";

import * as React from "react";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Button } from "@workspace/ui/components/button";

export interface ConfirmProps extends Omit<
  React.HTMLAttributes<HTMLDivElement>,
  "open" | "onOpenChange" | "title" | "description"
> {
  /**
   * Whether the dialog is open
   */
  open?: boolean;
  /**
   * Callback when open state changes
   */
  onOpenChange?: (open: boolean) => void;
  /**
   * Dialog title
   */
  title?: React.ReactNode;
  /**
   * Dialog description/content
   */
  description?: React.ReactNode;
  /**
   * Confirm button text (default: "确认")
   */
  confirmText?: string;
  /**
   * Cancel button text (default: "取消")
   */
  cancelText?: string;
  /**
   * Confirm button variant (default: "default")
   */
  confirmVariant?:
    | "default"
    | "destructive"
    | "outline"
    | "secondary"
    | "ghost"
    | "link";
  /**
   * Callback when confirm is clicked
   */
  onConfirm?: () => void;
  /**
   * Callback when cancel is clicked
   */
  onCancel?: () => void;
  /**
   * Disable confirm button
   */
  confirmDisabled?: boolean;
  /**
   * Show cancel button (default: true)
   */
  showCancel?: boolean;
  /**
   * Show close button (default: false)
   */
  showCloseButton?: boolean;
}

/**
 * Confirm dialog component for confirmation actions
 *
 * @example
 * ```tsx
 * const [open, setOpen] = useState(false);
 *
 * <Confirm
 *   open={open}
 *   onOpenChange={setOpen}
 *   title="确认删除"
 *   description="确定要删除这项内容吗？此操作无法撤销。"
 *   onConfirm={() => {
 *     // handle confirm
 *     setOpen(false);
 *   }}
 * />
 * ```
 */
export function Confirm({
  className,
  open,
  onOpenChange,
  title,
  description,
  confirmText = "确认",
  cancelText = "取消",
  confirmVariant = "default",
  onConfirm,
  onCancel,
  confirmDisabled = false,
  showCancel = true,
  showCloseButton = false,
  children,
  ...props
}: ConfirmProps) {
  const handleConfirm = () => {
    onConfirm?.();
    onOpenChange?.(false);
  };

  const handleCancel = () => {
    onCancel?.();
    onOpenChange?.(false);
  };

  const handleOpenChange = (isOpen: boolean) => {
    if (!isOpen) {
      onCancel?.();
    }
    onOpenChange?.(isOpen);
  };

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      <DialogContent
        className={className}
        showCloseButton={showCloseButton}
        {...props}
      >
        {(title || description) && (
          <DialogHeader>
            {title && <DialogTitle>{title}</DialogTitle>}
            {description && (
              <DialogDescription>{description}</DialogDescription>
            )}
          </DialogHeader>
        )}
        {children && <div className="text-sm">{children}</div>}
        <DialogFooter showCloseButton={false}>
          {showCancel && (
            <Button variant="outline" onClick={handleCancel}>
              {cancelText}
            </Button>
          )}
          <Button
            variant={confirmVariant}
            onClick={handleConfirm}
            disabled={confirmDisabled}
          >
            {confirmText}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

/**
 * Hook to manage confirm dialog state
 *
 * @example
 * ```tsx
 * const { open, setOpen, confirm } = useConfirm();
 *
 * const handleDelete = async () => {
 *   const confirmed = await confirm({
 *     title: "确认删除",
 *     description: "确定要删除吗？",
 *   });
 *   if (confirmed) {
 *     // handle delete
 *   }
 * };
 * ```
 */
export interface UseConfirmOptions {
  title?: React.ReactNode;
  description?: React.ReactNode;
  confirmText?: string;
  cancelText?: string;
  confirmVariant?:
    | "default"
    | "destructive"
    | "outline"
    | "secondary"
    | "ghost"
    | "link";
}

export interface UseConfirmReturn {
  open: boolean;
  setOpen: (open: boolean) => void;
  confirm: (options?: UseConfirmOptions) => Promise<boolean>;
  ConfirmDialog: React.FC<ConfirmProps>;
}

export function useConfirm(
  defaultOptions?: UseConfirmOptions,
): UseConfirmReturn {
  const [open, setOpen] = React.useState(false);
  const [options, setOptions] = React.useState<UseConfirmOptions>(
    defaultOptions ?? {},
  );
  const resolveRef = React.useRef<((value: boolean) => void) | null>(null);

  React.useEffect(() => {
    if (resolveRef.current && !open) {
      resolveRef.current(false);
      resolveRef.current = null;
    }
  }, [open]);

  const confirm = React.useCallback(
    (options?: UseConfirmOptions): Promise<boolean> => {
      setOptions(options ?? {});
      setOpen(true);

      return new Promise((resolve) => {
        resolveRef.current = resolve;
      });
    },
    [],
  );

  const handleConfirm = React.useCallback(() => {
    resolveRef.current?.(true);
    setOpen(false);
    resolveRef.current = null;
  }, []);

  const handleCancel = React.useCallback(() => {
    resolveRef.current?.(false);
    setOpen(false);
    resolveRef.current = null;
  }, []);

  const ConfirmDialog: React.FC<ConfirmProps> = React.useCallback(
    (dialogProps) => (
      <Confirm
        {...dialogProps}
        open={open}
        onOpenChange={setOpen}
        title={options.title ?? dialogProps.title}
        description={options.description ?? dialogProps.description}
        confirmText={options.confirmText ?? dialogProps.confirmText}
        cancelText={options.cancelText ?? dialogProps.cancelText}
        confirmVariant={options.confirmVariant ?? dialogProps.confirmVariant}
        onConfirm={handleConfirm}
        onCancel={handleCancel}
      />
    ),
    [open, options, handleConfirm, handleCancel],
  );

  return {
    open,
    setOpen,
    confirm,
    ConfirmDialog,
  };
}
