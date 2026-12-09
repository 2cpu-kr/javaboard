# javaboard

Java 25 및 Spring Boot 4.0.0 기반 커뮤니티/게시판 백엔드 프로젝트입니다.
개발은 PostgreSQL 기준으로 진행하며, 추후 MariaDB/MySQL 이관을 고려해 표준 JPA 매핑과 환경변수 기반 구성을 유지합니다.

## 기술 스택
- Java 25, Spring Boot 4.0.0, Spring Data JPA (Hibernate 7.1.8)
- Spring Session JDBC (세션은 PostgreSQL `SPRING_SESSION` 테이블에 저장)
- Database: PostgreSQL (1차), MariaDB / MySQL (이관 대상)

## 설치

소스를 받아 설치하는 방법은 **[INSTALL.md](INSTALL.md)**에 순서대로 있습니다. 환경 설정 샘플은 `.env.bak`(가짜 값)입니다.

화면을 내 사이트에 맞게 바꾸는 방법(기본 파일은 고치지 않고 `custom/` 폴더에 복사해 고침)은 **[DEVELOPMENT.md](DEVELOPMENT.md)**에 있습니다.

1. 준비물: JDK 25, PostgreSQL. Node.js는 필요 없습니다.
2. DB와 `.env`를 준비합니다.
3. `./gradlew bootRun`으로 실행합니다.
4. 첫 슈퍼 관리자를 DB에 넣습니다.
5. 운영 배포(jar, systemd, HTTPS 프록시, 방화벽), 백업·복원, 운영 전환(Live) 절차, 업데이트와 실패 때 되돌리기

빠른 시작(개발용, DB와 `.env`가 준비된 상태):

```bash
git clone https://github.com/2cpu-kr/javaboard.git
```

```bash
cd javaboard && ./gradlew bootRun
```

## 환경변수 및 실행

환경변수 전체와 운영 설정은 [INSTALL.md](INSTALL.md) "4. 환경 설정"(값 작성 규칙 포함)과 "8. 운영 서버 배포"에도 정리되어 있습니다. 운영 전환 절차, 백업·복원, 업데이트 실패 때 되돌리기도 INSTALL.md에 있습니다.

`src/main/resources/application.yml`은 아래 환경변수를 사용합니다.
값은 프로젝트 루트의 `.env`나 서버 환경변수로 넣습니다.

| 환경변수 | 필수 | 기본값 | 설명 |
|---|---|---|---|
| `SPRING_DATASOURCE_URL` | | `jdbc:postgresql://127.0.0.1:5432/app_db` | DB 주소 |
| `SPRING_DATASOURCE_USERNAME` | | `app_user` | DB 계정 |
| `SPRING_DATASOURCE_PASSWORD` | 필수 | | DB 비밀번호 |
| `JAVABOARD_STORAGE_TIME_ZONE` | | `Asia/Seoul` | DB에 저장하는 시각의 시간대 (아래 참고) |
| `JAVABOARD_OAUTH_*` | | | SNS 로그인 키 ([SNS 로그인 설정](#sns-로그인-설정) 참고) |
| `JAVABOARD_OTP_ENCRYPTION_KEY` | | | 관리자 OTP 비밀값 암호화 키, `openssl rand -base64 32` ([관리자 OTP 설정](#관리자-otp-설정) 참고) |
| `JAVABOARD_OTP_DISABLED` | | `false` | `true`면 OTP 확인을 모두 건너뜀(비상용) |
| `JAVABOARD_CUSTOM_DIR` | | `./custom` | 내 사이트 화면 폴더: 같은 경로의 템플릿·`/site-ui` 파일이 기본 파일 대신 쓰임(관리자 화면 제외, [DEVELOPMENT.md](DEVELOPMENT.md)) |
| `JAVABOARD_BANNER_UPLOAD_DIR` | | `./data/banners` | 배너 이미지를 저장하는 폴더 (서버 여러 대면 공유 저장소, 백업 대상) |
| `JAVABOARD_LEVEL_ICON_DIR` | | `./data/level-icons` | 회원 레벨 아이콘을 저장하는 폴더 (서버 여러 대면 공유 저장소, 백업 대상) |
| `JAVABOARD_PRESENCE_STORE` | | `db` | 현재 접속자를 두는 곳: `db`(`current_visitors` 테이블) 또는 `redis` |
| `SPRING_DATA_REDIS_HOST` / `_PORT` / `_PASSWORD` | | `127.0.0.1` / `6379` / | `JAVABOARD_PRESENCE_STORE=redis`일 때만 사용하는 Redis 서버 |

`JAVABOARD_STORAGE_TIME_ZONE` 참고:

- DB `TIMESTAMP` 컬럼에 저장하는 시각의 시간대이며, 서버 시간대와 무관합니다.
- 잘못된 시간대 ID면 기동이 실패합니다.
- 데이터가 있는 DB에서 바꾸면 기존 행을 먼저 변환해야 합니다.

### 실행

빈 PostgreSQL DB를 준비한 뒤 앱을 기동하면:

1. Flyway가 `src/main/resources/db/migration`의 마이그레이션을 적용하고,
2. Hibernate가 스키마를 검증합니다(`ddl-auto=validate`).

스키마의 유일한 기준은 이 마이그레이션입니다. 이후 스키마 변경은 새 버전의 마이그레이션으로 추가합니다.

```sh
./gradlew bootRun
```

> 예전 `schema.sql`(현재 삭제됨)로 생성한 DB를 전환할 때는
> 먼저 백업하고 실제 스키마가 V1과 일치하는지 확인한 뒤,
> Flyway에서 버전 `1`로 명시적으로 baseline 하세요. 자동 baseline은 사용하지 않습니다.

## 테스트

테스트는 메모리 H2 DB에서 실행되어 PostgreSQL과 `.env`가 필요 없습니다. `.env`를 읽어 들인 셸에서는 테스트를 실행하지 마세요(`TestDatabaseGuard`가 H2가 아닌 DB를 막지만, 실제 DB가 지워질 수 있습니다).

변경한 부분에 관련된 테스트만 실행하는 것이 기본입니다.

- 바뀐 클래스의 테스트
- 바뀐 화면(템플릿)을 그리는 웹 테스트
- 변경에 걸리는 규칙 검사 테스트(예: CSP 검사 `TemplateContentSecurityPolicyTest`, 새 설정이면 `SiteSettingAdminControllerTest`, 새 감사 작업이면 `V11SplitAuditLogsTest`)

```sh
./gradlew test --tests '*PolicyConsentWebTest' --tests '*MemberSelfServiceWebTest'
```

전체 테스트는 보안 설정·마이그레이션·공통 기반 코드처럼 영향이 넓은 변경에만 실행합니다.

```sh
./gradlew test
```

브라우저 테스트(바뀐 화면만, 처음 한 번 `./gradlew playwrightInstall`)와 실제 PostgreSQL 마이그레이션 테스트(마이그레이션을 바꿨을 때)는 따로 켜야 실행됩니다.

```sh
JAVABOARD_BROWSER_TESTS=true ./gradlew test --tests '*MemberScreensBrowserTest'
```

```sh
JAVABOARD_PG_TEST_URL=... JAVABOARD_PG_TEST_USERNAME=... JAVABOARD_PG_TEST_PASSWORD=... ./gradlew test --tests com.javaboard.db.PostgresFlywayMigrationTest
```

## SNS 로그인 설정

- 네이버·카카오·구글·애플 로그인은 **키를 넣고 관리자가 사용으로 둔 SNS만** 켜집니다.
  로그인·회원가입 화면에 그 SNS 버튼만 나옵니다(사이드바 로그인 카드에는 없음).
- 키는 관리자 화면이나 DB가 아니라 **`.env`(또는 서버 환경변수)에만** 넣습니다.
  DB 백업이나 관리자 계정이 유출돼도 키가 새지 않게 하기 위해서입니다.
- 키 값은 README, 문서, 코드, 커밋, 채팅 어디에도 적지 마세요.
  `.env`는 git 추적에서 제외되어 있습니다.

### 1. `.env`에 추가

프로젝트 루트의 `.env`에 쓰는 SNS의 줄만 추가합니다.

```sh
# 네이버
JAVABOARD_OAUTH_NAVER_CLIENT_ID=네이버_Client_ID
JAVABOARD_OAUTH_NAVER_CLIENT_SECRET=네이버_Client_Secret

# 카카오 (Client ID 자리에 "REST API 키")
JAVABOARD_OAUTH_KAKAO_CLIENT_ID=카카오_REST_API_키
JAVABOARD_OAUTH_KAKAO_CLIENT_SECRET=카카오_Client_Secret

# 구글
JAVABOARD_OAUTH_GOOGLE_CLIENT_ID=구글_Client_ID
JAVABOARD_OAUTH_GOOGLE_CLIENT_SECRET=구글_Client_Secret

# 애플 (Secret 대신 키 파일 경로)
JAVABOARD_OAUTH_APPLE_CLIENT_ID=애플_Services_ID
JAVABOARD_OAUTH_APPLE_TEAM_ID=애플_Team_ID
JAVABOARD_OAUTH_APPLE_KEY_ID=애플_Key_ID
JAVABOARD_OAUTH_APPLE_PRIVATE_KEY_PATH=/home/<사용자>/secrets/AuthKey_XXXXXXXXXX.p8
```

작성 규칙:

- 값에 따옴표를 붙이지 말고 `export`도 쓰지 않습니다.
  `build.gradle`의 `.env` 읽기는 따옴표를 벗기지 않아 따옴표까지 값이 됩니다.
- 한 줄에 `이름=값` 하나씩 씁니다. 주석은 줄 맨 앞의 `#`로만 씁니다.
- 애플 `.p8` 파일은 저장소 밖에 두고 권한을 좁힙니다(`chmod 600 <파일>`).

### 2. 각 SNS 개발자 콘솔에 콜백 주소 등록

콜백 주소 형식은 `<사이트 주소>/login/oauth2/code/<SNS>`입니다.

| SNS | 콜백 주소 (개발 서버 기준) | 참고 |
|---|---|---|
| 네이버 | `http://localhost:8080/login/oauth2/code/naver` | 이메일·별명 제공 항목 선택 |
| 카카오 | `http://localhost:8080/login/oauth2/code/kakao` | 이메일을 받으려면 비즈 앱의 `account_email` 동의 항목이 필요. 없으면 가입할 때 회원이 직접 입력 |
| 구글 | `http://localhost:8080/login/oauth2/code/google` | OAuth 동의 화면에 email·profile 범위 |
| 애플 | `https://<도메인>/login/oauth2/code/apple` | https만 허용해 localhost로는 확인 불가. 실제 도메인이나 https 터널 필요 |

운영 서버에서는 `<사이트 주소>`를 실제 도메인(https)으로 등록합니다.

### 3. 적용

1. `.env`는 기동할 때만 읽으므로, 저장한 뒤 서버(`./gradlew bootRun`)를 재시작합니다.
2. [로그인 화면](http://localhost:8080/login)에 키를 넣은 SNS 버튼이 나오면 적용된 것입니다.

### 키 없이 개발 서버에서 확인하기

실제 키가 없을 때는 가짜 SNS로 개발 서버를 띄웁니다.

```sh
./gradlew bootRunFakeSns
```

- `bootRun`과 같은 DB와 `.env`를 쓰고, 네이버·카카오·구글·애플 버튼이 모두 나옵니다.
- 버튼을 누르면 가짜 SNS 화면(`http://127.0.0.1:8089`)에서 SNS 사용자 ID·이메일·닉네임을 입력해 가입·로그인·연동을 해 볼 수 있습니다.
- 가짜로 가입한 회원도 개발 DB에 실제로 저장됩니다.
- 포트는 `JAVABOARD_FAKE_SNS_PORT`(기본 8089)로 바꿀 수 있습니다.
- 개발 전용입니다. 누구든 입력한 사람으로 로그인되므로 운영(`prod` 프로필)에서는 시작을 거부하고, 운영용 jar에는 들어가지 않습니다.

### 4. 관리자 화면에서 사용할 SNS 선택

[사이트 설정 관리](http://localhost:8080/admin/settings)에서 SNS별 설정을 `true`(사용) / `false`(사용 안 함)로 바꿉니다.

| 설정 키 | 기본값 |
|---|---|
| `social.naver.enabled` | `true` |
| `social.kakao.enabled` | `true` |
| `social.google.enabled` | `true` |
| `social.apple.enabled` | `true` |

- 키가 있어도 `false`면 버튼이 사라지고, 그 SNS로는 로그인·가입·연동을 시작할 수 없습니다.
- 서버 재시작 없이 저장 즉시 적용됩니다(다른 서버 인스턴스는 최대 1분 뒤).
- 그 SNS로만 가입해 비밀번호가 없는 회원은 끄는 동안 로그인할 수 없으니 주의하세요.
- 키가 없는 SNS는 `true`여도 나오지 않습니다.

## 관리자 OTP 설정

관리자 로그인에 2단계 인증(TOTP, 휴대폰 인증 앱의 30초마다 바뀌는 6자리 코드)을 더합니다.

- **설치할 때는 꺼져 있습니다.** 키를 넣고, 본인 OTP를 등록하고, 필요하면 모든 관리자에게 강제합니다.
- 서버에 따로 설치할 프로그램은 없습니다. 휴대폰은 iPhone이면 기본 **암호** 앱으로 되고, 안드로이드는 Google Authenticator 같은 인증 앱이 필요합니다.
- OTP 비밀값은 **암호화해서 DB에**, 암호화 키는 **`.env`에만** 둡니다. DB 백업만, 또는 `.env`만 새서는 코드를 만들 수 없습니다.
- 게시판 관리자(회원)에게 적용하는 설정은 따로 만들 예정입니다(지금은 관리자 계정만).
- 운영 절차 전체(휴대폰 분실, 키 교체, 비상 끄기, 서버 시계)는 [INSTALL.md](INSTALL.md) "부록 A. 관리자 OTP"에 있습니다.

### 1. `.env`에 암호화 키 추가

```bash
openssl rand -base64 32
```

출력된 값을 `.env`에 넣고 서버를 재시작합니다.

```sh
JAVABOARD_OTP_ENCRYPTION_KEY=여기에_만든_값
```

- 키 값은 README, 문서, 코드, 커밋, 채팅 어디에도 적지 마세요. 샘플 `.env.bak`의 값은 가짜입니다.
- 32바이트 Base64가 아니면 서버가 시작되지 않습니다. 키가 없으면 OTP를 켤 수 없습니다.
- 서버가 여러 대면 모두 같은 키를 씁니다. 한 번 정하면 바꾸지 않고, DB 백업과 다른 곳에 백업합니다.

### 2. 본인 OTP 등록

1. 관리자 화면 위쪽 **OTP**(`/admin/otp`)를 엽니다.
2. QR 코드를 인증 앱으로 찍습니다(찍을 수 없으면 아래 문자열을 앱에 직접 입력).
3. 앱의 6자리 코드를 넣고 **등록**합니다.
4. 한 번만 보이는 **복구 코드 10개**를 따로 보관합니다(휴대폰을 잃었을 때 하나씩, 한 번만 사용).

등록한 관리자는 그다음부터 로그인할 때 비밀번호 다음에 **OTP 확인** 화면에서 코드(또는 복구 코드)를 넣습니다.

### 3. 모든 관리자에게 강제

[사이트 설정 관리](http://localhost:8080/admin/settings)의 **로그인** 그룹에서 설정합니다.

| 설정 키 | 기본값 | 설명 |
|---|---|---|
| `security.admin_otp_required` | `false` | `true`면 모든 관리자 계정이 로그인 때 OTP 필수 |

- 서버에 키가 있고, 저장하는 관리자 본인 OTP가 등록되어 있어야 켜집니다.
- 켜면 OTP가 없는 관리자는 다음 로그인 때 비밀번호 다음에 등록 화면으로 가고, 등록해야 들어갑니다.
- 켜져 있는 동안은 자기 OTP를 해제할 수 없습니다.

### 동작 요약

| 항목 | 동작 |
|---|---|
| 코드 | 앞뒤 30초 오차 허용, 같은 코드는 한 번만 |
| 틀린 코드 | 비밀번호 실패와 같이 세어 로그인 차단 한도(`login.*`) 적용, 5번 틀리면 비밀번호부터 다시 |
| 대기 시간 | 비밀번호 다음 5분 안에 코드 입력, 그 전에는 관리자 화면이 열리지 않음 |
| HTTP Basic | OTP를 쓰는 관리자는 Basic 인증으로 API를 부를 수 없음 |
| 휴대폰 분실 | 복구 코드로 로그인, 또는 슈퍼 관리자가 **관리자 관리**에서 **OTP 초기화** |
| 비상 | `.env`에 `JAVABOARD_OTP_DISABLED=true` 후 재시작하면 OTP 확인을 건너뜀(해결 뒤 지우고 재시작) |
| 기록 | 등록·해제·초기화는 관리자 감사 로그, OTP 로그인 성공·틀린 코드는 보안 로그 |

## 게시글 첨부 파일

[게시판 관리](http://localhost:8080/admin/boards)의 게시판 수정 창 "첨부 파일"에서 게시판마다 첨부 사용, 최대 개수(1~20), 파일 하나의 최대 크기(MB, 서버 한도 `JAVABOARD_ATTACHMENT_MAX_FILE_SIZE` 기본 20MB 이하), 허용 확장자(쉼표로 구분, 비우면 모두), 이미지만 허용(PNG·JPEG·GIF·WebP를 내용으로 확인), 이미지 위치(본문 위·아래), 이미지 표시 너비(100~2000px, 더 넓은 이미지는 작은 사본을 보여 줌), 원본 보기 허용을 정합니다. 파일은 웹에서 주소로 열 수 없는 `JAVABOARD_ATTACHMENT_UPLOAD_DIR`(기본 `./data/attachments`)에 무작위 이름으로 저장되고, 권한(읽기, 받기는 DOWNLOAD 권한)을 확인한 뒤에만 애플리케이션이 보냅니다. 받기와 원본 보기는 [다운로드 기록](http://localhost:8080/admin/attachment-downloads)에 회원·IP·브라우저와 함께 남습니다(보관 `attachment.download_log_retention_days` 기본 365일). 한 번에 올리는 전체 크기 한도는 `JAVABOARD_UPLOAD_MAX_REQUEST_SIZE`(기본 100MB)입니다. 운영 서버 앞의 프록시(nginx 등)도 이보다 큰 요청을 허용해야 하며(`client_max_body_size`), 업로드 폴더는 백업 대상에 넣으세요.

## 웹편집기

[게시판 관리](http://localhost:8080/admin/boards)의 게시판 수정 창 "본문 입력"에서 게시판마다 **텍스트만** 또는 **웹편집기**(공개 프로그램 [Tiptap](https://tiptap.dev))를 고르고, 편집기 이미지 하나의 최대 크기(MB, 첨부 서버 한도 이하)를 정합니다. 편집기에서 무엇을 허용할지는 [웹편집기](http://localhost:8080/admin/editor) 화면에서 기능별로 켜고 끄며, 설정과 관계없이 언제나 금지되는 것(스크립트, `on*`·`style` 속성, 모르는 태그, `javascript:`·`data:` 링크, 외부 이미지 주소, 유튜브 외 iframe, 이미지가 아닌 파일 업로드)도 같은 화면에 보입니다.

- 글은 편집기 문서(JSON)로 저장되고, 화면 HTML은 서버가 허용한 요소만으로 다시 만듭니다. 기능을 끄면 이미 쓴 글에서도 보이지 않습니다(다시 켜면 보임).
- 업로드는 이미지만(PNG·JPEG·GIF·WebP, 파일 내용으로 확인). doc·pdf·zip 등은 거절됩니다. 동영상은 유튜브 주소에서 영상 번호만 꺼내 `youtube-nocookie.com` 플레이어로 보여 줍니다.
- 글에 넣지 않은 이미지는 하루 뒤 지워집니다. 편집기 이미지도 첨부 파일 폴더(`JAVABOARD_ATTACHMENT_UPLOAD_DIR`)에 저장됩니다.
- 편집기 스크립트는 빌드해 커밋한 `src/main/resources/static/site-ui/editor.js`를 씁니다. 편집기 소스(`src/main/editor`)를 바꿀 때만 Node.js가 필요합니다:

```bash
scripts/build-editor.sh
```

## API 문서

DB를 준비한 뒤 웹 모드(`./gradlew bootRun`)로 기동하면 [Swagger UI](http://localhost:8080/swagger-ui.html)에서
문서를 볼 수 있습니다. OpenAPI JSON은 `/v3/api-docs`에 있습니다.
운영 프로필(`SPRING_PROFILES_ACTIVE=prod`)에서는 Swagger UI와 API 문서를 끕니다.

브라우저에서 [관리자 로그인 화면](http://localhost:8080/admin/login)에 DB 관리자 계정으로 로그인하면
[대시보드](http://localhost:8080/admin/dashboard)로 이동합니다. 대시보드에서 설정 수, 관리자 감사 로그 건수와 최근 목록, 최근 24시간 로그인 성공·실패 건수를 확인할 수 있습니다.
[사이트 설정 관리](http://localhost:8080/admin/settings)에서는 설정을 조회·추가·수정하고,
[약관·방침 관리](http://localhost:8080/admin/policies)에서는 이용약관·개인정보처리방침(푸터에 링크)·개인정보 수집·이용 동의와 선택 항목인 마케팅 정보 수신 동의·개인정보 제3자 제공 동의 본문(일반 텍스트, 최대 30,000자)을 입력·수정하고, 선택 항목은 "사용"을 체크해야 가입 화면에 나옵니다. 공개 화면은 `/policies/{terms|privacy|collection|marketing|third_party}`입니다. 회원가입·SNS 가입 화면에서는 이용약관과 개인정보 수집·이용 동의가 필수이고(개인정보처리방침은 "보기"로 안내만), 사용 중인 선택 항목은 고를 수 있으며, 각 항목의 "보기"를 누르면 같은 본문이 가입 화면 위 팝업으로 열립니다. 회원은 [회원 정보](http://localhost:8080/my/profile) "선택 동의"에서 비밀번호 없이 선택 항목 동의를 바꿀 수 있습니다.
감사 로그는 목적별로 네 화면(각각 메뉴 권한 따로)에서 최신순으로 봅니다: [관리자 감사 로그](http://localhost:8080/admin/audit-logs)(관리자 작업), [회원 감사 로그](http://localhost:8080/admin/member-audit-logs)(회원 가입·정보 수정·탈퇴·SNS 연결), [게시판 감사 로그](http://localhost:8080/admin/board-audit-logs)(글·댓글 작성·수정·삭제), [보안 로그](http://localhost:8080/admin/security-logs)(로그인 성공, 인증·인가 실패).
화면은 로그인 세션을 사용하고 저장 요청에 CSRF 토큰을 자동으로 붙입니다.

관리자 메뉴는 관리자 계정별 권한(없음·보기·관리)으로 열립니다. 슈퍼 관리자는 항상 모든 메뉴를 쓰고, 일반 관리자는
슈퍼 관리자가 준 메뉴만 사이드바에 보이며(대시보드는 모두에게 열림) 보기 권한은 조회만, 관리 권한은 변경까지 할 수 있습니다.
새로 만든 관리자는 권한 없이 시작합니다(이 기능 도입 전부터 있던 관리자는 모든 메뉴 관리 권한 유지).
권한 설정 화면은 다음 작업이며, 지금은 슈퍼 관리자가 API로 정합니다:
`GET`/`PUT /api/admin/users/{id}/menu-permissions` (본문 예: `{"menus":{"members":"MANAGE","audit-logs":"READ"}}`, 빠진 메뉴는 없음).
게시판 등 회원 대상 권한 표는 `GET`/`PUT /api/admin/acl/{대상 종류}/{대상 키}`로 조회·저장합니다(게시판 그룹·게시판 관리 화면의 "권한" 대화상자가 사용).

헤더의 검색창(`/search`)으로 읽을 수 있는 모든 게시판의 글을 한 번에 찾습니다. 띄어쓰기로 나눈 단어를 모두 포함하는 글을 제목·내용·댓글에서 찾아 정확도순(제목 우선)·최신순으로 보여 주고, 게시판별 결과 수 탭으로 좁힙니다. 게시판 목록 검색도 제목+내용+댓글(기본)·댓글만을 고를 수 있습니다. PostgreSQL에서는 `pg_trgm` 인덱스로 빠르게 찾습니다(벡터·하이브리드 검색은 다음 단계).

[게시판 그룹](http://localhost:8080/admin/board-groups)·[게시판 관리](http://localhost:8080/admin/boards)에서 게시판을 만들고 권한을 정하면, 홈 화면과 `/boards/<코드>`에서 회원이 글을 읽고 쓰고 답글을 달 수 있습니다(그누보드 기본 스킨처럼 목록·글 보기·이전/다음 글·검색·페이지·댓글과 대댓글).

[배너 그룹](http://localhost:8080/admin/banner-groups)에서 표시 위치(홈 상단·사이드바 하단·게시판 상단)를 정하고, [배너 관리](http://localhost:8080/admin/banners)에서 이미지(업로드) 또는 구글 애드센스(게시자 ID·광고 단위 ID) 배너를 게시 기간·기기·순서와 함께 등록합니다. [배너 통계](http://localhost:8080/admin/banner-stats)에서 배너별·일별 노출·클릭 수와 클릭률을 보고, 통계 반영 주기(초)는 배너 관리 화면에서 정합니다.

로그인한 회원은 헤더·사이드바의 ✉ 쪽지(안 읽은 수 뱃지)에서 쪽지 창(새 창 팝업, 휴대폰은 새 탭)을 열어 받은 쪽지함·보낸 쪽지함·쪽지 보내기·차단 목록을 씁니다. 받는 사람은 닉네임으로만 고르고(한 번에 10명까지, 받는 사람마다 1대1로 따로 전달), 서로 차단하면 양쪽 모두 보낼 수 없습니다. 하루 발송 한도는 사이트 설정 `message.daily_send_limit`(기본 100), 쪽지함 한 페이지의 쪽지 수는 `message.page_size`(기본 10)이고, 쪽지 창은 목록 길이에 맞춰 높이가 바뀝니다. 쪽지함마다 제목·내용·제목+내용을 골라 검색할 수 있습니다(게시판 목록 검색은 여기에 글쓴이도 있음).

[금지어](http://localhost:8080/admin/word-filter)에서 글·댓글·쪽지 금지어, 닉네임 금지어(기본 admin·관리자·운영자 등), 허용어(예외)를 관리합니다. 금지어가 들어 있으면(띄어쓰기·특수문자 무시, 포함만 돼도) 저장하지 않고 어떤 단어 때문인지 알려 주며, 쓰던 내용은 폼에 남습니다.

공개 화면 사이드바에 "현재 접속자 N명"이 나옵니다(회원·비회원 합계, 검색 로봇 제외). 마지막으로 페이지를 연 뒤 몇 분 안이면 접속 중으로 볼지는 [사이트 설정](http://localhost:8080/admin/settings)의 `presence.window_minutes`(기본 5분, 1~60)로 정합니다. 기본은 DB에 두며, 서버가 여러 대이거나 접속이 많으면 `JAVABOARD_PRESENCE_STORE=redis`와 `SPRING_DATA_REDIS_*`로 Redis로 바꿀 수 있습니다.

[방문자 통계](http://localhost:8080/admin/visit-stats)에서 오늘·어제·이번 달·전체 방문자와 최대 방문일, 달마다 일별·연도의 월별 방문자 수(그중 회원 수)를 봅니다. 하루에 처음 사이트 화면을 연 사람을 1명으로 세며(회원은 계정, 비회원은 IP·브라우저 기준, 검색 로봇·관리자 화면 제외), 같은 화면에서 공개 사이드바에 "오늘 방문자"·"이번 달 방문자" 수를 보일지 정합니다(기본 숨김). 자세한 분석은 구글 애널리틱스 같은 도구를 쓰세요.

[검색어 통계](http://localhost:8080/admin/search-stats)에서 기간·게시판별 인기 검색어(상위 50개, 같은 사람이 같은 날 여러 번 찾아도 1명)와 최근 검색 내역을 봅니다. 게시판 목록 검색만 기록하며(쪽지함 검색은 기록하지 않음) 누가 검색했는지는 남기지 않습니다. 검색 기록 보관 기간은 [사이트 설정](http://localhost:8080/admin/settings)의 `search.log_retention_days`(기본 90일)이고, 날짜별 검색어 집계는 계속 남습니다.

[게시판 관리](http://localhost:8080/admin/boards)에서 게시판마다 추천·비추천 사용과 글 목록에 추천 수 표시를 켭니다(기본 꺼짐). 회원은 글보기에서 한 글에 한 번 누르고(다시 누르면 취소, 다른 버튼은 변경, 자기 글은 불가), 누가 무엇을 눌렀는지는 `article_votes`에 남습니다.

[게시판 관리](http://localhost:8080/admin/boards)의 "새 글 표시(시간)"로 글·댓글에 "N"을 붙이는 시간을 게시판마다 정합니다(쓴 뒤 몇 시간, 기본 24, 0이면 표시 안 함).

[게시판 관리](http://localhost:8080/admin/boards)에서 게시판마다 "신고 사용"을 켜면 회원이 다른 사람의 글·댓글을 한 번씩 신고할 수 있습니다(항목 선택 또는 '기타' + 사유). [신고 관리](http://localhost:8080/admin/reports)에서 신고 항목(한 줄에 하나)을 정하고 신고 내역(`board_reports`)을 봅니다.

[게시판 관리](http://localhost:8080/admin/boards)에서 게시판마다 "투표 사용"을 켜면 글쓴이가 자기 글 아래 "투표 만들기"로 투표를 하나 만듭니다(제목, 시작·마감 일시, 항목 2~10개, 1개만 또는 최대 N개 선택, 결과 즉시 공개·투표 참여 후 공개·마감 후 공개). 회원은 진행 중에 한 번 무기명으로 투표하고 바꿀 수 없으며(`poll_votes` 회원당 1행), 참여자가 생기면 글쓴이는 마감 일시만 바꿀 수 있고 마감 후에는 수정할 수 없습니다.

회원은 쪽지 받음, 내 글에 댓글, 내 댓글에 답글, 내 글에 답글이 생기면 알림을 받습니다(`notifications`). 로그인 박스와 마이페이지에 안 읽은 알림 수가 보이고, 누르면 알림 페이지(`/notifications`)에서 읽기·개별 삭제·전체 삭제를 합니다. 로그인 후 첫 화면의 새 알림 창은 알림 페이지에서 끌 수 있습니다(웹·앱 푸시는 이후 작업).

[IP 차단](http://localhost:8080/admin/ip-blocks)에서 봇 등의 IPv4 주소·대역을 등록·수정·삭제합니다. `192.168.1.1`(또는 `/32`)은 그 주소만, `192.168.1.1/24`는 `192.168.1.0`~`192.168.1.255` 전체를 막고, 종료일을 정하면 그날까지만 막습니다. 막힌 IP는 공개 화면 전체에서 403을 받고, 관리자 화면은 막지 않습니다.

[봇 차단](http://localhost:8080/admin/bot-block)에서 막을 User-Agent 문자열을 한 줄에 하나씩(3~100자, 최대 200개) 적으면, 요청의 User-Agent에 그 문자열이 들어 있을 때(대소문자 무시) 공개 화면이 403과 빈 응답을 돌려줍니다(예: `python-requests`, `AhrefsBot`). User-Agent가 없는 요청 차단도 켤 수 있고, 규칙마다 이 서버가 시작된 뒤 막은 횟수와 마지막 시각이 보입니다. 같은 화면에서 `/robots.txt` 내용을 고칩니다. 관리자 화면과 `/robots.txt`는 막지 않습니다. 어떤 User-Agent가 많이 오는지는 [User-Agent 통계](http://localhost:8080/admin/agent-stats)에서 일별·월별 요청·차단 수와 하루·한 달 상위 100개(봇 표시, 지금 걸리는 규칙)로 봅니다(정적 파일 제외, 1분마다 반영, 보관 기간 `agent_stats.retention_days` 기본 400일).

`GET /api/admin/settings`는 `ROLE_ADMIN` 또는 `ROLE_SUPER_ADMIN`이 있는 계정에만 저장된 사이트 설정을 반환합니다.
HTTP Basic 인증에는 `users.username`과 `users.password_hash`에 대응하는 비밀번호를 사용합니다.
운영 DB에 `ACTIVE` 상태의 사용자(접두사 없는 BCrypt 해시)와, 해당 사용자를 참조하는 활성 `admin_users` 행을 등록하세요.
기본 관리자 계정은 자동 생성하지 않습니다(첫 슈퍼 관리자 만들기는 [INSTALL.md](INSTALL.md) "6. 첫 관리자 만들기"). 활성 일반 사용자나 관리자 등록이 비활성화된 사용자가 관리자 API에 접근하면 `403`을 반환합니다.

`PUT /api/admin/settings`는 같은 관리자 권한으로 설정 하나를 수정하거나 등록합니다. JSON 본문에
`settingKey`, `settingValue`, `valueType`과 선택 항목인 `description`을 보냅니다.
키는 앞뒤 공백을 제거하고 영문을 소문자로 변환합니다. 정규화된 키는 영문 소문자 또는 숫자로 시작해야 하며, 이후에는 영문 소문자·숫자·`._-`만 허용합니다. 값 유형은 `STRING`, `BOOLEAN`, `NUMBER`, `JSON` 중 하나여야 합니다.
`settingValue`는 최대 10,000자입니다. `description`의 앞뒤 공백은 제거하며, 기존 설정을 수정할 때 설명을 생략하거나 `null`, 빈 문자열 또는 공백만 보내면 기존 설명을 유지합니다.
직접 HTTP 요청을 보낼 때는 먼저 GET 응답에서 받은 `XSRF-TOKEN` 쿠키를 유지하고,
PUT 요청의 `X-XSRF-TOKEN` 헤더에도 같은 값을 보내세요. Swagger UI는 이 헤더를 자동으로 보냅니다.

성공한 설정 PUT은 설정과 같은 트랜잭션에서 `admin_audit_logs`에 기록됩니다.
인증된 계정의 `user_id`와 `admin_user_id`를 저장하고, 관리자 이름은 `detail`에 기록합니다.
IP는 서버가 관측한 접속 주소를 사용하며, 설정 값은 감사 로그에 남기지 않습니다.
폼 로그인·Basic 인증 실패와 API·관리자 화면 접근 거부(인증 필요, 권한 부족, CSRF 거부)는
`security_audit_logs`에 `success=false`로 별도 트랜잭션에 기록됩니다. 실패 행에는 정해진 작업 유형과 경로, 실패 사유 코드, IP,
User-Agent만 남기며 계정명, 자격 증명, 요청 본문 및 쿼리 문자열은 기록하지 않습니다.
설정 유효성 검사 같은 일반 API 처리 실패는 이 감사 범위에 포함되지 않습니다.

로그인 실패 차단(비밀번호 대입 공격 방어): [사이트 설정](http://localhost:8080/admin/settings)의 `login.*` 다섯 값으로
"실패를 세는 시간"(기본 15분) 안에 한 IP가 한 아이디로 5회, 한 IP가 여러 아이디로 20회, 여러 IP에서 한 아이디로 30회
실패하면 "차단 시간"(기본 15분) 동안 로그인을 막습니다(각각 그 IP의 그 아이디, 그 IP, 그 계정). 24시간 안에 다시 차단되면
차단 시간이 두 배씩 늘어나고(최대 24시간), 로그인 화면은 "로그인 오류가 과도하게 발생하여 N분 동안 로그인이 차단되었습니다."라고
남은 시간을 알려 줍니다. 차단 중에는 맞는 비밀번호도 거부합니다.

## 문서 안내
- README.md: 프로젝트 소개, 기술 스택, 환경변수·실행 방법, SNS 로그인 설정, 관리자 OTP 설정, API·관리자 화면 안내(이 문서)
- DEVELOPMENT.md: 받아서 쓰는 사람을 위한 개발 매뉴얼(내 화면은 `custom/` 폴더에, 화면 규칙, 업데이트 때 바뀐 원본 확인, fork로 Java 확장). 사이트 화면·템플릿 구조·`custom/` 동작이 바뀌면 함께 고침
- INSTALL.md: git에서 받아 설치하는 사람을 위한 설치·배포·운영 전환·백업 복원·업데이트(되돌리기) 매뉴얼. 설치 관련 사항(환경변수, 필요 프로그램, DB 준비, 빌드·실행, 업로드 폴더, 첫 관리자)이 바뀌면 함께 고침
- AGENTS.md, CLAUDE.md: 코딩/작업 원칙 및 AI 코딩 도구 협업 가이드(매 요청에 읽히므로 늘 지킬 규칙만)
- docs/FEATURES.md: 기능별 규칙(테이블·주소·클래스). 해당 기능을 작업할 때만 읽고, 기능이 바뀌면 여기를 고침
- docs/COMMON_CODE.md: 새 코드를 쓰기 전에 먼저 찾아볼 공통 코드 목록. 공통 코드를 새로 분리하면 여기에 추가
- docs/prompts/README.md: 작업 프롬프트 기록 규칙과 진행 현황(완료된 작업, 현재 상태, 다음 진행 작업). 작업별 프롬프트와 결과 요약은 같은 폴더의 `YYYY-MM-DD-<작업>.txt`
- docs/WORK_GUIDE.md: 작업 단위 및 완료 기준
- docs/ARCHITECTURE.md: 아키텍처 및 패키지 구조
- docs/DB_DESIGN.md: 21개 테이블 설계 및 DB 이관 기준
- docs/DOMAIN_RULES.md: 도메인 핵심 규칙
