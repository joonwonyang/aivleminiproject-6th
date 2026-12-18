#!/bin/bash
# Spring Boot 앱을 백그라운드로 실행합니다.
set -e
APP_JAR=/opt/boogle/app/app.jar
# 배포할 때마다 덮어써지지 않는 작업 디렉터리입니다.
# - H2 DB 파일(./data/boogle)이 여기 생성되어 재배포해도 데이터가 유지됩니다.
# - application.yaml이 ./.env 를 읽으므로, 이 폴더에 .env(GOOGLE_CLIENT_ID 등)를 미리 넣어두세요.
WORK_DIR=/opt/boogle/runtime
LOG_FILE=$WORK_DIR/app.log

mkdir -p $WORK_DIR
cd $WORK_DIR

if [ ! -f "$WORK_DIR/.env" ]; then
  echo "경고: $WORK_DIR/.env 파일이 없습니다. OAuth 설정이 없으면 앱이 시작되지 않을 수 있습니다."
fi

echo "앱 시작: $APP_JAR"
nohup java -jar $APP_JAR > $LOG_FILE 2>&1 &
echo "앱 시작 요청 완료 (PID: $!)"
