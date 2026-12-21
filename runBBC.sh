#!/usr/bin/env bash
export SYNAPSE_BASE_URL=http://localhost:8008
export SYNAPSE_SERVER_NAME=localhost
# Replace with your admin token
export SYNAPSE_ADMIN_ACCESS_TOKEN='syt_ZGlyaw_yfmXDUrSMMKaTSqVuNxJ_3u7jTb'
PATH="$HOME/Applications/ltsmin-v3.1.0/bin:$PATH" bash gradlew runBBC
