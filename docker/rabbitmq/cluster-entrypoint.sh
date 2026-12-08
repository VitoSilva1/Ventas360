#!/bin/sh
set -eu
umask 077

: "${VENTAS360_RABBITMQ_COOKIE:?Missing shared RabbitMQ cookie}"
cookie=/var/lib/rabbitmq/.erlang.cookie
if [ -f "$cookie" ]; then
    if [ "$(cat "$cookie")" != "$VENTAS360_RABBITMQ_COOKIE" ]; then
        echo "RabbitMQ cookie differs from initialized storage; refusing to overwrite it" >&2
        exit 1
    fi
else
    printf '%s' "$VENTAS360_RABBITMQ_COOKIE" >"$cookie"
fi
chown rabbitmq:rabbitmq "$cookie"
chmod 0400 "$cookie"
unset VENTAS360_RABBITMQ_COOKIE
exec /usr/local/bin/docker-entrypoint.sh rabbitmq-server
