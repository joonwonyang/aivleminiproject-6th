#!/bin/bash
# 실행 중인 Spring Boot 앱(app.jar)을 종료합니다.
PID=$(pgrep -f "/opt/boogle/app/app.jar")

if [ -z "$PID" ]; then
  echo "실행 중인 앱이 없습니다."
  exit 0
fi

echo "앱 종료 중 (PID: $PID)"
kill -15 $PID
for i in {1..20}; do
  if ! kill -0 $PID 2>/dev/null; then
    echo "앱 종료 완료"
    exit 0
  fi
  sleep 1
done

echo "정상 종료되지 않아 강제 종료합니다."
kill -9 $PID
exit 0
