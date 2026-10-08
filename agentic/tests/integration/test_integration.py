import os

import pytest
from agentic import ChatClient


@pytest.mark.integration
def test_integration_chat_non_stream():
    base_url = os.getenv("INTEGRATION_BASE_URL") or os.getenv("OPENAI_BASE_URL")
    api_key = os.getenv("INTEGRATION_API_KEY") or os.getenv("OPENAI_API_KEY")
    model = os.getenv("INTEGRATION_MODEL") or os.getenv("OPENAI_MODEL") or "gpt-4o-mini"

    if not base_url or not api_key or api_key in ("test", "TEST", "EMPTY"):
        pytest.skip("Integration credentials not provided")

    client = ChatClient(base_url=base_url, api_key=api_key, model=model)
    resp = client.chat([{"role": "user", "content": "Say 'ping' in one word."}], max_tokens=5)
    assert resp.choices
    assert resp.choices[0].message.get("content")


@pytest.mark.integration
@pytest.mark.asyncio
async def test_integration_achat_stream():
    base_url = os.getenv("INTEGRATION_BASE_URL") or os.getenv("OPENAI_BASE_URL")
    api_key = os.getenv("INTEGRATION_API_KEY") or os.getenv("OPENAI_API_KEY")
    model = os.getenv("INTEGRATION_MODEL") or os.getenv("OPENAI_MODEL") or "gpt-4o-mini"

    if not base_url or not api_key or api_key in ("test", "TEST", "EMPTY"):
        pytest.skip("Integration credentials not provided")

    client = ChatClient(base_url=base_url, api_key=api_key, model=model)
    content = ""
    async for chunk in await client.achat(
        [{"role": "user", "content": "Count from 1 to 2, each on new line."}],
        stream=True,
        max_tokens=10,
    ):
        for c in chunk.choices:
            if c.delta.content:
                content += c.delta.content
    assert content.strip()
