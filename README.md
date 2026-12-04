# javaboard

Java 25 및 Spring Boot 4.0.0 기반 커뮤니티/게시판 백엔드 프로젝트입니다.
개발은 PostgreSQL 기준으로 진행하며, 추후 MariaDB/MySQL 이관을 고려해 표준 JPA 매핑과 환경변수 기반 구성을 유지합니다.

## 기술 스택
- Java 25, Spring Boot 4.0.0, Spring Data JPA (Hibernate 7.1.8)
- Spring Session JDBC (세션은 PostgreSQL `SPRING_SESSION` 테이블에 저장)
- Database: PostgreSQL (1차), MariaDB / MySQL (이관 대상)

## 환경변수 및 실행
src/main/resources/application.yml은 아래 환경변수를 사용합니다.

- SPRING_DATASOURCE_URL (기본값: jdbc:postgresql://127.0.0.1:5432/app_db)
- SPRING_DATASOURCE_USERNAME (기본값: app_user)
- SPRING_DATASOURCE_PASSWORD
- JAVABOARD_STORAGE_TIME_ZONE (선택, 기본값: Asia/Seoul) — DB `TIMESTAMP` 컬럼에 저장하는 시각의 시간대. 서버 시간대와 무관하며, 잘못된 시간대 ID면 기동이 실패합니다. 데이터가 있는 DB에서 바꾸면 기존 행을 먼저 변환해야 합니다.
- SNS 로그인(선택, 값이 있는 SNS만 로그인·가입 화면에 버튼이 나옴). 각 SNS 개발자 콘솔에 콜백 주소 `<사이트 주소>/login/oauth2/code/<naver|kakao|google|apple>`를 등록합니다. 값은 `.env`나 환경변수로만 넣고 문서·코드에 적지 마세요.
  - 네이버: JAVABOARD_OAUTH_NAVER_CLIENT_ID, JAVABOARD_OAUTH_NAVER_CLIENT_SECRET
  - 카카오: JAVABOARD_OAUTH_KAKAO_CLIENT_ID(REST API 키), JAVABOARD_OAUTH_KAKAO_CLIENT_SECRET — 이메일은 카카오 비즈 앱의 `account_email` 동의 항목이 있어야 받을 수 있고, 없으면 가입 때 회원이 입력
  - 구글: JAVABOARD_OAUTH_GOOGLE_CLIENT_ID, JAVABOARD_OAUTH_GOOGLE_CLIENT_SECRET
  - 애플: JAVABOARD_OAUTH_APPLE_CLIENT_ID(Services ID), JAVABOARD_OAUTH_APPLE_TEAM_ID, JAVABOARD_OAUTH_APPLE_KEY_ID, JAVABOARD_OAUTH_APPLE_PRIVATE_KEY_PATH(Sign in with Apple 키 `.p8` 파일 경로). 애플은 https 콜백 주소만 허용

빈 PostgreSQL DB를 준비한 뒤 앱을 기동하면 Flyway가 `src/main/resources/db/migration`의
마이그레이션을 적용하고, Hibernate가 스키마를 검증합니다(`ddl-auto=validate`).
스키마의 유일한 기준은 이 마이그레이션이며, 이후 스키마 변경은 새 버전의 마이그레이션으로 추가합니다.

```sh
SPRING_DATASOURCE_PASSWORD=your_password ./gradlew bootRun
```

예전 `schema.sql`(현재 삭제됨)로 생성한 DB를 전환할 때는 먼저 백업하고 실제 스키마가 V1과 일치하는지
확인한 뒤 Flyway에서 버전 `1`로 명시적으로 baseline 하세요. 자동 baseline은 사용하지 않습니다.

## API 문서

DB를 준비한 뒤 웹 모드(`./gradlew bootRun`)로 기동하면 [Swagger UI](http://localhost:8080/swagger-ui.html)에서
문서를 볼 수 있습니다. OpenAPI JSON은 `/v3/api-docs`에 있습니다.
운영 프로필(`SPRING_PROFILES_ACTIVE=prod`)에서는 Swagger UI와 API 문서를 끕니다.

브라우저에서 [관리자 화면](http://localhost:8080/login)에 DB 관리자 계정으로 로그인하면
[대시보드](http://localhost:8080/admin/dashboard)로 이동합니다. 대시보드에서 설정 수, 감사 로그 요약, 최근 감사 로그를 확인할 수 있습니다.
[사이트 설정 관리](http://localhost:8080/admin/settings)에서는 설정을 조회·추가·수정하고,
[감사 로그](http://localhost:8080/admin/audit-logs)에서는 관리자 작업과 인증·인가 실패 이력을 최신순으로 볼 수 있습니다.
화면은 로그인 세션을 사용하고 저장 요청에 CSRF 토큰을 자동으로 붙입니다.

`GET /api/admin/settings`는 `ROLE_ADMIN` 또는 `ROLE_SUPER_ADMIN`이 있는 계정에만 저장된 사이트 설정을 반환합니다.
HTTP Basic 인증에는 `users.username`과 `users.password_hash`에 대응하는 비밀번호를 사용합니다.
운영 DB에 `ACTIVE` 상태의 사용자(접두사 없는 BCrypt 해시)와, 해당 사용자를 참조하는 활성 `admin_users` 행을 등록하세요.
기본 관리자 계정은 자동 생성하지 않습니다. 활성 일반 사용자나 관리자 등록이 비활성화된 사용자가 관리자 API에 접근하면 `403`을 반환합니다.

`PUT /api/admin/settings`는 같은 관리자 권한으로 설정 하나를 수정하거나 등록합니다. JSON 본문에
`settingKey`, `settingValue`, `valueType`과 선택 항목인 `description`을 보냅니다.
키는 앞뒤 공백을 제거하고 영문을 소문자로 변환합니다. 정규화된 키는 영문 소문자 또는 숫자로 시작해야 하며, 이후에는 영문 소문자·숫자·`._-`만 허용합니다. 값 유형은 `STRING`, `BOOLEAN`, `NUMBER`, `JSON` 중 하나여야 합니다.
`settingValue`는 최대 10,000자입니다. `description`의 앞뒤 공백은 제거하며, 기존 설정을 수정할 때 설명을 생략하거나 `null`, 빈 문자열 또는 공백만 보내면 기존 설명을 유지합니다.
직접 HTTP 요청을 보낼 때는 먼저 GET 응답에서 받은 `XSRF-TOKEN` 쿠키를 유지하고,
PUT 요청의 `X-XSRF-TOKEN` 헤더에도 같은 값을 보내세요. Swagger UI는 이 헤더를 자동으로 보냅니다.

성공한 설정 PUT은 설정과 같은 트랜잭션에서 `admin_access_logs`에 기록됩니다.
인증된 계정의 `user_id`와 `admin_user_id`를 저장하고, 관리자 이름은 `detail`에 기록합니다.
IP는 서버가 관측한 접속 주소를 사용하며, 설정 값은 감사 로그에 남기지 않습니다.
폼 로그인·Basic 인증 실패와 API·관리자 화면 접근 거부(인증 필요, 권한 부족, CSRF 거부)는
`success=false`로 별도 트랜잭션에 기록됩니다. 실패 행에는 정해진 작업 유형과 경로, 실패 사유 코드, IP,
User-Agent만 남기며 계정명, 자격 증명, 요청 본문 및 쿼리 문자열은 기록하지 않습니다.
설정 유효성 검사 같은 일반 API 처리 실패는 이 감사 범위에 포함되지 않습니다.

## 문서 안내
- AGENTS.md, CLAUDE.md: 코딩/작업 원칙 및 AI 코딩 도구 협업 가이드
- docs/WORK_GUIDE.md: 작업 단위 및 완료 기준
- docs/ARCHITECTURE.md: 아키텍처 및 패키지 구조
- docs/DB_DESIGN.md: 17개 테이블 설계 및 DB 이관 기준
- docs/DOMAIN_RULES.md: 도메인 핵심 규칙
