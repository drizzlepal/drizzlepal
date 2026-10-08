from __future__ import annotations

from typing import Any, Dict, List, Literal, Optional

from pydantic import BaseModel, Field


class ChatMessage(BaseModel):
    role: Literal["system", "user", "assistant", "tool", "function"] = Field(
        ..., description="Message role"
    )
    content: str = Field(..., description="Message content")
    name: Optional[str] = Field(default=None, description="Optional name")
    tool_calls: Optional[List[Dict[str, Any]]] = Field(
        default=None, description="Tool calls"
    )
    tool_call_id: Optional[str] = Field(default=None, description="Tool call ID")


class ChatResponseUsage(BaseModel):
    prompt_tokens: int = 0
    completion_tokens: int = 0
    total_tokens: int = 0


class ChatResponseChoice(BaseModel):
    index: int = 0
    message: Dict[str, Any] = Field(default_factory=dict)
    finish_reason: Optional[str] = None


class ChatResponse(BaseModel):
    id: str = ""
    object: str = "chat.completion"
    created: int = 0
    model: str = ""
    choices: List[ChatResponseChoice] = Field(default_factory=list)
    usage: Optional[ChatResponseUsage] = None
    raw: Optional[Dict[str, Any]] = None


class StreamDelta(BaseModel):
    role: Optional[str] = None
    content: Optional[str] = None
    tool_calls: Optional[List[Dict[str, Any]]] = None


class StreamChoice(BaseModel):
    index: int = 0
    delta: StreamDelta = Field(default_factory=StreamDelta)
    finish_reason: Optional[str] = None


class StreamChunk(BaseModel):
    id: str = ""
    object: str = "chat.completion.chunk"
    created: int = 0
    model: str = ""
    choices: List[StreamChoice] = Field(default_factory=list)
    usage: Optional[ChatResponseUsage] = None
    raw: Optional[Dict[str, Any]] = None
