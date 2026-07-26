#!/bin/bash

BUILD_CONTEXT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

docker build -t drizzlepal/patroni-pg18:1.0.0 $BUILD_CONTEXT_DIR
