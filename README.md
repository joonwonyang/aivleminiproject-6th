# 부글 (Boogle)

**나의 이야기를, 다른 이들과 함께.**

부글은 책을 등록하고 AI로 책의 내용에 어울리는 수채화 표지를 생성하며, 다른 독자와 도서 평가 및 이야기를 나누는 독서 커뮤니티 서비스입니다. 독자 간 구독, 활동 알림, 취향 기반 도서 추천을 통해 새로운 책과 사람을 발견할 수 있습니다.

KT AIVLE School 10기 AI 트랙 · 수도권 3반 9조 · 4차(Frontend) / 5차(Backend) 미니프로젝트

[GitHub 저장소](https://github.com/rhtmdgus/Boogle) | [API 설계서 초안(Notion)](https://app.notion.com/p/API-42fef4b1e8fe806aa582d28da742ef92?source=copy_link)

> 구현 기준: 2026-12-09, main `91e7b74` (PR #51 병합). Notion 초안과 실제 구현이 다른 경우 현재 코드 기준으로 작성했습니다.

**REST API 64개 · Entity 13개 · Controller 15개 · 최초 설계 API 36개 구현**

## 1. 프로젝트 발전 과정

| 구분 | 4차 미니프로젝트 | 5차 미니프로젝트 |
|---|---|---|
| 목표 | AI 표지 생성 도서관리 화면 | 회원 기반 독서 커뮤니티 및 REST API 구축 |
| Frontend | React, Vite | 기존 화면 확장 및 Spring API 연동 |
| Backend | JSON Server, Node.js 미들웨어 | Spring Boot, Spring Data JPA |
| 데이터 | db.json | H2 File 기반 관계형 DB |
| 인증 | 없음 | 일반 로그인, Google OAuth2, 세션 |
| 평가 | 도서 집계값 직접 수정 | 회원별 좋아요·별점·리뷰 관리 |
| AI | Node.js에서 OpenAI 호출 | Spring RestClient에서 OpenAI 호출 |

## 2. 주요 기능

| 화면 | 기능 |
|---|---|
| 공통 | 영상 인트로, 헤더, 햄버거 메뉴, 이용 안내, Footer, 확인 모달, 알림, NotFound 화면, 동적 탭 제목, 공통 스켈레톤 UI, PWA 설치 지원 |
| 홈 | 제목·저자 검색, 인기 도서, 최신 도서, 구분·장르 필터, 더 보기, 구독 독자의 새 책, 취향 맞춤 추천 |
| 도서 상세 | 표지, 내용, 평균 별점, 좋아요 즉시 반영 및 실패 시 롤백, 리뷰, 상세 URL 및 링크 공유, 작성자 및 관리자 수정·삭제, 유사 도서 추천, 독자 서재 이동 |
| 도서 등록·수정 | 입력 검증, AI 표지 후보 2장 생성 및 선택, 변경 항목 저장 |
| 회원 | 아이디 중복 확인, 필수 약관 동의, 회원가입, 일반 로그인, Google 로그인, 로그아웃 |
| 마이페이지 | 프로필·가입일, 등록 도서·좋아요 도서·별점·리뷰·좋아요 게시글·작성 글·댓글 조회, 닉네임·비밀번호 변경, 회원 탈퇴 |
| 북적북적 | 게시판 목록, 인기 게시글, 검색, 게시글 CRUD, 좋아요·취소, 댓글 CRUD, 사진 첨부, 임시저장, 신고, URL 기반 검색·페이지 관리 |
| 관리자 | 게시판 추가·수정·숨김·순서 변경 화면 및 API, 공지 작성, 콘텐츠 관리, 신고 목록·숨김·복원·삭제 |
| 독자 서재 | 독자 프로필, 등록 도서 및 게시글, 구독·구독 취소, 구독자 수 |
| 활동 알림 | 좋아요·리뷰·구독·댓글·신고 등 활동 알림, 읽지 않은 알림 수, 읽음 처리, 관련 화면 이동 |

## 3. 기술 스택

| 영역 | 기술 |
|---|---|
| Frontend | React 19.3.1, Vite 8.3.8, JavaScript, CSS |
| Backend | Java 17, Spring Boot 4.2.0, Spring MVC, Spring Data JPA, Hibernate, Lombok, Bean Validation |
| Authentication | Spring Security, Google OAuth2, HttpSession, BCrypt |
| Database | H2, File mode, JPA |
| PWA | Web App Manifest, Service Worker, Cache Storage |
| AI | OpenAI Images API, Spring RestClient |
| Build / Collaboration | Gradle Wrapper, npm, Git, GitHub Pull Request, Notion |

## 4. 시스템 아키텍처

```mermaid
flowchart LR
    U[사용자] --> F[React / Vite :5173]
    F -->|REST API / JSESSIONID| B[Spring Boot :8080]
    B -->|JPA / Hibernate| D[(H2 File DB)]
    B -->|RestClient| A[OpenAI Images API]
    B <-->|OAuth2| G[Google]
```

```mermaid
flowchart LR
    C[Controller] --> S[Service]
    S --> R[Repository]
    R --> E[Entity / H2]
    C -. 요청 및 응답 .-> DTO[DTO]
    C -. 예외 .-> H[GlobalExceptionHandler]
```

브라우저는 현재 사이트의 `/api/` 아래로 모든 백엔드 요청을 보냅니다. 개발 환경에서는 Vite가 경로를 그대로 Spring Boot의 8080 포트로 전달합니다. React 화면 경로인 `/book/1`, `/mypage` 등은 그대로 유지합니다.

## 5. 실행 방법

### 준비 환경

- JDK 17
- Node.js 20.19 이상 또는 22.12 이상 (Vite 8 요구 사항에 맞는 버전)
- Git, npm
- Google OAuth2 Web application Client ID / Secret (Google 로그인 사용 시)
- OpenAI API Key (표지 생성 기능 사용 시)

### 저장소 다운로드

```bash
git clone https://github.com/rhtmdgus/Boogle.git
cd Boogle
```

### 백엔드 환경변수 설정

`backend/.env` 파일을 생성합니다. 아래 값은 예시이며 실제 발급받은 값으로 교체합니다.

```dotenv
GOOGLE_CLIENT_ID=your-google-client-id
GOOGLE_CLIENT_SECRET=your-google-client-secret
APP_FRONTEND_URL=http://localhost:5173
ADMIN_EMAILS=
OPENAI_API_KEY=your-openai-api-key
DEMO_DATA=true
```

- Spring은 실행 작업 디렉터리의 `.env`를 읽습니다. 아래처럼 `backend`에서 실행하는 것을 기준으로 합니다. IntelliJ의 Working directory가 저장소 루트라면 루트의 `.env`를 읽으므로 설정을 확인하세요.
- `APP_FRONTEND_URL`은 브라우저가 접속하는 주소입니다. 경로와 마지막 슬래시를 생략합니다. 기본값은 `http://localhost:5173`입니다.
- 일반 로그인만 사용한다면 `GOOGLE_CLIENT_ID`와 `GOOGLE_CLIENT_SECRET` 두 줄을 생략할 수 있습니다. Google 로그인을 사용할 때는 Google Cloud Console의 승인된 리디렉션 URI에 `http://localhost:5173/api/login/oauth2/code/google`을 등록합니다.
- `ADMIN_EMAILS`는 관리자 Google 이메일 목록(쉼표 구분)입니다.
- `DEMO_DATA=false`는 샘플 도서 초기화를 비활성화합니다. 기존 체험 계정 초기화까지 차단하는 설정은 아닙니다.
- API 키를 `VITE_` 환경변수나 프론트엔드 코드에 넣지 않습니다. `.env`와 DB 파일은 커밋하지 않습니다.

### 백엔드 실행 (터미널 1)

저장소 루트에서:

```powershell
cd backend
.\gradlew.bat bootRun
```

macOS/Linux에서는 `./gradlew bootRun`을 사용합니다. IntelliJ에서는 backend Gradle 프로젝트를 연결한 뒤 `BoogleApplication`을 실행해도 됩니다.

### 프론트엔드 실행 (터미널 2)

저장소 루트에서:

```bash
cd frontend
npm install
npm run dev
```

브라우저에서 [http://localhost:5173](http://localhost:5173)을 엽니다. [프록시를 통한 상태 확인](http://localhost:5173/api/health)과 [백엔드 직접 확인](http://localhost:8080/api/health) 모두 `OK`를 반환하면 정상입니다.

### CloudFront에서 S3와 ALB로 요청 분리

| CloudFront 동작 | 원본 | 용도 |
|---|---|---|
| `/api/*` | ALB → Spring Boot | REST API, 이미지 조회, Google 로그인과 콜백 |
| `Default (*)` | 비공개 S3 버킷 | React 화면 및 정적 파일 |

- ALB 원본의 **Origin path**는 비워 둡니다. Spring Boot가 `/api`를 이미 포함하므로 경로를 추가하거나 제거할 필요가 없습니다.
- `/api/*`는 7개 HTTP 메서드를 모두 허용하고 캐시 정책은 `CachingDisabled`로 설정합니다. 세션 쿠키와 쿼리 문자열을 전달합니다. ALB가 원본 도메인으로 요청을 받을 때는 `AllViewerExceptHostHeader`를 사용할 수 있습니다.
- EC2의 `/opt/boogle/runtime/.env`에 실제 공개 주소를 `APP_FRONTEND_URL=https://app.example.com` 형식으로 설정합니다. Google 로그인을 사용할 때는 Google에 같은 도메인의 `https://app.example.com/api/login/oauth2/code/google`을 등록합니다.
- ALB 대상 그룹의 상태 확인 경로는 `/api/health`, 성공 코드는 `200`입니다. CodeDeploy의 `ValidateService` 훅도 같은 경로를 확인합니다.

### CodePipeline에서 프론트와 백엔드 빌드 분리

기존 `team10-mini6th` 파이프라인의 Build 스테이지에서 두 작업이 같은 커밋의 `SourceArtifact`를 입력으로 받도록 설정합니다. 기존 CodeBuild 프로젝트 `team10-mini6th-pipeline`을 두 작업에서 함께 사용할 수 있습니다.

| Build 작업 | Buildspec | 출력 아티팩트 | 포함할 파일 |
|---|---|---|---|
| 기존 `Build` | [buildspec.yml](buildspec.yml) | `BuildArtifact` | `app.jar`, `appspec.yml`, CodeDeploy 실행 스크립트 |
| 추가할 `Frontend-Build` | [buildspec-frontend.yml](buildspec-frontend.yml) | `FrontendArtifact` | `frontend/dist/` 안의 `index.html`, `assets/` 등 정적 파일 |

1. **Build → 작업 추가**에서 `Frontend-Build`를 기존 작업과 병렬로 추가합니다. 이 작업에서만 **buildspec 오버라이드 정의 → buildspec 파일 사용**을 선택하고 `buildspec-frontend.yml`을 입력합니다.
2. **Deploy → 작업 추가**에서 Amazon S3 작업 `Frontend-Deploy`를 추가합니다. 입력은 `FrontendArtifact`, 버킷은 `team10-frontend`로 지정하고 **배포 전 파일 추출**을 켭니다. 파이프라인 서비스 역할에 대상 버킷의 배포 권한이 필요합니다.
3. 배포 후 버킷 루트에 `index.html`이 있고 `assets/` 아래에 빌드된 JS와 CSS가 있는지 확인합니다.

기존 Deploy 작업은 `BuildArtifact`를 S3에 업로드합니다. EC2에 배포하려면 이 아티팩트를 사용하는 CodeDeploy 작업을 별도로 연결합니다.

### H2 데이터베이스

| 항목 | 값 |
|---|---|
| JDBC URL | `jdbc:h2:file:./data/boogle;AUTO_SERVER=TRUE` |
| Driver | `org.h2.Driver` |
| User | `sa` |
| Password | 공란 |
| Hibernate | `ddl-auto: update` |

DB 파일은 실행 작업 디렉터리 기준 `data/boogle.mv.db`에 저장되며 재시작 후에도 유지됩니다. H2 Console이 활성화된 로컬 환경에서는 `http://localhost:8080/api/h2-console`에서 동일한 JDBC URL로 접속합니다. 팀원별 로컬 DB 파일은 자동으로 공유되지 않습니다.

기본 게시판은 `data.sql`로 초기화하며 중복 생성을 방지합니다. 샘플 도서 초기화는 도서가 비어 있을 때 샘플 도서 15권, 가상 독자 50명 및 평가 데이터를 생성합니다. 모든 도서를 삭제하면 재시작 시 샘플 데이터가 다시 생성될 수 있습니다.

## 6. 데이터베이스 설계

현재 구현된 Entity는 13개입니다. 팀에서 작성한 ERD 이미지와 실제 구현 관계를 나타낸 논리 ERD를 함께 제공합니다. 관계 및 선택성은 아래 논리 ERD를 기준으로 확인할 수 있습니다.

![Boogle 팀 ERD](docs/screenshots/erd.png)

```mermaid
erDiagram
    MEMBERS ||--o{ BOOKS : registers
    MEMBERS ||--o{ BOOK_LIKES : likes
    BOOKS ||--o{ BOOK_LIKES : receives
    MEMBERS ||--o{ BOOK_RATING : rates
    BOOKS ||--o{ BOOK_RATING : receives
    MEMBERS ||--o{ BOOK_REVIEWS : writes
    BOOKS ||--o{ BOOK_REVIEWS : receives
    BOARDS ||--o{ BOARD_POSTS : contains
    MEMBERS ||--o{ BOARD_POSTS : writes
    BOOKS o|--o{ BOARD_POSTS : references
    MEMBERS ||--o{ BOARD_POSTS_LIKES : likes
    BOARD_POSTS ||--o{ BOARD_POSTS_LIKES : receives
    MEMBERS ||--o{ BOARD_POSTS_COMMENTS : writes
    BOARD_POSTS ||--o{ BOARD_POSTS_COMMENTS : receives
    MEMBERS ||--o{ MEMBERS_FOLLOWS : follower
    MEMBERS ||--o{ MEMBERS_FOLLOWS : following
    MEMBERS ||--o{ NOTIFICATIONS : receives
    BOARD_POSTS ||--o{ BOARD_POSTS_IMAGES : contains
    BOARD_POSTS ||--o{ BOARD_POSTS_REPORTS : receives
    MEMBERS ||--o{ BOARD_POSTS_REPORTS : reports
```

| Entity | 주요 데이터 |
|---|---|
| Member | id, loginId, email, password, username, role, provider, providerId, createdAt, termsAgreedAt |
| Book | id, title, author, contents, category, genre, image, likeCount, rating, ratingCount, member, timestamps |
| BookLike | id, book, member, createdAt |
| BookRating | id, book, member, rating, createdAt |
| BookReview | id, book, member, contents, timestamps |
| Board | id, code, name, description, bookRequired, sortOrder, active |
| Post | id, member, board, book, notice, title, contents, category, imageUrl, hidden, likeCount, commentCount, timestamps |
| PostLike | id, post, member, createdAt |
| PostComment | id, post, member, content (DB: contents), createdAt, updatedAt |
| Follow | id, follower, following, createdAt |
| Notification | id, receiver, type, message, link, read, createdAt |
| PostImage | id, post, data, contentType, sortOrder, createdAt |
| PostReport | id, post, reporter, reason, detail, createdAt |

- 도서 표지는 BLOB으로 저장합니다. 도서·게시글 조회 응답에는 이미지 URL만 포함하고, 별도 `GET /api/books/{id}/cover` 요청으로 PNG 바이너리를 반환합니다.
- 게시글 삭제 시 관련 댓글은 외래키 CASCADE 설정으로 함께 삭제됩니다. 댓글 수정 시 updatedAt을 기록합니다.
- 좋아요와 별점은 회원별 기록을 관리하며 중복을 제한합니다.
- 도서 삭제 시 관련 좋아요·별점·리뷰를 삭제하고 연결 게시글의 도서 참조는 NULL로 처리하도록 설계했습니다.
- 회원 탈퇴 시 로그인 ID, 이메일, 비밀번호, 외부 인증 ID를 제거하고 `provider=DELETED`, 닉네임 `떠난 글벗`으로 변경합니다. 기존 활동과 PK는 유지합니다. 이후 인증 요청에서 탈퇴 회원을 차단합니다.
- `review`는 평균 별점, `reviewCount`는 별점 참여 인원입니다. 텍스트 리뷰 개수와 다릅니다.

- 일반 회원가입 시 필수 이용약관·개인정보·연령 동의를 검증하고 `termsAgreedAt`에 동의 시각을 저장합니다.
- 구독은 follower/following 조합, 신고는 post/member 조합에 유일성 제약을 적용합니다.
- 알림은 수신자와 읽음 여부에 인덱스를 적용합니다. 게시글 사진 및 신고는 게시글 삭제 시 CASCADE 처리합니다.

## 7. REST API 명세

최초 설계 API 36개를 모두 구현하고 28개를 추가하여 총 64개의 REST API를 제공합니다. HTTP 메서드와 경로의 조합을 기준으로 집계하며 Google OAuth2 시작 및 콜백 경로는 별도로 구분합니다.

- 아래 표의 Endpoint는 기본 주소 `http://localhost:8080/api` 뒤에 붙입니다. 예를 들어 `/books`의 실제 요청 경로는 `/api/books`입니다.
- 인증: `JSESSIONID` 세션 쿠키
- 요청/응답: JSON (표지 조회는 image/png, 204 응답은 본문 없음)
- 날짜: LocalDateTime 기반 ISO 형식
- 목록 전체 개수: 페이지 조회의 `X-Total-Count` 헤더
- 권한: 공개 조회 / 로그인 회원 / 작성자 또는 관리자 / 관리자

| ID | 기능 | Method | Endpoint | 권한 | 성공 | 상태 |
|---|---|---|---|---|---|---|
| AUTH-01 | 회원가입 | POST | `/auth/signup` | 비로그인 | 201 | 구현 |
| AUTH-02 | 로그인 | POST | `/auth/login` | 비로그인 | 200 | 구현 |
| AUTH-03 | 로그아웃 | POST | `/auth/logout` | 로그인 | 204 | 구현 |
| AUTH-04 | 내 정보 | GET | `/auth/me` | 로그인 | 200 | 구현 |
| BOOK-01 | 최신 도서 목록 | GET | `/books` | 모두 | 200 | 구현 |
| BOOK-02 | 도서 상세 | GET | `/books/{id}` | 모두 | 200 | 구현 |
| BOOK-03 | 도서 등록 | POST | `/books` | USER | 201 | 구현 |
| BOOK-04 | 도서 부분 수정, AI 표지 저장 | PATCH | `/books/{id}` | 본인, ADMIN | 200 | 구현 |
| BOOK-05 | 도서 삭제 | DELETE | `/books/{id}` | 본인, ADMIN | 204 | 구현 |
| BOOK-06 | 인기 도서 목록 | GET | `/books/popular` | 모두 | 200 | 구현 |
| BOOK-07 | 도서 검색 | GET | `/books/search` | 모두 | 200 | 구현 |
| BOOK-08 | 내 도서 목록 | GET | `/books/mine` | 로그인 | 200 | 구현 |
| BOOK-09 | 도서 표지 조회 | GET | `/books/{id}/cover` | 모두 | 200 | 구현 |
| LIKE-01 | 도서 좋아요 | POST | `/books/{id}/likes` | USER | 200 | 구현 |
| LIKE-02 | 도서 좋아요 취소 | DELETE | `/books/{id}/likes` | USER | 200 | 구현 |
| RATING-01 | 별점 주기, 바꾸기 | PUT | `/books/{id}/rating` | USER | 200 | 구현 |
| RATING-02 | 별점 취소 | DELETE | `/books/{id}/rating` | USER | 200 | 구현 |
| REVIEW-01 | 리뷰 목록 | GET | `/books/{id}/reviews` | 모두 | 200 | 구현 |
| REVIEW-02 | 리뷰 작성 | POST | `/books/{id}/reviews` | USER | 201 | 구현 |
| REVIEW-03 | 리뷰 수정 | PATCH | `/reviews/{id}` | 본인, ADMIN | 200 | 구현 |
| REVIEW-04 | 리뷰 삭제 | DELETE | `/reviews/{id}` | 본인, ADMIN | 204 | 구현 |
| BOARD-01 | 게시판 목록 | GET | `/boards` | 모두 | 200 | 구현 |
| BOARD-02 | 게시판 추가 | POST | `/boards` | ADMIN | 201 | 구현 |
| BOARD-03 | 게시판 수정, 숨김 | PATCH | `/boards/{id}` | ADMIN | 200 | 구현 |
| POST-01 | 게시글 목록 | GET | `/posts` | 모두 | 200 | 구현 |
| POST-02 | 인기 게시글 | GET | `/posts/popular` | 모두 | 200 | 구현 |
| POST-03 | 게시글 상세 | GET | `/posts/{id}` | 모두 | 200 | 구현 |
| POST-04 | 게시글 작성 | POST | `/posts` | USER, 공지는 ADMIN | 201 | 구현 |
| POST-05 | 게시글 수정 | PATCH | `/posts/{id}` | 본인, ADMIN | 200 | 구현 |
| POST-06 | 게시글 삭제 | DELETE | `/posts/{id}` | 본인, ADMIN | 204 | 구현 |
| POST-07 | 게시글 좋아요 | POST | `/posts/{id}/likes` | USER | 200 | 구현 |
| POST-08 | 게시글 좋아요 취소 | DELETE | `/posts/{id}/likes` | USER | 200 | 구현 |
| CMT-01 | 댓글 목록 | GET | `/posts/{id}/comments` | 모두 | 200 | 구현 |
| CMT-02 | 댓글 작성 | POST | `/posts/{id}/comments` | USER | 201 | 구현 |
| CMT-03 | 댓글 수정 | PATCH | `/comments/{id}` | 본인, ADMIN | 200 | 구현 |
| CMT-04 | 댓글 삭제 | DELETE | `/comments/{id}` | 본인, ADMIN | 204 | 구현 |
| COVER-01 | 표지 후보 2장 생성 | POST | `/covers` | 로그인 | 200 | 구현 |
| AUTH-05 | 아이디 중복 확인 | GET | `/auth/check-login-id` | 공개 | 200 | 구현 |
| MEMBER-01 | 닉네임 변경 | PATCH | `/members/me/nickname` | 로그인 | 200 | 구현 |
| MEMBER-02 | 비밀번호 변경 | PATCH | `/members/me/password` | 로그인 | 204 | 구현 |
| MEMBER-03 | 회원 탈퇴 | DELETE | `/members/me` | 로그인 | 204 | 구현 |
| MEMBER-04 | 좋아요한 도서 | GET | `/members/me/liked-books` | 로그인 | 200 | 구현 |
| MEMBER-05 | 별점을 남긴 도서 | GET | `/members/me/ratings` | 로그인 | 200 | 구현 |
| MEMBER-06 | 작성한 도서 리뷰 | GET | `/members/me/reviews` | 로그인 | 200 | 구현 |
| MEMBER-07 | 좋아요한 게시글 | GET | `/members/me/liked-posts` | 로그인 | 200 | 구현 |
| MEMBER-08 | 작성 게시글 | GET | `/members/me/posts` | 로그인 | 200 | 구현 |
| MEMBER-09 | 작성 댓글 | GET | `/members/me/comments` | 로그인 | 200 | 구현 |
| WRITER-01 | 독자 서재 | GET | `/writers/{id}` | 모두 | 200 | 구현 |
| WRITER-02 | 독자 도서 | GET | `/writers/{id}/books` | 모두 | 200 | 구현 |
| WRITER-03 | 독자 게시글 | GET | `/writers/{id}/posts` | 모두 | 200 | 구현 |
| FOLLOW-01 | 구독 | POST | `/writers/{id}/follow` | 로그인 | 200 | 구현 |
| FOLLOW-02 | 구독 취소 | DELETE | `/writers/{id}/follow` | 로그인 | 200 | 구현 |
| DISC-01 | 유사 도서 | GET | `/books/{id}/recommendations` | 모두 | 200 | 구현 |
| DISC-02 | 취향 추천 | GET | `/books/recommended` | 로그인 | 200 | 구현 |
| DISC-03 | 구독 독자의 도서 | GET | `/books/following` | 로그인 | 200 | 구현 |
| NOTI-01 | 알림 목록 | GET | `/notifications` | 로그인 | 200 | 구현 |
| NOTI-02 | 미확인 알림 수 | GET | `/notifications/unread-count` | 로그인 | 200 | 구현 |
| NOTI-03 | 알림 읽음 | PATCH | `/notifications/{id}/read` | 로그인 | 204 | 구현 |
| NOTI-04 | 전체 읽음 | PATCH | `/notifications/read-all` | 로그인 | 204 | 구현 |
| REPORT-01 | 게시글 신고 | POST | `/posts/{id}/reports` | 로그인 | 201 | 구현 |
| REPORT-02 | 신고 목록 | GET | `/reports` | ADMIN | 200 | 구현 |
| REPORT-03 | 숨김 및 복원 | PATCH | `/reports/{postId}` | ADMIN | 204 | 구현 |
| REPORT-04 | 신고 해제 | DELETE | `/reports/{postId}` | ADMIN | 204 | 구현 |
| POST-09 | 게시글 사진 조회 | GET | `/posts/images/{imageId}` | 게시글 조회 권한 | 200 | 구현 |

추가 API ID는 문서 내 기능 분류를 위한 식별자입니다.

### 주요 요청 및 응답

**회원가입 — POST /api/auth/signup**

```json
{"loginId":"reader01","password":"example-password","username":"글벗","agreeTerms":true,"agreePrivacy":true,"agreeAge":true}
```

일반 회원가입의 세 동의 항목은 모두 필수입니다. 일반 로그인은 `loginId`, `password`를 사용합니다. 회원 응답은 `id`, `loginId`, `email`, `username`, `role`, `provider`, `createdAt`을 포함하며 비밀번호는 반환하지 않습니다. Google 로그인 시작 경로는 `/api/oauth2/authorization/google`입니다.

**도서 목록 및 검색**

| 요청 예시 | 설명 |
|---|---|
| `GET /api/books?page=1&size=5` | 최신 도서 |
| `GET /api/books?category=소설&genre=SF` | 구분·장르 필터 |
| `GET /api/books/popular?size=10` | 인기 도서 |
| `GET /api/books/search?title=서점` | 제목 검색 |
| `GET /api/books/search?author=홍길동` | 저자 검색 |
| `GET /api/books/mine` | 내 도서 |

페이지는 1부터 시작하고 도서 목록 크기는 최대 100입니다. 인기 도서는 좋아요가 1개 이상인 도서만 포함하며 좋아요 수, 평균 별점, 최신순을 기준으로 정렬합니다.

**도서 등록 — POST /api/books**

```json
{
  "title": "별빛 아래의 서점",
  "author": "홍길동",
  "contents": "작은 서점에서 만난 사람들의 이야기를 담은 책입니다.",
  "category": "",
  "genre": "",
  "coverImageUrl": ""
}
```

제목 최대 50자, 저자 최대 20자, 내용 10~2000자, 구분·장르 최대 20자입니다. 표지는 선택 사항입니다. 수정은 PATCH로 변경 항목을 전달합니다. 등록·표지 변경 요청의 coverImageUrl은 PNG Data URL이며, 조회 응답은 `/api/books/1/cover?v=해시값` 형식입니다. 표지를 변경하지 않을 때는 해당 필드를 생략합니다.

**표지 조회 — GET /api/books/{id}/cover**

PNG 바이너리 응답, 표지가 없거나 도서가 없으면 404. Cache-Control은 public, max-age=31536000, immutable을 적용합니다. 이미지 변경 시 해시 기반 URL이 바뀌어 새 표지를 요청합니다.

**도서 별점 — PUT /api/books/{id}/rating**

```json
{"rating":5}
```

1~5 정수 별점을 등록하거나 변경하며 평균 별점과 참여 인원을 재계산합니다. 리뷰는 `content` 필드로 최대 500자를 작성합니다.

**게시글 목록 및 좋아요**

- `GET /api/posts?board=FREE&page=1&size=10`
- `GET /api/posts?board=FREE&searchType=title&keyword=서점`
- 사진은 `/api/posts/images/{imageId}`로 조회합니다. 글을 수정할 때 유지할 사진은 응답의 `images`에 있는 주소를 그대로 보냅니다.
- 게시판 코드: `FREE`, `RECOMMEND`, `REPORT`. 도서 추천과 독후감은 도서 선택이 필요합니다.
- 게시글 제목 최대 200자, 내용 최대 5000자. 공지는 관리자만 작성할 수 있습니다.
- 상세 응답은 `liked`에 로그인 회원의 실제 좋아요 상태를 반환합니다. 목록 응답의 `liked`는 현재 개인 상태를 조회하지 않습니다. 인기 게시글은 활성 게시판의 공지가 아닌 글 중 좋아요와 댓글 수 합계가 1 이상인 글만 포함하며, 합계 내림차순 및 최신순으로 정렬합니다.
- 좋아요 취소 기록이 없어도 게시글 DELETE likes는 200을 반환합니다. 도서 좋아요 취소는 기록이 없으면 404를 반환하는 정책입니다.

```json
{"postId":1,"likeCount":12,"liked":false}
```

**게시글 댓글**

- 조회는 공개이며 작성은 로그인 필수입니다. 비활성 게시판의 조회·작성은 관리자 외에는 제한합니다.
- 작성·수정 요청: `{"content":"댓글 내용"}` (공백 제외 필수, 최대 500자).
- 수정·삭제는 작성자 또는 관리자만 가능합니다. 목록은 작성 시간 및 ID 오름차순입니다.
- 응답: id, postId, memberId, memberName, content, createdAt, updatedAt.
- 작성·삭제 시 게시글 잠금과 집계 쿼리로 댓글 수를 갱신합니다. 삭제는 204를 반환합니다.

**내 도서 활동 조회**

`GET /api/members/me/liked-books?page=1`, `/api/members/me/ratings?page=1`, `/api/members/me/reviews?page=1`은 로그인 회원의 활동을 최신순으로 조회합니다. 페이지당 10개이며 `X-Total-Count`를 반환합니다. 좋아요·별점 목록은 BookResponse, 리뷰 목록은 id, bookId, bookTitle, content, createdAt, updatedAt을 반환합니다. 마이페이지의 각 활동 탭과 연동되며 항목 선택 시 해당 도서 또는 게시글 상세로 이동합니다. 게시글 좋아요·작성 글·작성 댓글도 동일한 페이지네이션 방식으로 조회합니다.

**회원 정보 변경**

| API | 요청 필드 |
|---|---|
| PATCH /api/members/me/nickname | username |
| PATCH /api/members/me/password | currentPassword, newPassword |
| DELETE /api/members/me | confirm (일반 회원 비밀번호, Google 회원 닉네임) |

### 공통 오류 응답

```json
{"message":"로그인이 필요합니다."}
```

| 상태 코드 | 의미 |
|---|---|
| 400 | 입력값 또는 요청 형식 오류 |
| 401 | 로그인 필요 또는 인증 실패 |
| 403 | 권한 부족 |
| 404 | 대상 없음 |
| 405 | 지원하지 않는 HTTP 메서드 |
| 409 | 중복 또는 데이터 충돌 |
| 415 | 지원하지 않는 미디어 유형 |
| 500 | 서버 내부 오류 |
| 502 | 외부 이미지 생성 API 오류 |
| 503 | 이미지 생성 API 키 미설정 등 서비스 이용 불가 |

## 8. AI 표지 생성

```mermaid
sequenceDiagram
    actor U as 사용자
    participant F as React
    participant B as Spring Boot
    participant A as OpenAI
    participant D as H2
    U->>F: 제목·저자·내용 입력
    F->>B: POST /api/covers
    B->>B: 로그인 및 입력 검증, 프롬프트 구성
    B->>A: Images API 호출
    A-->>B: Base64 이미지 후보 2장
    B-->>F: images 배열 (Data URL)
    U->>F: 표지 1장 선택
    F->>B: POST /api/books 또는 PATCH /api/books/id
    B->>D: 선택 표지 BLOB 저장
    F->>B: GET /api/books/id
    B-->>F: 표지 조회 URL 포함 JSON
    F->>B: GET /api/books/id/cover
    B-->>F: PNG 이미지 및 캐시 헤더
```

| 항목 | 설정 |
|---|---|
| model | gpt-image-2 |
| n | 2 |
| size | 1024x1536 |
| quality | low |
| output_format | png |
| 그림체 | 수채화 기본, 구분·장르별 분위기 조정 |

`CoverPromptBuilder`가 프롬프트를 구성하고 `CoverService`가 RestClient로 호출합니다. `POST /api/covers`는 로그인 회원만 사용할 수 있으며 성공 응답은 `{"images":["data:image/png;base64,...","data:image/png;base64,..."]}` 형태입니다. 생성 요청마다 비용이 발생할 수 있습니다.

### 취향 기반 추천 알고리즘

`RecommendationService`는 좋아요와 4점 이상 별점을 긍정적 선호 신호로 활용하는 협업 필터링 방식입니다. 동일 독자의 중복 선호는 집합으로 통합합니다.

- **유사 도서 추천:** 두 도서를 선호한 독자 집합의 교집합 크기를 각 집합 크기의 곱의 제곱근으로 나누어 유사도를 계산합니다. 후보가 부족하면 동일 구분 및 인기 도서로 보완합니다.
- **개인 맞춤 추천:** 사용자가 선호한 도서와 겹치는 독자에게 공통 선호 도서 수만큼 가중치를 부여합니다. 후보 도서별 가중치 합을 해당 도서 선호 독자 수의 제곱근으로 나누어 순위를 산출합니다. 이미 선호한 도서와 본인 등록 도서는 제외합니다.
- **구독 기반 발견:** 구독한 독자가 등록한 최신 도서를 홈에서 조회합니다.

```mermaid
flowchart LR
    A[좋아요 및 높은 별점] --> B[독자별 선호 집합]
    B --> C[공통 선호 기반 유사도]
    B --> D[이웃 독자 가중치]
    C --> E[도서 상세 추천]
    D --> F[홈 맞춤 추천]
```

### 커뮤니티 확장 설계

| 기능 | 구현 방식 |
|---|---|
| 독자 구독 | 회원 간 관계 Entity와 중복 구독 제한 |
| 활동 알림 | 수신자별 알림 저장, 읽음 상태 관리, 관련 페이지 링크, 주기적 조회 |
| 신고 관리 | 신고 사유 및 상세 내용 저장, 중복 신고 제한, 누적 5건 이상 자동 숨김, 관리자 처리 |
| 게시글 사진 | 최대 5장, 장당 3MB 제한, BLOB 저장 및 별도 이미지 API |
| 임시저장 | 브라우저 localStorage 기반 작성 내용 보존 |
| 게시판 관리 | 관리자 마이페이지에서 게시판 생성·수정·숨김·순서 변경 |

### 로딩 UX 및 PWA

- 공통 Skeleton 컴포넌트 8종으로 도서·게시글·독자 서재 등의 로딩 상태를 표현합니다. CSS 애니메이션과 접근성 속성을 적용합니다.
- Boogle 전용 SVG 파비콘과 앱 아이콘을 적용합니다.
- Web App Manifest의 standalone 설정으로 지원 브라우저에서 앱 설치를 지원합니다.
- Service Worker는 앱 셸 및 정적 리소스를 캐싱하고, 탐색 요청 실패 시 캐시된 셸 또는 연결 안내를 제공합니다. 설치 및 Service Worker는 HTTPS 또는 localhost 환경을 기준으로 합니다. 온라인 API 데이터의 오프라인 사용을 보장하지 않습니다.

## 9. 주요 화면

4·5차 프로젝트를 통합한 서비스의 실제 사용 화면입니다. 개발 과정에서 촬영한 화면으로 일부 문구는 최종 버전과 다를 수 있습니다.

### 9.1 서비스 인트로

![서비스 인트로](docs/screenshots/01_intro.png)

### 9.2 도서 탐색

<table>
  <tr><th width="50%">메인 도서 목록</th><th width="50%">도서 상세</th></tr>
  <tr><td valign="top"><img src="docs/screenshots/02_home.png" alt="메인 도서 목록" width="100%"></td><td valign="top"><img src="docs/screenshots/03_book_detail.png" alt="도서 상세" width="100%"></td></tr>
</table>

### 9.3 AI 표지 생성 및 도서 등록

<table>
  <tr><th width="50%">AI 표지 생성</th><th width="50%">도서 리뷰</th></tr>
  <tr><td valign="top"><img src="docs/screenshots/04_register.png" alt="AI 표지 생성" width="100%"></td><td valign="top"><img src="docs/screenshots/05_book_reviews.png" alt="도서 리뷰" width="100%"></td></tr>
</table>

### 9.4 개인화 추천

<table>
  <tr><th width="50%">함께 좋아한 책</th><th width="50%">취향 맞춤 책</th></tr>
  <tr><td valign="top"><img src="docs/screenshots/06_related_books.png" alt="함께 좋아한 책" width="100%"></td><td valign="top"><img src="docs/screenshots/07_recommendation.png" alt="취향 맞춤 책" width="100%"></td></tr>
</table>

### 9.5 독서 커뮤니티 · 북적북적

<table>
  <tr><th width="50%">북적북적 게시판</th><th width="50%">게시글 상세</th></tr>
  <tr><td valign="top"><img src="docs/screenshots/08_community.png" alt="북적북적 게시판" width="100%"></td><td valign="top"><img src="docs/screenshots/09_post_detail.png" alt="게시글 상세" width="100%"></td></tr>
</table>

### 9.6 커뮤니티 상호작용

<table>
  <tr><th width="50%">게시글 댓글 및 반응</th><th width="50%">활동 알림</th></tr>
  <tr><td valign="top"><img src="docs/screenshots/10_post_comments.png" alt="게시글 댓글 및 반응" width="100%"></td><td valign="top"><img src="docs/screenshots/11_notification.png" alt="활동 알림" width="100%"></td></tr>
</table>

### 9.7 독자 서재 및 구독

<table>
  <tr><th width="50%">독자 서재</th><th width="50%">구독한 독자의 새 책</th></tr>
  <tr><td valign="top"><img src="docs/screenshots/12_reader_library.png" alt="독자 서재" width="100%"></td><td valign="top"><img src="docs/screenshots/13_following_books.png" alt="구독한 독자의 새 책" width="100%"></td></tr>
</table>

### 9.8 회원 및 관리자 기능

<table>
  <tr><th width="50%">마이페이지</th><th width="50%">관리자 게시판 관리</th></tr>
  <tr><td valign="top"><img src="docs/screenshots/14_mypage.png" alt="마이페이지" width="100%"></td><td valign="top"><img src="docs/screenshots/15_admin.png" alt="관리자 게시판 관리" width="100%"></td></tr>
</table>

### 9.9 인증 및 사용자 경험

<table>
  <tr><th width="50%">로그인</th><th width="50%">스켈레톤 UI</th></tr>
  <tr><td valign="top"><img src="docs/screenshots/16_login.png" alt="로그인" width="100%"></td><td valign="top"><img src="docs/screenshots/17_skeleton.png" alt="스켈레톤 UI" width="100%"></td></tr>
</table>

## 10. 폴더 구조

```text
Boogle/
├── README.md
├── docs/
│   └── screenshots/
│       ├── erd.png
│       └── 01_intro.png ~ 17_skeleton.png
├── frontend/
│   ├── package.json
│   ├── vite.config.js
│   ├── public/
│   │   ├── boogle.svg
│   │   ├── manifest.webmanifest
│   │   └── sw.js
│   └── src/
│       ├── App.jsx
│       ├── App.css
│       ├── api.js
│       ├── authApi.js
│       ├── constants.js
│       └── components/
│           ├── layout/
│           ├── common/
│           └── pages/
└── backend/
    ├── build.gradle
    ├── gradlew.bat
    └── src/
        ├── main/
        │   ├── java/com/boogle/app/
        │   │   ├── BoogleApplication.java
        │   │   ├── config/
        │   │   ├── controller/
        │   │   ├── dto/
        │   │   ├── entity/
        │   │   ├── exception/
        │   │   ├── repository/
        │   │   └── service/
        │   └── resources/
        │       ├── application.yaml
        │       ├── data.sql
        │       └── demo/
```

## 11. 주요 설계 결정 및 개선

| 문제 | 적용한 설계 |
|---|---|
| 새로고침 후 평가 중복 가능 | 회원별 좋아요·별점 기록 및 유일성 제약 |
| 집계값 동시 수정 | 트랜잭션, 비관적 락, 집계 쿼리 |
| 서버 재시작 시 데이터 소실 | H2 File 모드 |
| 표지 생성 서버 분리 | Spring Boot로 AI 호출 통합 |
| API 키 노출 위험 | 백엔드 환경변수 관리 |
| 탈퇴 시 외래키 관계 손상 | 개인정보 제거 및 회원 PK 유지 |
| 탈퇴 회원의 다른 세션 접근 | 인증 시 DELETED 검사 및 세션 속성 제거 |
| 오류 응답 불일치 | 공통 예외 처리 및 프론트 오류 안내 |
| 목록 JSON에 대용량 Base64 포함 | 이미지 전용 API 및 PNG 바이너리 응답 (#33) |
| 표지 반복 다운로드 | 이미지 해시 기반 URL 및 365일 캐시 (#33) |
| 게시글 연관 데이터 추가 조회 | EntityGraph 적용 (#33) |
| 반응 없는 글의 인기 목록 노출 | 좋아요와 댓글 합계 1 이상 조건 (#31, #33) |
| 반응 없는 도서의 인기 목록 노출 | 좋아요 1개 이상 조건 (#36) |
| 좋아요 응답 대기 | 낙관적 UI 업데이트 및 실패 시 롤백 (#34) |
| 상세 화면 공유 및 탐색 상태 | 상세 URL, 도서 링크 복사, NotFound, 탭 제목, 검색·페이지 URL 관리 (#34) |
| 내 도서 활동 조회 | 로그인 기반 조회 API 및 페이지네이션 (#36) |
| 댓글 권한 및 집계 | 작성자·관리자 권한 검증, 트랜잭션 및 비관적 락 (#37) |
| Footer CSS 구문 오류 | 닫는 중괄호 및 중복 스타일 정리 (#28) |
| 게시글 좋아요 화면 상태만 변경 | 서버 등록·취소 API 및 상세 liked 연동 (#32) |
| 반복 UI 코드 | LikeButton, ConfirmModal 등 공통 컴포넌트 재사용 |
| 개인 활동 탐색 | 마이페이지 7개 활동 탭 및 페이지네이션 (#40) |
| 로그인 초기 화면 | 인증 확인 후 인트로 및 헤더 표시 (#43) |
| 독서 취향 발견 | 협업 필터링 및 구독 기반 추천 (#44) |
| 커뮤니티 운영 | 신고 집계, 자동 숨김 및 관리자 신고 관리 (#44) |
| 게시글 작성 편의 | 이미지 첨부 및 임시저장 (#44) |
| 회원가입 동의 이력 | 필수 동의 검증 및 동의 시각 저장 (#46) |
| 운영 편의 | 관리자 게시판 관리 화면 및 댓글 알림 (#47) |
| 로딩 중 화면 변화 | 공통 스켈레톤 UI (#48) |
| 서비스 브랜드 및 설치 | 전용 파비콘, PWA Manifest 및 Service Worker (#49, #50) |

## 12. 역할 분담

### 4차 — 프론트엔드 및 AI 표지 생성 서비스 개발

| 이름 | 주요 담당 업무 |
|---|---|
| 정하람 | App 기반 화면 전환 및 공통 레이아웃, Header·HamburgerMenu·ServiceGuideModal 구현, 도서 목록 카드 초기 구현, 도서 조회·검색 API 연동, 프로젝트 통합 및 Merge 관리 |
| 김재기 | 프로젝트 초기 구조 구성, 홈 화면, 검색 및 검색 결과, 카테고리·장르 필터, 인기 도서 및 도서 목록·카드, Footer, 공통 CSS·반응형 디자인, 사용자 안내 및 완료 알림, README 정리 |
| 고승현 | 도서 상세 화면(BookDetail) 및 API 연동, 좋아요(LikeButton)와 별점(StarRating) 구현, 좋아요·별점 데이터 갱신 로직, 도서 수정·삭제 진입 및 삭제 확인 UI |
| 양경모 | 도서 등록·수정 공용 폼(BookForm), 표지 선택 UI(CoverPicker), AI 표지 생성 서버 및 폼 연동, 도서 등록·수정·삭제 API 연결, 장르별 화풍 적용 |
| 박영민 | OpenAI 이미지 생성 API 초기 연동(openai.js), 도서 정보·카테고리·장르별 화풍 및 분위기 기반 프롬프트 설계, 표지 후보 2장 생성 및 Base64 이미지의 Data URL 변환, AI 표지 생성 이용 요금 안내 UI |

### 5차 — 풀스택 서비스 확장 및 통합 개발

| 이름 | 주요 담당 업무 |
|---|---|
| 고승현 | PM, API·ERD 설계 검토, 개발 일정 및 역할 관리, PR 코드 리뷰, 충돌 조율, 프로젝트 통합 관리, 기술 문서 작성, Boogle 전용 파비콘 적용 |
| 박영민 | 일반 회원가입 및 로그인, Google OAuth 2.0 인증, 세션 관리, 로그아웃, 로그인·회원가입 UI, 회원 정보 수정, 비밀번호 변경, 회원 탈퇴, 마이페이지 및 개인 활동 조회 화면 연동, 회원가입 필수 약관 동의 및 동의 이력 관리 |
| 양경모 | 도서 CRUD, 검색 및 조회, 인기 도서, 도서 좋아요, 별점, 리뷰 CRUD, 개인 도서 활동 조회 API |
| 김재기 | 게시판 및 게시글 CRUD, 백엔드 연동, DB 초기화, 공통 예외 처리, AI 표지 생성 백엔드 통합, 조회 성능 개선, 상세 URL 라우팅, 독자 서재, 구독, 알림, 도서 추천, 신고, 사진 첨부 및 임시저장, 관리자 게시판 관리, PWA 설치 지원, 이용 안내 및 Footer 개선 |
| 정하람 | 게시글 좋아요 및 취소, 댓글 CRUD, 게시글 상세 화면 연동, 햄버거 메뉴 및 홈 화면 UX 개선, 댓글 알림 연동, 공통 스켈레톤 UI |

역할 분담은 4차 프로젝트의 주요 PR 및 개발 이력과 5차 프로젝트의 API 설계서 및 주요 PR을 기준으로 정리했습니다.

## 13. 테스트 및 협업

팀은 개발 과정에서 API 동작, 화면 연동 및 주요 기능 테스트를 수행하고 완료했습니다. 프론트엔드 빌드는 `frontend` 디렉터리에서 `npm run build`로 실행합니다.

협업은 기능 브랜치 → Pull Request → 코드 리뷰 → main 통합 방식으로 진행합니다.

### 협업 및 코드 리뷰 원칙

- 최초 API 설계서의 담당 기능을 기준으로 작업합니다.
- 다른 담당자의 기능이나 공통 파일 수정이 필요하면 변경 목적과 영향 범위를 담당자 및 PM에게 사전 공유합니다.
- PR 검토 시 담당 범위 외 수정, 열린 PR 간 중복 개발, 기존 기능 및 테스트 삭제 여부를 확인합니다.
- 최신 main을 반영하고 충돌 해결 시 양쪽의 필요한 기능을 보존합니다.

## 14. 개발 이력 및 구현 현황

[전체 Pull Request 이력](https://github.com/rhtmdgus/Boogle/pulls?q=is%3Apr)

4차 프론트엔드 기반에서 5차 풀스택 서비스로 확장하며 기능별 PR을 통합했습니다.

| PR | 반영 내용 |
|---|---|
| #1~4 | 게시판·게시글 기반, CORS 및 프론트 연동 |
| #5~9 | 도서 조회·BLOB 저장, Google 인증, 세션 조회·로그아웃, 도서 CRUD |
| #10, #12~15 | 로그인 UI, 도서 좋아요·별점·리뷰 및 목록 API 연동 |
| #17~22 | 일반 인증, 영상 인트로, 게시판 초기화, 회원가입, 공통 확인 모달 |
| #23~25 | 게시글 좋아요, 예외 처리, AI 표지 생성 Spring 이전 |
| #26~28 | H2 영구 저장, 샘플 데이터, Footer 및 게시글 상세 UI 개선 |
| #29~30 | 마이페이지, 회원 탈퇴 및 기존 세션 차단 |
| #31~33 | 인기 게시글 조건, 좋아요 취소 및 UI 연동, 표지 전송·조회 성능 개선 |
| #34 | 상세 URL, 공유, NotFound, 낙관적 좋아요, 탐색 상태 관리 |
| #36 | 내 도서 활동 조회 API, 인기 도서 기준 변경 |
| #37 | 댓글 CRUD API 및 화면 연동 |
| #40 | 마이페이지 7개 활동 탭 및 조회 API 연동 |
| #41 | 블랙톤 디자인 적용 |
| #43 | 햄버거 메뉴 및 로그인 홈 화면 개선 |
| #44 | 독자 서재, 구독, 알림, 신고, 취향 추천, 사진 첨부 및 임시저장 |
| #45 | 기술 문서 및 README 개선 |
| #46 | 필수 약관 동의 및 동의 이력 관리 |
| #47 | 관리자 게시판 관리, 댓글 알림, 마이페이지 탭 개선 |
| #48 | 공통 스켈레톤 UI |
| #49 | Boogle 전용 파비콘 |
| #50 | 게시글 연관 도서 이동, PWA 설치 지원, 이용 안내 개선 |
| #51 | 교육용 비상업 프로젝트 Footer 문구 적용 |

## 15. 프로젝트 성과

- React 기반 도서관리 화면을 Spring Boot 및 관계형 데이터베이스와 연결한 풀스택 서비스로 발전시켰습니다.
- 최초 설계 36개 REST API를 구현하고 28개를 확장하여 총 64개 API를 구성했습니다.
- 생성형 AI 표지 제작과 사용자 행동 기반 협업 필터링을 결합했습니다.
- 회원별 활동, 구독, 알림, 신고 관리로 독서 커뮤니티의 상호작용을 확장했습니다.
- 이미지 전용 API, 캐싱, 공통 컴포넌트, 트랜잭션 및 권한 검증을 적용했습니다.

**나의 이야기를, 다른 이들과 함께. — 부글 (Boogle)**
