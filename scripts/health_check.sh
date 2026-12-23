#!/bin/bash
# Check an endpoint that reads RDS, rather than the static /api/health response.
for i in {1..30}; do
  STATUS=$(curl -s --max-time 3 -o /dev/null -w "%{http_code}" http://localhost:8080/api/boards || true)
  if [ "$STATUS" = "200" ]; then
    echo "RDS를 사용하는 API 응답 확인 (HTTP $STATUS)"
    echo "[DEMO] Intentional deployment validation failure"
    echo "[DEMO] Testing automatic rollback"
    exit 1
  fi
  echo "앱 기동 대기 중... ($i/30)"
  sleep 3
done

echo "앱이 응답하지 않습니다. 로그를 확인하세요: /opt/boogle/runtime/app.log"
tail -n 50 /opt/boogle/runtime/app.log
exit 1
