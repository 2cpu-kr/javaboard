# javaboard 설치 매뉴얼

GitHub에서 소스를 받아 javaboard를 설치하고 운영하는 방법입니다.
설치 방법이 바뀌면 이 문서도 함께 고칩니다. 바뀌는 예는 환경변수, 필요한 프로그램과 버전, DB 준비, 빌드·실행 방법, 업로드 폴더, 첫 관리자 만들기 등입니다.

- 기능 안내는 [README.md](README.md)에 있습니다.
- 개발 작업 규칙은 [AGENTS.md](AGENTS.md)와 [CLAUDE.md](CLAUDE.md)에 있습니다.

## 1. 준비물

| 항목 | 버전·내용 | 비고 |
|---|---|---|
| Java (JDK) | 25 | 빌드와 실행에 필요합니다. Gradle은 저장소의 `gradlew`가 받아 오므로 따로 설치하지 않습니다 |
| PostgreSQL | 16 이상 권장(13 이상 필수) | 데이터베이스 하나와 계정 하나가 필요합니다. 검색용 `pg_trgm` 확장(contrib, 보통 함께 설치됨)을 씁니다 |
| git | | 소스 받기 |
| 리버스 프록시 (nginx 등) | | 운영 서버만. HTTPS를 맡습니다 |
| Redis | | 선택. 서버 여러 대로 현재 접속자를 셀 때만 씁니다 |
| `htpasswd` (apache2-utils) | | 첫 관리자 비밀번호 해시 만들 때 씁니다(다른 BCrypt 도구도 됩니다) |

Node.js와 Tailwind CLI는 설치에 필요 없습니다. 빌드한 CSS와 편집기 스크립트가 저장소에 들어 있습니다. 화면 소스를 고치는 개발자만 필요합니다(README "웹편집기" 참고).

Ubuntu 예:

```bash
sudo apt install -y git postgresql apache2-utils
```

JDK 25는 배포판 패키지나 [Adoptium](https://adoptium.net) 등에서 설치하고 `java -version`으로 25인지 확인합니다.

## 2. 소스 받기

```bash
git clone https://github.com/2cpu-kr/javaboard.git
```

```bash
cd javaboard
```

## 3. 데이터베이스 준비

빈 데이터베이스와 계정만 만들면 됩니다. 테이블은 앱이 처음 기동할 때 Flyway 마이그레이션(`src/main/resources/db/migration`)으로 만듭니다.

```bash
sudo -u postgres psql
```

psql에서 실행합니다(비밀번호 자리는 직접 정한 값으로 바꾸고 어디에도 기록하지 마세요):

```sql
CREATE USER app_user WITH PASSWORD '여기에_DB_비밀번호';
CREATE DATABASE app_db OWNER app_user ENCODING 'UTF8' LC_COLLATE 'C.UTF-8' LC_CTYPE 'C.UTF-8' TEMPLATE template0;
\q
```

- 이름은 바꿔도 됩니다. 아래 `.env`의 주소·계정과 맞추기만 하면 됩니다.
- 게시판 글과 로그 테이블은 PostgreSQL 파티션을 씁니다. 그래서 계정이 그 데이터베이스의 테이블을 만들 수 있어야 합니다(위처럼 OWNER면 됩니다).
- 검색 속도를 위해 마이그레이션(V35)이 `pg_trgm` 확장을 직접 만듭니다. PostgreSQL 13 이상에서는 데이터베이스 소유자가 만들 수 있으므로 따로 할 일은 없습니다. 확장이 없다는 오류가 나면 contrib 패키지를 설치합니다(배포판에 따라 `postgresql-contrib`).
- `LC_CTYPE`은 UTF-8 로캘(`C.UTF-8`, `ko_KR.UTF-8` 등)이어야 합니다. `C`이면 한글 검색에 인덱스를 쓰지 못해 느려집니다(결과는 같음). `C.UTF-8`이 없는 시스템이면 `locale -a`로 보이는 UTF-8 로캘을 씁니다.

## 4. 환경 설정 (`.env`)

프로젝트 루트의 샘플 `.env.bak`을 `.env`로 복사합니다. `.env`는 git에 올라가지 않는 파일입니다. 권한은 좁혀 둡니다.

```bash
cp .env.bak .env
```

```bash
chmod 600 .env
```

샘플의 값은 모두 가짜입니다. DB 세 줄은 실제 값으로 바꾸고, 쓸 선택 항목은 줄 앞의 `#`를 지운 뒤 값을 넣습니다. 최소 내용:

```sh
SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:5432/app_db
SPRING_DATASOURCE_USERNAME=app_user
SPRING_DATASOURCE_PASSWORD=여기에_DB_비밀번호
```

작성 규칙:

- 한 줄에 `이름=값` 하나씩 씁니다.
- 따옴표와 `export`는 쓰지 않습니다. 따옴표도 값에 들어갑니다.
- 주석은 줄 맨 앞의 `#`로만 씁니다.

자주 쓰는 선택 항목:

| 환경변수 | 기본값 | 설명 |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | | 운영 서버는 `prod`. 세션 쿠키를 Secure로 두고, 프록시의 `X-Forwarded-*`를 믿고, Swagger를 끕니다 |
| `JAVABOARD_STORAGE_TIME_ZONE` | `Asia/Seoul` | DB에 저장하는 시각의 시간대입니다. 서버 시간대와 무관합니다. **데이터가 생긴 뒤에는 바꾸지 마세요**(기존 행 변환 필요) |
| `JAVABOARD_ATTACHMENT_UPLOAD_DIR` | `./data/attachments` | 첨부 파일·편집기 이미지 폴더 |
| `JAVABOARD_BANNER_UPLOAD_DIR` | `./data/banners` | 배너·팝업 이미지 폴더 |
| `JAVABOARD_LEVEL_ICON_DIR` | `./data/level-icons` | 회원 레벨 아이콘 폴더 |
| `JAVABOARD_CUSTOM_DIR` | `./custom` | 내 사이트 화면 폴더. 같은 경로의 템플릿·`/site-ui` 파일이 기본 파일 대신 쓰입니다(관리자 화면 제외). 운영은 절대 경로 권장, 바꾼 뒤에는 재시작. [DEVELOPMENT.md](DEVELOPMENT.md) |
| `JAVABOARD_ATTACHMENT_MAX_FILE_SIZE` | `20MB` | 첨부 파일 하나의 서버 한도 |
| `JAVABOARD_UPLOAD_MAX_REQUEST_SIZE` | `100MB` | 한 번에 올리는 전체 크기 한도 |
| `JAVABOARD_PRESENCE_STORE` | `db` | 현재 접속자 저장소: `db` 또는 `redis` |
| `SPRING_DATA_REDIS_HOST` / `_PORT` / `_PASSWORD` | `127.0.0.1` / `6379` / | `redis`일 때만 |
| `JAVABOARD_OAUTH_*` | | SNS 로그인 키. 넣은 SNS만 버튼이 나옵니다(README "SNS 로그인 설정") |
| `JAVABOARD_MAIL_PASSWORD` | | SMTP 비밀번호. **여기에만** 둡니다(관리자 화면에서 넣거나 보이지 않음). Gmail은 계정 비밀번호가 아니라 앱 비밀번호를 씁니다 |
| `JAVABOARD_MAIL_HOST` / `_PORT` | / `587` | 메일(SMTP) 서버. 관리자 **메일 설정** 화면에서 넣는 것이 기본이고, 화면에서 비워 둔 값만 이 값을 씁니다. 메일이 설정되기 전에는 아이디·비밀번호 찾기가 "준비 중"이고 가입 이메일 인증을 켤 수 없습니다 |
| `JAVABOARD_MAIL_USERNAME` | | SMTP 아이디(화면에서 비워 둘 때). 아이디가 있으면 SMTP 인증을 씁니다 |
| `JAVABOARD_MAIL_FROM` | | 보내는 주소(화면에서 비워 둘 때, 예: `Javaboard <no-reply@example.com>`). SMTP 계정이 보낼 수 있는 주소여야 합니다 |
| `JAVABOARD_MAIL_STARTTLS` / `_SSL` | `true` / `false` | 연결 보안(화면에서 비워 둘 때). 587 포트는 STARTTLS(기본), 465 포트는 `JAVABOARD_MAIL_SSL=true` |
| `JAVABOARD_SITE_URL` | | 사이트 주소(화면에서 비워 둘 때, 예: `https://example.com`, 경로 없이). 메일 안의 링크에 씁니다 |
| `JAVABOARD_OTP_ENCRYPTION_KEY` | | 관리자 OTP 비밀값을 암호화하는 키. `openssl rand -base64 32`로 만든 값을 넣습니다. 없으면 OTP를 켤 수 없습니다. **DB와 따로 백업하세요**(키를 잃으면 등록된 OTP를 모두 다시 등록해야 합니다). 한 번 정한 뒤에는 바꾸지 않습니다 |
| `JAVABOARD_OTP_DISABLED` | `false` | `true`면 OTP 확인을 모두 건너뜁니다. 관리자가 휴대폰과 복구 코드를 모두 잃어 들어가지 못할 때만 쓰고, 해결한 뒤 지우고 재시작합니다 |
| `JAVABOARD_TURNSTILE_DISABLED` | `false` | `true`면 Cloudflare Turnstile 확인을 서버에서 끕니다. 잘못된 키로 관리자도 들어가지 못할 때 비상용입니다 |

- 업로드 폴더는 상대 경로면 앱을 실행한 폴더 기준입니다. 운영에서는 절대 경로를 권장합니다.
- 업로드 폴더는 백업 대상입니다. 서버가 여러 대면 공유 저장소를 씁니다.
- 서비스 화면에 보이는 시간대는 설치 후 관리자 화면의 사이트 설정 `site.time_zone`(기본 `Asia/Seoul`)에서 정합니다.

## 5. 실행해 보기 (개발·확인용)

```bash
./gradlew bootRun
```

- `bootRun`은 `.env`를 자동으로 읽습니다.
- 처음 기동할 때 마이그레이션을 모두 적용하고 기본 설정, 관리자 메뉴, 회원 레벨 1~10을 넣습니다.
- `Started JavaboardApplication`이 보이면 [http://localhost:8080](http://localhost:8080)에서 사이트가 열립니다.
- 서버는 IPv4로만 동작합니다(감사 로그의 IP를 IPv4로 남기기 위해).

`.env`를 읽어 들인 셸에서는 `./gradlew test`를 실행하지 마세요. 테스트가 실제 DB를 지울 수 있습니다. 테스트는 DB 없이 돌아갑니다.

## 6. 첫 관리자 만들기

기본 관리자 계정은 자동으로 만들지 않습니다. 앱을 한 번 기동해 테이블을 만든 뒤, DB에 슈퍼 관리자를 직접 넣습니다.

1. 비밀번호의 BCrypt 해시를 만듭니다. 비밀번호는 명령줄에 쓰지 말고 물어볼 때 입력합니다(셸 기록에 남지 않게).

   ```bash
   htpasswd -nBC 12 admin
   ```

   출력 `admin:$2y$12$...`에서 `admin:` 뒤의 `$2y$12$...` 전체가 해시입니다.

2. psql로 넣습니다. `admin`은 원하는 관리자 아이디로, 해시 자리는 1번 값으로 바꿉니다.

   ```bash
   psql -h 127.0.0.1 -U app_user app_db
   ```

   ```sql
   BEGIN;
   INSERT INTO users (username, password_hash, status) VALUES ('admin', '여기에_해시', 'ACTIVE');
   INSERT INTO admin_users (user_id, admin_role, is_active)
       SELECT id, 'SUPER_ADMIN', TRUE FROM users WHERE username = 'admin';
   COMMIT;
   ```

3. [관리자 로그인 화면](http://localhost:8080/admin/login)에서 로그인하면 대시보드로 갑니다.

참고:

- 관리자는 `/admin/login`에서만 로그인합니다. 회원 로그인 화면(`/login`)은 관리자 계정을 받지 않습니다.
- 슈퍼 관리자는 모든 메뉴를 쓸 수 있습니다. 다른 관리자는 관리자 화면 "관리자 관리"에서 추가하고 메뉴 권한을 줍니다.
- 해시와 비밀번호는 문서, 채팅, 커밋 어디에도 남기지 마세요.

## 7. 설치 후 첫 설정

관리자 화면에서 아래 순서로 설정하면 사이트를 쓸 수 있습니다.

1. **사이트 설정** (`/admin/settings`): 사이트 제목(`site.title`)·설명(`site.description`), 서비스 시간대(`site.time_zone`), 언어(`site.language`)
2. **약관·방침** (`/admin/policies`): 이용약관·개인정보처리방침·개인정보 수집·이용 동의 본문. 회원가입에 필요합니다
3. **게시판 그룹 → 게시판 관리**: 게시판을 만들고 "권한"에서 목록·읽기·글쓰기 등을 정합니다. 공지는 게시판 행의 "공지"에서 정할 수 있습니다
4. **회원 레벨**: 레벨 이름·아이콘, 최고 레벨
5. 필요하면 SNS 로그인 키(`.env`), 배너, 금지어, 작성 제한, 포인트
6. 필요하면 **봇 차단** (`/admin/bot-block`)의 Cloudflare Turnstile: Cloudflare 대시보드(Turnstile)에서 사이트를 추가해 받은 사이트 키·비밀 키를 넣고, 확인할 곳(사이트 첫 방문·회원가입·로그인·아이디·비밀번호 찾기·관리자 로그인·쓰기)과 다시 확인할 시간을 고른 뒤 "사용"을 켭니다. 서버가 `https://challenges.cloudflare.com`으로 나가는 HTTPS 연결이 필요합니다(막혀 있으면 확인 없이 통과시키고 보안 로그에 남깁니다)
7. 메일(아이디·비밀번호 찾기, 가입 이메일 인증): SMTP 비밀번호만 `.env`의 `JAVABOARD_MAIL_PASSWORD`에 넣고 재시작한 뒤, 최고 관리자가 **메일 설정** (`/admin/mail`)에서 서버 주소·포트·아이디·연결 보안·보내는 주소·사이트 주소를 저장하고 "테스트 메일"로 확인합니다(실패하면 SMTP 서버의 답이 보입니다). 서버가 SMTP 서버로 나가는 연결(587 또는 465 포트)이 필요합니다. 가입 이메일 인증을 켜면 새 회원은 레벨 1로 시작하고 메일의 링크로 인증하면 레벨 2가 됩니다. 인증 메일 제목·본문은 같은 화면에서 씁니다
   - 메일이 스팸함으로 가지 않게 보내는 도메인에 SPF·DKIM·DMARC를 설정하고, 가능하면 개인 메일 계정 대신 거래 메일 서비스(Amazon SES, SendGrid, Mailgun 등)를 씁니다
   - 사이트 전체 하루 발송 한도(기본 500통)를 넘으면 그날은 인증·찾기 메일을 보내지 않습니다. 가입이 많은 사이트는 메일 설정에서 늘립니다
8. 필요하면 **관리자 OTP**(2단계 로그인, 설치 때는 꺼져 있음): 아래 "7.1 관리자 OTP"의 순서대로 켭니다

### 7.1 관리자 OTP (2단계 로그인)

관리자가 로그인할 때 비밀번호 다음에 휴대폰 인증 앱의 6자리 코드(TOTP, 30초마다 바뀜)를 한 번 더 입력하게 합니다. 설치할 때는 꺼져 있고, 아래 순서대로 켭니다. 게시판 관리자(회원)에게 적용하는 설정은 따로 있으며 아직 만들어지지 않았습니다.

**어떻게 보관하나요**

- 관리자마다 다른 OTP 비밀값은 AES-256-GCM으로 **암호화해서 DB에만** 저장합니다(`users.totp_secret_enc`). 평문은 어디에도 남지 않습니다.
- 암호화 키는 **`.env`(또는 서버 환경변수) `JAVABOARD_OTP_ENCRYPTION_KEY`에만** 둡니다. DB나 관리자 화면에는 없습니다.
- 그래서 DB 백업만 새거나 `.env`만 새서는 OTP 코드를 만들 수 없습니다. **DB 백업과 `.env`는 서로 다른 곳에 보관하세요.**
- 복구 코드는 같은 키에서 만든 별도 키로 해시한 값만 저장합니다.

#### 1단계: 암호화 키 만들기

서버에서 32바이트 무작위 키를 만듭니다. 이 값은 비밀번호처럼 다루고 문서·채팅·커밋에 적지 않습니다.

```bash
openssl rand -base64 32
```

출력된 한 줄을 `.env`에 넣습니다(따옴표·`export` 없이).

```sh
JAVABOARD_OTP_ENCRYPTION_KEY=여기에_위에서_만든_값
```

- 운영 서버는 `/opt/javaboard/.env`(systemd `EnvironmentFile`)에 넣고 권한을 `chmod 600`으로 둡니다.
- 서버가 여러 대면 **모든 서버에 같은 키**를 넣습니다.
- 키 형식이 틀리면(32바이트 Base64가 아니면) 서버가 시작되지 않고 로그에 `JAVABOARD_OTP_ENCRYPTION_KEY must be 32 random bytes`가 남습니다.
- **한 번 정한 키는 바꾸지 않습니다.** 바꾸면 등록된 OTP가 모두 맞지 않게 됩니다(아래 "키를 잃었거나 바꿔야 할 때").
- 키는 `.env` 백업과 함께 안전한 곳에 따로 보관합니다. 키를 잃으면 모든 관리자가 OTP를 다시 등록해야 합니다.

#### 2단계: 재시작하고 확인

```bash
sudo systemctl restart javaboard
```

(개발 서버는 `./gradlew bootRun`을 다시 실행합니다. `.env`는 기동할 때만 읽습니다.)

관리자로 로그인해 화면 위쪽(로그아웃 버튼 왼쪽)의 **OTP**를 엽니다. "서버에 OTP 암호화 키가 없습니다."가 보이지 않고 QR 코드가 나오면 준비된 것입니다.

#### 3단계: 본인 OTP 등록

1. 휴대폰에 인증 앱을 준비합니다.
   - iPhone: 설치 없이 기본 **암호**(Passwords) 앱 또는 카메라로 QR을 찍으면 "인증 코드 설정"이 나옵니다
   - 안드로이드: Google Authenticator, Microsoft Authenticator 등
   - 그 밖에 1Password, Bitwarden 같은 비밀번호 관리자도 됩니다
2. 관리자 화면 **OTP**(`/admin/otp`)의 QR 코드를 앱으로 찍습니다. QR을 찍을 수 없으면 QR 아래의 문자열(4자씩 띄어 쓴 키)을 앱에 직접 입력합니다(종류: 시간 기반).
3. 앱에 나온 6자리 코드를 입력하고 **등록**을 누릅니다.
4. **복구 코드 10개**가 한 번만 나옵니다(`ABCDE-FGH23` 형식). 인쇄하거나 비밀번호 관리자에 저장해 두세요. 휴대폰을 잃었을 때 코드 하나로 한 번 로그인할 수 있고, 쓴 코드는 다시 쓸 수 없습니다.
5. 이제 이 계정은 강제 설정과 관계없이 로그인할 때마다 OTP를 묻습니다.

남은 복구 코드 수는 같은 **OTP** 화면에서 볼 수 있습니다.

#### 4단계: 모든 관리자에게 강제 (선택)

**사이트 설정**(`/admin/settings`)의 **로그인** 그룹에서 `security.admin_otp_required`를 `true`로 저장합니다.

- 서버에 키가 없으면 "서버에 OTP 암호화 키(JAVABOARD_OTP_ENCRYPTION_KEY)가 없습니다."로 거부됩니다.
- 저장하는 관리자 본인 OTP가 없으면 "먼저 본인 OTP를 등록하세요."로 거부됩니다(혼자 켜서 모두 잠기는 일을 막기 위함).
- 켜면 OTP가 없는 관리자는 다음 로그인 때 비밀번호 다음에 **OTP 등록 화면**으로 가서 등록을 마쳐야 들어갑니다(이미 로그인해 있던 세션은 그대로).
- 켜져 있는 동안은 누구도 자기 OTP를 해제할 수 없습니다.
- 끄면(`false`) 등록하지 않은 관리자는 다시 비밀번호만으로 들어오고, 등록한 관리자는 계속 OTP를 씁니다.

#### 로그인할 때

1. `/admin/login`에서 아이디·비밀번호
2. **OTP 확인** 화면에서 앱의 6자리 코드 또는 복구 코드 입력(복구 코드는 대소문자·`-` 구분 없음)

- 비밀번호 다음 단계는 5분 안에 마쳐야 합니다. 그 사이에는 관리자 화면이 열리지 않습니다.
- 같은 코드는 한 번만 받습니다. 방금 쓴 코드가 거부되면 다음 코드(30초 뒤)를 넣으세요.
- 틀린 코드는 비밀번호 실패와 똑같이 셉니다. 사이트 설정 `login.*`의 한도를 넘으면 정해진 시간 동안 로그인이 차단되고, 한 번에 5번 틀리면 비밀번호부터 다시 합니다.
- OTP를 쓰는 관리자 계정은 **HTTP Basic 인증(API를 아이디·비밀번호로 직접 부르는 방식)으로 로그인할 수 없습니다.** OTP 단계가 없기 때문입니다. 스크립트에서 관리자 API를 쓰고 있었다면 OTP를 쓰지 않는 별도 계정을 쓰거나 강제 설정을 켜기 전에 정리하세요.

#### 휴대폰을 바꾸거나 잃었을 때

| 상황 | 방법 |
|---|---|
| 새 휴대폰으로 옮김(강제 설정 꺼짐) | **OTP** 화면에서 현재 코드로 **해제** → 다시 등록 |
| 새 휴대폰으로 옮김(강제 설정 켜짐) | 슈퍼 관리자에게 초기화를 부탁 → 다음 로그인 때 새 휴대폰으로 등록 |
| 휴대폰을 잃음, 복구 코드 있음 | 로그인 때 OTP 대신 복구 코드 입력 → 들어가서 해제 후 다시 등록(강제 중이면 슈퍼 관리자 초기화) |
| 휴대폰도 복구 코드도 없음 | 슈퍼 관리자가 **관리자 관리**(`/admin/users`)에서 그 관리자의 **OTP 초기화** |

- 관리자 목록에서 OTP를 등록한 계정에는 **OTP** 표시가 있고, 슈퍼 관리자에게만 **OTP 초기화** 버튼이 보입니다. 초기화하면 OTP와 복구 코드가 모두 지워집니다.
- 슈퍼 관리자가 혼자이고 휴대폰과 복구 코드를 모두 잃었다면 아래 비상 끄기를 씁니다.

#### 비상: OTP 확인 끄기

모든 슈퍼 관리자가 들어갈 수 없을 때만 씁니다.

1. 서버의 `.env`에 `JAVABOARD_OTP_DISABLED=true`를 넣고 재시작합니다(시작 로그에 경고가 남습니다).
2. 비밀번호만으로 로그인해 **관리자 관리**에서 필요한 계정의 OTP를 초기화합니다.
3. `.env`에서 `JAVABOARD_OTP_DISABLED` 줄을 지우고 다시 재시작합니다. 켜 둔 채로 두면 아무에게도 OTP를 묻지 않습니다.
4. 로그인해 OTP를 다시 등록합니다.

#### 키를 잃었거나 바꿔야 할 때

키가 바뀌면 저장된 OTP 비밀값을 풀 수 없어 모든 OTP 코드가 "올바르지 않습니다"가 됩니다(서버 로그에 `does not decrypt` 경고). 키가 유출되었다고 의심될 때도 같은 순서로 바꿉니다.

1. 새 키를 만들어 `JAVABOARD_OTP_ENCRYPTION_KEY`를 바꾸고, 같은 `.env`에 `JAVABOARD_OTP_DISABLED=true`를 넣고 재시작합니다.
2. 슈퍼 관리자로 로그인해 **관리자 관리**에서 OTP 표시가 있는 모든 계정을 **OTP 초기화**합니다(본인 포함).
3. `JAVABOARD_OTP_DISABLED` 줄을 지우고 재시작합니다.
4. 각 관리자가 OTP와 복구 코드를 새로 등록합니다(강제 설정이 켜져 있으면 로그인 때 자동으로 등록 화면).

#### 서버 시계

TOTP는 서버와 휴대폰의 시각으로 코드를 만듭니다. 서버 시계가 30초 넘게 틀리면 맞는 코드도 거부됩니다. 운영 서버는 시간 동기화를 켜 둡니다.

```bash
timedatectl status
```

`System clock synchronized: yes`가 아니면 `sudo timedatectl set-ntp true`로 켭니다.

#### 기록

- 등록·해제·초기화: **관리자 감사 로그**(`ADMIN_OTP_ENABLE`, `ADMIN_OTP_DISABLE`, `ADMIN_OTP_RESET`)
- OTP로 마친 로그인: **보안 로그**의 `ADMIN_LOGIN_SUCCESS`(세부 `otp=code`, 복구 코드면 `otp=recovery`, 로그인 중 등록이면 `otp=setup`)
- 틀린 코드: **보안 로그**의 `LOGIN_FAILURE`(사유 `OTP_INVALID`)

## 8. 운영 서버 배포

### 8.1 jar 만들기

```bash
./gradlew bootJar
```

- 결과물은 `build/libs/javaboard-0.0.1-SNAPSHOT.jar`입니다.
- `-plain.jar`는 쓰지 않습니다.
- jar로 실행할 때는 `.env`를 자동으로 읽지 않습니다. 환경변수는 아래 systemd 설정으로 넣습니다.

### 8.2 systemd 서비스 예

예: 앱 폴더 `/opt/javaboard`, 실행 계정 `javaboard`.

```bash
sudo useradd --system --home /opt/javaboard --shell /usr/sbin/nologin javaboard
```

```bash
sudo mkdir -p /opt/javaboard/data
```

```bash
sudo cp build/libs/javaboard-0.0.1-SNAPSHOT.jar /opt/javaboard/javaboard.jar
```

```bash
sudo cp .env /opt/javaboard/.env
```

```bash
sudo chown -R javaboard:javaboard /opt/javaboard && sudo chmod 600 /opt/javaboard/.env
```

`/opt/javaboard/.env`에 `SPRING_PROFILES_ACTIVE=prod`를 넣고, 업로드 폴더를 절대 경로로 지정합니다(예: `JAVABOARD_ATTACHMENT_UPLOAD_DIR=/opt/javaboard/data/attachments`).

`/etc/systemd/system/javaboard.service`:

```ini
[Unit]
Description=javaboard
After=network.target postgresql.service

[Service]
User=javaboard
WorkingDirectory=/opt/javaboard
EnvironmentFile=/opt/javaboard/.env
ExecStart=/usr/bin/java -jar /opt/javaboard/javaboard.jar
SuccessExitStatus=143
Restart=on-failure

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl daemon-reload && sudo systemctl enable --now javaboard
```

```bash
journalctl -u javaboard -f
```

### 8.3 HTTPS 리버스 프록시 (nginx 예)

`prod` 프로필은 HTTPS 뒤에서 동작한다고 가정합니다.

- 세션 쿠키는 Secure이므로 HTTP로 열면 로그인이 유지되지 않습니다.
- 앱은 내부 주소(127.0.0.1, 10/8, 172.16/12, 192.168/16)에서 온 `X-Forwarded-*`만 믿습니다. 그래서 프록시는 같은 서버나 내부망에 둡니다.

```nginx
server {
    listen 443 ssl;
    server_name example.com;
    # ssl_certificate / ssl_certificate_key 설정 (Let's Encrypt 등)

    client_max_body_size 100m;   # JAVABOARD_UPLOAD_MAX_REQUEST_SIZE 이상

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

- 8080 포트는 외부에 열지 않습니다(방화벽).
- SNS 로그인을 쓰면 각 SNS 콘솔에 `https://<도메인>/login/oauth2/code/<SNS>` 콜백을 등록합니다.

### 8.4 백업

- PostgreSQL 데이터베이스: 예) `pg_dump -Fc app_db`를 매일 받습니다.
- 업로드 폴더: 첨부·편집기 이미지, 배너, 레벨 아이콘
- 내 사이트 화면 폴더(`JAVABOARD_CUSTOM_DIR`, 기본 `./custom`): git에 올라가지 않으므로 따로 백업합니다(별도 저장소 권장)
- `.env`와 애플 `.p8` 키 파일: 안전한 곳에 따로 보관합니다. 특히 `JAVABOARD_OTP_ENCRYPTION_KEY`는 DB 백업과 다른 곳에 둡니다(둘이 함께 유출되지 않게)

## 9. 업데이트

업데이트 전 위치를 적어 둡니다(내 화면 폴더의 원본이 바뀌었는지 볼 때 씀).

```bash
git rev-parse HEAD > ../javaboard-before-update.txt
```

```bash
git pull
```

```bash
./gradlew bootJar
```

이후 jar를 바꿔 넣고 서비스를 재시작합니다.

```bash
sudo cp build/libs/javaboard-0.0.1-SNAPSHOT.jar /opt/javaboard/javaboard.jar && sudo systemctl restart javaboard
```

- 기동할 때 새 마이그레이션이 자동으로 적용됩니다. **업데이트 전에 DB를 백업하세요.**
- 이미 적용된 마이그레이션 파일은 고치지 않습니다. 고치면 기동이 실패합니다.
- 화면을 `custom/`에 복사해 고쳐 썼다면 `scripts/custom-changes.sh "$(cat ../javaboard-before-update.txt)"`로 원본이 바뀐 파일을 확인하고 옮깁니다([DEVELOPMENT.md](DEVELOPMENT.md) "6"). `src/main` 아래를 직접 고쳤다면 `git pull`이 충돌하므로 `custom/`으로 옮기세요.
- 새 환경변수나 설치 변경이 있으면 이 문서에 반영되어 있습니다. 업데이트 전에 이 문서의 변경 내역(`git log -p INSTALL.md`)을 확인하세요.
- 새 관리자 메뉴가 생기면 슈퍼 관리자는 바로 쓸 수 있습니다. 일반 관리자에게는 메뉴 권한을 따로 줍니다.
- 메일을 `.env`로만 설정해 두었던 설치는 그대로 동작합니다(메일 설정 화면에서 비워 둔 값은 `.env` 값). `JAVABOARD_MAIL_SMTP_AUTH`는 더 쓰지 않습니다(SMTP 아이디가 있으면 인증).

## 10. 문제 해결

| 증상 | 확인할 것 |
|---|---|
| 기동 중 DB 연결 오류 | `.env`의 주소·계정·비밀번호, PostgreSQL 실행 여부, `pg_hba.conf` 접속 허용 |
| `Validate failed` / 마이그레이션 오류 | 적용된 마이그레이션 파일이 바뀌지 않았는지, 다른 버전의 DB를 쓰고 있지 않은지 |
| OTP 키 오류로 기동 실패 | `JAVABOARD_OTP_ENCRYPTION_KEY`가 `openssl rand -base64 32`로 만든 32바이트 Base64 값인지 |
| 관리자가 OTP로 들어가지 못함 | 서버 시계가 맞는지(NTP), 복구 코드, 다른 슈퍼 관리자의 "OTP 초기화", 최후에는 `JAVABOARD_OTP_DISABLED=true`로 재시작 |
| 시간대 오류로 기동 실패 | `JAVABOARD_STORAGE_TIME_ZONE`이 올바른 ID(예: `Asia/Seoul`)인지 |
| 관리자 로그인이 안 됨 | `/admin/login`으로 들어갔는지, `users.status='ACTIVE'`, `admin_users.is_active=TRUE`, 해시를 그대로 넣었는지. 여러 번 틀리면 잠시 차단됩니다(기본 15분) |
| 운영에서 로그인이 바로 풀림 | HTTPS로 접속했는지, 프록시가 `X-Forwarded-Proto`를 보내는지 |
| 큰 파일 업로드 실패 | nginx `client_max_body_size`, `JAVABOARD_UPLOAD_MAX_REQUEST_SIZE`, 게시판의 첨부 크기 |
| Turnstile 키를 잘못 넣어 로그인할 수 없음 | `.env`에 `JAVABOARD_TURNSTILE_DISABLED=true`를 넣고 재시작 → 관리자 로그인 → 봇 차단에서 키를 고치거나 "사용"을 끈 뒤 그 줄을 지우고 다시 재시작 |
| 아이디·비밀번호 찾기가 "준비 중" | 메일 설정 화면 위의 "발송 안 됨": 서버 주소·보내는 주소·사이트 주소가 모두 있는지(화면 또는 `.env`) |
| 찾기·인증 메일이 오지 않음 | 메일 설정의 "테스트 메일" 결과, 서버 로그의 "Sending a mail failed", SMTP 아이디·`JAVABOARD_MAIL_PASSWORD`(앱 비밀번호), 포트·연결 보안, 스팸함, 하루 발송 한도(로그의 "daily mail limit"). 같은 계정에는 종류별로 1분에 한 번만 보냅니다 |
| SNS 버튼이 안 보임 | `.env`에 그 SNS 키가 있는지, 재시작했는지, 사이트 설정 `social.<SNS>.enabled` |
