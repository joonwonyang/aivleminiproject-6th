#!/bin/bash
# CodeDeploy starts the API with RDS PostgreSQL and Valkey sessions.
set -euo pipefail
set +x
APP_JAR=/opt/boogle/app/app.jar
WORK_DIR=/opt/boogle/runtime
LOG_FILE=$WORK_DIR/app.log
VALKEY_SECRET_ID="${VALKEY_SECRET_ID:-team10/prod/valkey}"
RDS_SECRET_ID="${RDS_SECRET_ID:-arn:aws:secretsmanager:ap-northeast-2:416225317325:secret:rds!db-d5ee80be-4a0d-4f35-b055-03a962cc4936-P6MlHn}"

mkdir -p "$WORK_DIR"
cd "$WORK_DIR"

if [ ! -f "$APP_JAR" ]; then
  echo "앱 JAR가 없습니다: $APP_JAR" >&2
  exit 1
fi

if [[ "$RDS_SECRET_ID" == arn:aws:rds:* ]]; then
  echo "RDS DB ARN 대신 Secrets Manager 비밀 ARN을 설정하세요." >&2
  exit 1
fi

if ! command -v aws >/dev/null 2>&1 || ! command -v python3 >/dev/null 2>&1; then
  echo "EC2에 AWS CLI와 python3가 필요합니다." >&2
  exit 1
fi

# Keep secret values out of logs and command-line arguments.
get_secret() {
  aws secretsmanager get-secret-value --region "${AWS_REGION:-ap-northeast-2}" \
    --secret-id "$1" --query SecretString --output text
}

secret_field() {
  python3 -c 'import json,sys; print(json.load(sys.stdin)[sys.argv[1]])' "$1" <<< "$secret_json"
}

secret_json=$(get_secret "$RDS_SECRET_ID")
DB_USERNAME=$(secret_field username)
DB_PASSWORD=$(secret_field password)

secret_json=$(get_secret "$VALKEY_SECRET_ID")
VALKEY_HOST=$(secret_field host)
VALKEY_PORT=$(secret_field port)
VALKEY_USERNAME=$(secret_field username)
VALKEY_PASSWORD=$(secret_field password)
unset secret_json
export VALKEY_HOST VALKEY_PORT VALKEY_USERNAME VALKEY_PASSWORD

export SPRING_PROFILES_ACTIVE=postgres,valkey
export DB_URL="${DB_URL:-jdbc:postgresql://team10-db.czqb4x9zq3oq.ap-northeast-2.rds.amazonaws.com:5432/boogle?sslmode=require}"
if [[ "$DB_URL" != jdbc:postgresql://* || "$DB_URL" == *localhost* || "$DB_URL" == *127.0.0.1* ]]; then
  echo "EC2 DB_URL에는 로컬 터널이 아닌 RDS PostgreSQL 주소가 필요합니다." >&2
  exit 1
fi
export DB_USERNAME DB_PASSWORD
export APP_FRONTEND_URL="${APP_FRONTEND_URL:-https://boogle.dpdns.org}"

if [ ! -f "$WORK_DIR/.env" ]; then
  echo "경고: $WORK_DIR/.env 파일이 없습니다. OAuth 설정을 확인하세요."
fi

echo "PostgreSQL 프로필로 앱 시작: $APP_JAR"
nohup java -jar "$APP_JAR" > "$LOG_FILE" 2>&1 &
echo "앱 시작 요청 완료 (PID: $!)"
