#!/bin/bash
# 앱이 8080 포트에서 응답하는지 확인합니다.
for i in {1..30}; do
  STATUS=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/ || true)
  if [ "$STATUS" != "000" ]; then
    echo "앱 응답 확인 (HTTP $STATUS)"
    exit 0
  fi
  echo "앱 기동 대기 중... ($i/30)"
  sleep 3
done

echo "앱이 응답하지 않습니다. 로그를 확인하세요: /opt/boogle/runtime/app.log"
tail -n 50 /opt/boogle/runtime/app.log
exit 1
