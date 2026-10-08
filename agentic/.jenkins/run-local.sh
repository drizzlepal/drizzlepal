#!/bin/bash
set -e
cd $(dirname $0)/..
export PATH="$HOME/.local/bin:$PATH"
uv --version
uv sync --dev
uv run pytest -v -m "not integration"
