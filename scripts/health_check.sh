#!/bin/bash
# Spring Boot의 헬스 체크 경로가 정상 응답할 때만 배포에 성공합니다.
for i in {1..30}; do
  STATUS=$(curl -s --max-time 3 -o /dev/null -w "%{http_code}" http://localhost:8080/api/health || true)
  if [ "$STATUS" = "200" ]; then
    echo "앱 응답 확인 (HTTP $STATUS)"
    exit 0
  fi
  echo "앱 기동 대기 중... ($i/30)"
  sleep 3
done

echo "앱이 응답하지 않습니다. 로그를 확인하세요: /opt/boogle/runtime/app.log"
tail -n 50 /opt/boogle/runtime/app.log
exit 1
