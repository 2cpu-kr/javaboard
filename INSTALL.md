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
8. 관리자 OTP(설치 때는 꺼져 있음): `.env`에 `JAVABOARD_OTP_ENCRYPTION_KEY`를 넣고 재시작한 뒤, 관리자 화면 위쪽 **OTP**에서 본인 OTP를 등록합니다(휴대폰 인증 앱으로 QR 스캔 — iPhone은 기본 "암호" 앱, 안드로이드는 Google Authenticator 등). 등록 뒤 보이는 복구 코드 10개는 따로 보관합니다. 모든 관리자에게 강제하려면 **사이트 설정**의 `security.admin_otp_required`를 켭니다(본인 OTP가 있어야 켜짐). 켜면 OTP가 없는 관리자는 다음 로그인 때 등록부터 합니다. 휴대폰을 잃은 관리자는 슈퍼 관리자가 **관리자 관리**의 "OTP 초기화"로 풀어 줍니다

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
- `.env`와 애플 `.p8` 키 파일: 안전한 곳에 따로 보관합니다. 특히 `JAVABOARD_OTP_ENCRYPTION_KEY`는 DB 백업과 다른 곳에 둡니다(둘이 함께 유출되지 않게)

## 9. 업데이트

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
