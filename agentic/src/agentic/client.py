from __future__ import annotations

import os
from typing import Any, AsyncIterable, Dict, Iterable, List, Optional, Union

from openai import AsyncOpenAI, OpenAI

from .models import (
    ChatMessage,
    ChatResponse,
    ChatResponseChoice,
    ChatResponseUsage,
    StreamChunk,
    StreamChoice,
    StreamDelta,
)

MessageLike = Union[Dict[str, Any], ChatMessage, str]


class ChatClient:
    def __init__(
        self,
        base_url: Optional[str] = None,
        api_key: Optional[str] = None,
        model: Optional[str] = None,
        **client_kwargs: Any,
    ) -> None:
        self.base_url = (
            base_url or os.getenv("OPENAI_BASE_URL") or "https://api.openai.com/v1"
        )
        self.api_key = api_key or os.getenv("OPENAI_API_KEY") or "EMPTY"
        self.model = model or os.getenv("OPENAI_MODEL") or "gpt-4o-mini"
        self._client = OpenAI(base_url=self.base_url, api_key=self.api_key, **client_kwargs)
        self._async_client = AsyncOpenAI(
            base_url=self.base_url, api_key=self.api_key, **client_kwargs
        )

    def _normalize_message(self, msg: MessageLike) -> Dict[str, Any]:
        if isinstance(msg, ChatMessage):
            return msg.model_dump(exclude_none=True)
        if isinstance(msg, str):
            return {"role": "user", "content": msg}
        if isinstance(msg, dict):
            return {k: v for k, v in msg.items() if v is not None}
        raise TypeError(f"Unsupported message type: {type(msg)}")

    def _build_request(
        self,
        messages: List[MessageLike],
        model: Optional[str] = None,
        stream: bool = False,
        temperature: Optional[float] = None,
        top_p: Optional[float] = None,
        max_tokens: Optional[int] = None,
        max_completion_tokens: Optional[int] = None,
        stop: Optional[Union[str, List[str]]] = None,
        presence_penalty: Optional[float] = None,
        frequency_penalty: Optional[float] = None,
        reasoning_effort: Optional[str] = None,
        response_format: Optional[Dict[str, Any]] = None,
        tools: Optional[List[Dict[str, Any]]] = None,
        tool_choice: Optional[Union[str, Dict[str, Any]]] = None,
        extra_headers: Optional[Dict[str, Any]] = None,
        extra_body: Optional[Dict[str, Any]] = None,
        **kwargs: Any,
    ) -> Dict[str, Any]:
        norm_messages = [self._normalize_message(m) for m in messages]
        req: Dict[str, Any] = {
            "model": model or self.model,
            "messages": norm_messages,
            "stream": stream,
        }
        for k, v in [
            ("temperature", temperature),
            ("top_p", top_p),
            ("max_tokens", max_tokens),
            ("max_completion_tokens", max_completion_tokens),
            ("stop", stop),
            ("presence_penalty", presence_penalty),
            ("frequency_penalty", frequency_penalty),
            ("reasoning_effort", reasoning_effort),
            ("response_format", response_format),
            ("tools", tools),
            ("tool_choice", tool_choice),
            ("extra_headers", extra_headers),
            ("extra_body", extra_body),
        ]:
            if v is not None:
                req[k] = v
        req.update(kwargs)
        return req

    def chat(
        self,
        messages: List[MessageLike],
        model: Optional[str] = None,
        stream: bool = False,
        temperature: Optional[float] = None,
        top_p: Optional[float] = None,
        max_tokens: Optional[int] = None,
        max_completion_tokens: Optional[int] = None,
        stop: Optional[Union[str, List[str]]] = None,
        presence_penalty: Optional[float] = None,
        frequency_penalty: Optional[float] = None,
        reasoning_effort: Optional[str] = None,
        response_format: Optional[Dict[str, Any]] = None,
        tools: Optional[List[Dict[str, Any]]] = None,
        tool_choice: Optional[Union[str, Dict[str, Any]]] = None,
        extra_headers: Optional[Dict[str, Any]] = None,
        extra_body: Optional[Dict[str, Any]] = None,
        **kwargs: Any,
    ) -> Union[ChatResponse, Iterable[StreamChunk]]:
        req = self._build_request(
            messages=messages,
            model=model,
            stream=stream,
            temperature=temperature,
            top_p=top_p,
            max_tokens=max_tokens,
            max_completion_tokens=max_completion_tokens,
            stop=stop,
            presence_penalty=presence_penalty,
            frequency_penalty=frequency_penalty,
            reasoning_effort=reasoning_effort,
            response_format=response_format,
            tools=tools,
            tool_choice=tool_choice,
            extra_headers=extra_headers,
            extra_body=extra_body,
            **kwargs,
        )

        if stream:
            resp = self._client.chat.completions.create(**req)
            return self._iter_stream(resp)
        else:
            resp = self._client.chat.completions.create(**req)
            return self._parse_response(resp)

    async def achat(
        self,
        messages: List[MessageLike],
        model: Optional[str] = None,
        stream: bool = False,
        temperature: Optional[float] = None,
        top_p: Optional[float] = None,
        max_tokens: Optional[int] = None,
        max_completion_tokens: Optional[int] = None,
        stop: Optional[Union[str, List[str]]] = None,
        presence_penalty: Optional[float] = None,
        frequency_penalty: Optional[float] = None,
        reasoning_effort: Optional[str] = None,
        response_format: Optional[Dict[str, Any]] = None,
        tools: Optional[List[Dict[str, Any]]] = None,
        tool_choice: Optional[Union[str, Dict[str, Any]]] = None,
        extra_headers: Optional[Dict[str, Any]] = None,
        extra_body: Optional[Dict[str, Any]] = None,
        **kwargs: Any,
    ) -> Union[ChatResponse, AsyncIterable[StreamChunk]]:
        req = self._build_request(
            messages=messages,
            model=model,
            stream=stream,
            temperature=temperature,
            top_p=top_p,
            max_tokens=max_tokens,
            max_completion_tokens=max_completion_tokens,
            stop=stop,
            presence_penalty=presence_penalty,
            frequency_penalty=frequency_penalty,
            reasoning_effort=reasoning_effort,
            response_format=response_format,
            tools=tools,
            tool_choice=tool_choice,
            extra_headers=extra_headers,
            extra_body=extra_body,
            **kwargs,
        )

        if stream:
            resp = await self._async_client.chat.completions.create(**req)
            return self._aiter_stream(resp)
        else:
            resp = await self._async_client.chat.completions.create(**req)
            return self._parse_response(resp)

    def _parse_usage(self, u: Any) -> Optional[ChatResponseUsage]:
        if u is None:
            return None
        return ChatResponseUsage(
            prompt_tokens=getattr(u, "prompt_tokens", 0) or 0,
            completion_tokens=getattr(u, "completion_tokens", 0) or 0,
            total_tokens=getattr(u, "total_tokens", 0) or 0,
        )

    def _parse_response(self, resp: Any) -> ChatResponse:
        usage = self._parse_usage(getattr(resp, "usage", None))
        choices = []
        for c in getattr(resp, "choices", []) or []:
            msg = getattr(c, "message", None)
            choices.append(
                ChatResponseChoice(
                    index=getattr(c, "index", 0) or 0,
                    message=msg.model_dump() if msg and hasattr(msg, "model_dump") else {},
                    finish_reason=getattr(c, "finish_reason", None),
                )
            )
        return ChatResponse(
            id=getattr(resp, "id", "") or "",
            object=getattr(resp, "object", "chat.completion") or "chat.completion",
            created=getattr(resp, "created", 0) or 0,
            model=getattr(resp, "model", self.model) or self.model,
            choices=choices,
            usage=usage,
            raw=resp.model_dump() if hasattr(resp, "model_dump") else None,
        )

    def _chunk_from_raw(self, chunk: Any) -> StreamChunk:
        choices = []
        for c in getattr(chunk, "choices", []) or []:
            delta = getattr(c, "delta", None)
            delta_dict = delta.model_dump() if delta and hasattr(delta, "model_dump") else {}
            choices.append(
                StreamChoice(
                    index=getattr(c, "index", 0) or 0,
                    delta=StreamDelta(**delta_dict),
                    finish_reason=getattr(c, "finish_reason", None),
                )
            )
        return StreamChunk(
            id=getattr(chunk, "id", "") or "",
            object=getattr(chunk, "object", "chat.completion.chunk") or "chat.completion.chunk",
            created=getattr(chunk, "created", 0) or 0,
            model=getattr(chunk, "model", self.model) or self.model,
            choices=choices,
            usage=self._parse_usage(getattr(chunk, "usage", None)),
            raw=chunk.model_dump() if hasattr(chunk, "model_dump") else None,
        )

    def _iter_stream(self, resp: Any) -> Iterable[StreamChunk]:
        for chunk in resp:
            yield self._chunk_from_raw(chunk)

    async def _aiter_stream(self, resp: Any) -> AsyncIterable[StreamChunk]:
        async for chunk in resp:
            yield self._chunk_from_raw(chunk)

    @property
    def raw_client(self) -> OpenAI:
        return self._client

    @property
    def raw_async_client(self) -> AsyncOpenAI:
        return self._async_client
