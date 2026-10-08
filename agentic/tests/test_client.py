from agentic import ChatClient, ChatMessage, ChatResponse, StreamChunk
from collections.abc import AsyncIterable, Iterable
from unittest.mock import AsyncMock, MagicMock, patch


def test_chat_non_stream():
    c = ChatClient(base_url="https://api.test/v1", api_key="k")
    mock_resp = MagicMock()
    mock_resp.id = "1"
    mock_resp.object = "chat.completion"
    mock_resp.created = 123
    mock_resp.model = "test-model"
    mock_resp.choices = []
    mock_resp.usage = None
    mock_resp.model_dump = lambda: {"id": "1"}

    with patch.object(c.raw_client.chat.completions, "create", return_value=mock_resp) as m:
        resp = c.chat([{"role": "user", "content": "hi"}])
        assert isinstance(resp, ChatResponse)
        m.assert_called_once()


def test_chat_stream():
    c = ChatClient(base_url="https://api.test/v1", api_key="k")

    class SS:
        def __iter__(self):
            from openai.types.chat.chat_completion_chunk import (
                ChatCompletionChunk,
                Choice,
                ChoiceDelta,
            )

            yield ChatCompletionChunk(
                id="1",
                object="chat.completion.chunk",
                created=123,
                model="test",
                choices=[Choice(index=0, delta=ChoiceDelta(content="hello"), finish_reason=None)],
            )
            yield ChatCompletionChunk(
                id="1",
                object="chat.completion.chunk",
                created=124,
                model="test",
                choices=[Choice(index=0, delta=ChoiceDelta(content=" world"), finish_reason="stop")],
            )

    with patch.object(c.raw_client.chat.completions, "create", return_value=SS()):
        res = c.chat([{"role": "user", "content": "hi"}], stream=True)
        assert isinstance(res, Iterable)
        collected = list(res)
        assert len(collected) == 2
        assert all(isinstance(x, StreamChunk) for x in collected)
        assert collected[0].choices[0].delta.content == "hello"
        assert collected[1].choices[0].delta.content == " world"


async def test_achat_non_stream():
    c = ChatClient(base_url="https://api.test/v1", api_key="k")
    mock_resp = MagicMock()
    mock_resp.id = "1"
    mock_resp.object = "chat.completion"
    mock_resp.created = 123
    mock_resp.model = "test-model"
    mock_resp.choices = []
    mock_resp.usage = None
    mock_resp.model_dump = lambda: {"id": "1"}

    with patch.object(c.raw_async_client.chat.completions, "create", new=AsyncMock(return_value=mock_resp)) as m:
        resp = await c.achat([{"role": "user", "content": "hi"}])
        assert isinstance(resp, ChatResponse)
        m.assert_called_once()


async def test_achat_stream():
    c = ChatClient(base_url="https://api.test/v1", api_key="k")

    class AS:
        def __aiter__(self):
            from openai.types.chat.chat_completion_chunk import (
                ChatCompletionChunk,
                Choice,
                ChoiceDelta,
            )

            async def gen():
                yield ChatCompletionChunk(
                    id="1",
                    object="chat.completion.chunk",
                    created=123,
                    model="test",
                    choices=[Choice(index=0, delta=ChoiceDelta(content="hello"), finish_reason=None)],
                )
                yield ChatCompletionChunk(
                    id="1",
                    object="chat.completion.chunk",
                    created=124,
                    model="test",
                    choices=[Choice(index=0, delta=ChoiceDelta(content=" world"), finish_reason="stop")],
                )

            return gen()

    with patch.object(c.raw_async_client.chat.completions, "create", new=AsyncMock(return_value=AS())):
        res = await c.achat([{"role": "user", "content": "hi"}], stream=True)
        assert isinstance(res, AsyncIterable)
        collected = []
        async for chunk in res:
            collected.append(chunk)
        assert len(collected) == 2
        assert all(isinstance(x, StreamChunk) for x in collected)
        assert collected[0].choices[0].delta.content == "hello"
        assert collected[1].choices[0].delta.content == " world"


def test_normalize_str():
    c = ChatClient(base_url="https://api.test/v1", api_key="k")
    norm = c._normalize_message("hi")
    assert norm == {"role": "user", "content": "hi"}


def test_normalize_model():
    c = ChatClient(base_url="https://api.test/v1", api_key="k")
    msg = ChatMessage(role="assistant", content="hello")
    norm = c._normalize_message(msg)
    assert norm["role"] == "assistant"
    assert norm["content"] == "hello"
