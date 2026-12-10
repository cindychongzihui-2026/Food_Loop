#!/bin/sh
set -eu
cd /app/backend
mkdir -p data reports

if [ ! -f data/users.txt ]; then
    cp -R /app/demo-seed/. data/
fi

if [ -n "${AI_API_KEY:-}" ]; then
    printf 'AI_API_KEY=%s\n' "$AI_API_KEY" > config.txt
fi

java -cp "out:lib/*" Main &
exec nginx -g 'daemon off;'
