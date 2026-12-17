# DEPLOY-MANUAL.md — 배포 매뉴얼

---

## 배포 구조 개요

```
GitHub Actions → Run workflow (수동 실행)
    │
    ├── dev 브랜치 선택  → dev 환경 (포트: ADM 9089 / API 9088)
    └── main 브랜치 선택 → prd 환경 (포트: ADM 8089 / API 8088)
```

> push나 PR 머지로는 배포되지 않습니다. 배포 시점은 직접 정해 수동으로 실행합니다.
> `develop` 브랜치는 통합용이며, `main`·`dev` 외의 브랜치를 선택해 실행하면 빌드·배포 단계를 모두 건너뜁니다.

배포는 **GitHub Actions** 워크플로우로 실행하며, 두 개의 파일로 분리됩니다.

| 워크플로우 | 파일 | 대상 모듈 |
|---|---|---|
| Admin 배포 | `.github/workflows/deploy-admin.yml` | `ztlog-admin` |
| API 배포 | `.github/workflows/deploy-api.yml` | `ztlog-api` |

---

## 실행 방법

트리거는 `workflow_dispatch`(수동 실행)만 있습니다.

1. GitHub 저장소 → **Actions** 탭
2. 왼쪽에서 `ZTLog Admin Deploy to EC2` 또는 `ZTLog API Deploy to EC2` 선택
3. **Run workflow** → 배포할 브랜치 선택 (`main` → prd, `dev` → dev) → 실행
4. Admin·API를 모두 배포하려면 두 워크플로우를 각각 실행

명령줄에서 실행할 경우:

```bash
gh workflow run deploy-admin.yml --ref main
gh workflow run deploy-api.yml --ref main
```

- **Run workflow** 버튼은 기본 브랜치(`main`)의 워크플로우 파일에 `workflow_dispatch`가 있어야 표시됩니다.
- `main`, `dev` 외의 브랜치를 선택하면 `if` 조건으로 빌드·배포 단계를 건너뜁니다.

---

## 배포 단계

### 1단계: 빌드 및 DockerHub Push (GitHub Actions)

```
1. actions/checkout@v4 — 코드 체크아웃
2. JDK 17 (temurin) 세팅
3. ./gradlew clean build -x test — 테스트 제외 전체 빌드
4. DockerHub 로그인
5. docker build -f Dockerfile-{admin|api} → push
```

### 2단계: EC2 배포 (appleboy/ssh-action)

```
1. 프로젝트 디렉토리 없으면 git clone, 있으면 git pull
2. 로그 폴더 생성: /home/ec2-user/logs/{admin|api}
3. .env 파일 작성 (EC2 현지)
4. 기존 컨테이너 중지 및 제거 (docker stop / rm -f)
5. docker-compose pull → up -d --no-deps --force-recreate
6. docker image prune -f (미사용 이미지 정리)
```

---

## 환경 변수 (.env)

배포 시 EC2에 자동으로 작성되는 `.env` 파일 항목입니다.

| 변수 | dev | prd |
|---|---|---|
| `ENV` | `dev` | `prd` |
| `API_PORT` | `9088` | `8088` |
| `ADM_PORT` | `9089` | `8089` |
| `DB_NAME` | `ztlog_dev` | `ztlog_prd` |
| `DOCKERHUB_USERNAME` | Secret | Secret |
| `AWS_ACCESS_KEY` | Secret | Secret |
| `AWS_SECRET_KEY` | Secret | Secret |

---

## GitHub Secrets 목록

GitHub 저장소 Settings → Secrets and variables → Actions 에서 설정.

| Secret 키 | 설명 |
|---|---|
| `DOCKERHUB_USERNAME` | DockerHub 사용자명 |
| `DOCKERHUB_TOKEN` | DockerHub Access Token |
| `EC2_HOST` | EC2 퍼블릭 IP 또는 도메인 |
| `EC2_SSH_KEY` | EC2 접속용 PEM 키 (개인키) |
| `AWS_ACCESS_KEY` | S3 접근용 AWS Access Key |
| `AWS_SECRET_KEY` | S3 접근용 AWS Secret Key |

---

## Docker Compose 구성

```yaml
services:
  ztlog-admin:
    image: ${DOCKERHUB_USERNAME}/ztlog-admin
    ports: ADM_PORT:ADM_PORT
    environment:
      SPRING_PROFILES_ACTIVE: ${ENV}    # dev / prd
      SERVER_PORT: ${ADM_PORT}
      AWS_ACCESS_KEY / AWS_SECRET_KEY
      JAVA_OPTS: -Xmx256M -Xms256M
      LOG_PATH: /app/logs
    volumes:
      - ./logs/admin:/app/logs
    logging: json-file (max-size 50m, max-file 5)

  ztlog-api:
    image: ${DOCKERHUB_USERNAME}/ztlog-api
    ports: API_PORT:API_PORT
    environment:
      SPRING_PROFILES_ACTIVE: ${ENV}
      SERVER_PORT: ${API_PORT}
      AWS_ACCESS_KEY / AWS_SECRET_KEY
      JAVA_OPTS: -Xmx256M -Xms256M
      LOG_PATH: /app/logs
    volumes:
      - ./logs/api:/app/logs
    logging: json-file (max-size 50m, max-file 5)
```

로그는 EC2의 `/home/ec2-user/apps/{repo}/logs/` 하위에 JSON 형식으로 저장됩니다 (최대 50MB × 5개 롤링).

---

## DB 스키마 반영

워크플로는 DB 스키마를 바꾸지 않습니다. 테이블·컬럼이 바뀐 코드를 배포할 때는 **배포 전에** 해당 DB에 `sql/setup.sql`을 직접 실행합니다.

```bash
# 실행 전 백업
mysqldump -u<user> -p ztlog_dev > backup_ztlog_dev.sql
mysqldump -u<user> -p ztlog_prd > backup_ztlog_prd.sql

# dev / prd
mysql -u<user> -p --default-character-set=utf8mb4 ztlog_dev < sql/setup.sql
mysql -u<user> -p --default-character-set=utf8mb4 ztlog_prd < sql/setup.sql
```

- 여러 번 실행해도 안전합니다(없는 테이블·컬럼·인덱스만 추가하고 정의를 맞춤).
- 마지막 단계에서 더 이상 쓰지 않는 컬럼·테이블을 삭제하므로 반드시 백업 후 실행합니다.
- 문제가 생기면 백업으로 복원합니다. `sql/rollback.sql`은 테이블을 데이터와 함께 모두 삭제하는 스크립트이므로 되돌리기 용도로 쓰지 않습니다.

---

## 수동 배포 방법 (긴급 시)

```bash
# EC2 접속
ssh -i <pem-key> ec2-user@<EC2_HOST>

cd /home/ec2-user/apps/ztlog-server-release

# .env 파일 직접 수정 후
docker-compose pull ztlog-admin
docker-compose up -d --no-deps --force-recreate ztlog-admin

# 로그 확인
docker logs -f ztlog-admin
```

---

## 스프링 프로파일

| 프로파일 | 설명 |
|---|---|
| `local` | 로컬 개발 환경 |
| `dev` | 개발 서버 (`dev` 브랜치 배포) |
| `prd` | 운영 서버 (`main` 브랜치 배포) |
| `common` | 모든 환경 공통 설정 |

프로파일 설정 위치
- 공통(JWT, AWS S3, JPA 등): `ztlog-core/src/main/resources/application.yml`
- 모듈별(포트, context-path, DB 접속, 프로파일 그룹): `ztlog-admin/src/main/resources/application.yml`, `ztlog-api/src/main/resources/application.yml`

---

*작성일: 2026-05-18 / 수정일: 2026-12-17*
