#!/bin/bash

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

bash $SCRIPT_DIR/docker-compose.sh config
bash $SCRIPT_DIR/docker-compose.sh logs -f --tail 100
