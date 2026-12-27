#!/bin/sh
# Without JWT_SECRET, create a private one on first start and keep it in a volume,
# so that logins survive restarts.
set -eu

if [ -z "${JWT_SECRET:-}" ]; then
    file=/data/secret/jwt
    if [ ! -s "$file" ]; then
        mkdir -p "$(dirname "$file")"
        (umask 077 && head -c 32 /dev/urandom | od -An -tx1 | tr -d ' \n' > "$file")
    fi
    JWT_SECRET=$(cat "$file")
    export JWT_SECRET
fi

exec java -jar /app/app.jar
