#!/bin/bash
# 빌드된 프론트엔드(dist)를 Nginx 웹 루트로 복사합니다.
set -e
WEB_ROOT=/usr/share/nginx/html

if ! command -v nginx >/dev/null 2>&1; then
  echo "Nginx가 설치되어 있지 않아 프론트엔드 배포를 건너뜁니다."
  exit 0
fi

rm -rf ${WEB_ROOT:?}/*
cp -r /opt/boogle/app/frontend/* $WEB_ROOT/
systemctl reload nginx || systemctl restart nginx
echo "프론트엔드 배포 완료"
