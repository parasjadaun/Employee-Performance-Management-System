#!/bin/sh
set -eu

PORT="${PORT:-8080}"
case "$PORT" in
  *[!0-9]*|'')
    echo "PORT must be a numeric TCP port" >&2
    exit 1
    ;;
esac

sed -i "s/port=\"8080\"/port=\"${PORT}\"/" /usr/local/tomcat/conf/server.xml
exec catalina.sh run
