# 도메인 핵심 규칙

## 회원 및 인증
- 계정 상태(`status`), 탈퇴 일시(`withdrawn_at`), 로그인 실패 횟수(`failed_login_count`), 잠금 일시(`locked_until`), 2FA(`totp_enabled`, `totp_secret_enc`)를 `users`에서 관리
- 프로필/이메일 인증/동의/OAuth 연동은 역할별로 테이블 분리(`user_profiles`, `email_verifications`, `user_consents`, `user_oauth_accounts`)

- 회원가입(`/register`): 아이디·비밀번호(확인 포함)·닉네임·이메일 필수. 아이디·이메일은 소문자로 저장, 비밀번호는 BCrypt. 아이디·이메일·닉네임이 이미 쓰이면(탈퇴 회원 포함) 가입 불가. 가입하면 `ACTIVE`이고 바로 로그인하지 않고 로그인 화면으로 이동
- 가입 회원그룹: 관리자가 코드 `INDIVIDUAL` 그룹을 만들어 두고 활성 상태일 때만 그 그룹에 넣음. 없거나 비활성이면 그룹 없이 가입(가입 처리에서 그룹을 만들지 않음)
- 로그인 후 이동: 관리자는 관리자 대시보드, 회원은 마이페이지(`/my/profile`). 회원은 관리자 화면에 들어갈 수 없고, 관리자는 마이페이지를 쓰지 않음(관리자 관리에서 변경)
- 회원정보 수정(마이페이지): 닉네임·이메일·비밀번호 변경. 어떤 변경이든 현재 비밀번호 확인 필요. 새 비밀번호를 비우면 기존 유지. 이메일을 바꾸면 미인증으로 돌아감. 바뀐 것이 없으면 감사 기록 없음
- 회원 탈퇴(마이페이지): 비밀번호 확인 후 `WITHDRAWN`·`withdrawn_at` 기록(소프트 삭제), 로그아웃하고 세션 삭제. 다른 세션도 다음 요청에서 끊김. 이후 로그인 불가, 관리자 화면에서는 회원 목록에서 빠지고 탈퇴 회원 목록에 보임
- 회원 본인 작업은 `MEMBER_REGISTER`, `MEMBER_UPDATE`, `MEMBER_WITHDRAW`로 감사 기록(업무와 같은 트랜잭션, 관리자 없음). 비밀번호는 남기지 않음

## 그룹, 관리자, ACL, 차단
- 회원은 `user_groups`와 `user_group_members`로 그룹에 소속 가능
- 회원 상태(`users.status`): `ACTIVE`(정상), `BLOCKED`(관리자 차단, 로그인 불가), `WITHDRAWN`(탈퇴). 관리자는 `ACTIVE`↔`BLOCKED`만 변경
- 회원그룹은 관리자가 등록·수정·삭제하며 기본·고정 그룹은 없음(가입 시 `INDIVIDUAL` 그룹은 관리자가 만든 경우에만 사용). 그룹 코드는 등록 후 변경 불가, 이름·설명·활성 여부만 변경
- 한 회원이 여러 그룹에 속할 수 있고, 그룹이 없어도 됨. 비활성 그룹은 새로 부여할 수 없지만 기존 소속은 유지. 소속 회원이 있는 그룹은 삭제 불가(탈퇴 회원의 소속도 포함 — 탈퇴 회원을 완전 삭제하면 풀림)
- 그룹을 삭제하면 그 그룹 코드를 대상으로 한 ACL 규칙(`acl_policies`의 `subject_type = 'GROUP'`, `subject_key = 코드`)도 함께 삭제
- 관리자 계정(`admin_users`에 있는 사용자)은 회원 관리 대상에서 제외하고 관리자 관리에서 다룸
- 마지막 로그인(`users.last_login_at`, `users.last_login_ip`)은 폼 로그인 성공 시에만 갱신. 요청마다 인증하는 HTTP Basic(API)은 갱신하지 않음. 기록 실패가 로그인을 막지 않으며, 로그인은 계정 변경이 아니라 `updated_at`은 바꾸지 않음. 전체 로그인 이력은 감사 로그가 담당
- 회원 삭제는 두 단계: ① 회원 관리에서 삭제하면 탈퇴 처리(`WITHDRAWN`, `withdrawn_at` 기록) — 로그인 불가, 회원 목록에서 빠지고 데이터는 남아 같은 아이디·이메일·닉네임으로 재가입 불가 ② 탈퇴 회원 메뉴에서 완전 삭제하면 DB에서 제거
- 완전 삭제는 `WITHDRAWN` 회원만 가능. 프로필·회원그룹 소속·이메일 인증·동의·OAuth 연결·포인트 기록은 함께 삭제하고, 감사 로그·방문 기록은 남기되 회원 연결(`user_id`)만 비움. DB의 ON DELETE 규칙에 기대지 않고 애플리케이션에서 명시적으로 처리(DB 이관 호환). 되돌릴 수 없고 이후 같은 아이디·이메일·닉네임 재사용 가능
- 회원 삭제·완전 삭제는 모든 관리자(ADMIN·SUPER_ADMIN)가 할 수 있고 `MEMBER_DELETE`, `MEMBER_PURGE`로 감사 기록
- 회원·탈퇴 회원 목록은 모두 가입(등록) 순서의 내림차순(최근 가입 먼저)
- 비밀번호가 바뀌면 그 계정의 기존 로그인 세션은 다음 요청에서 끊김(관리자·회원 공통). 로그인 시 세션에 비밀번호 해시의 SHA-256 지문을 저장하고 요청마다 DB와 비교. 본인이 자기 비밀번호를 바꾼 경우 그 화면의 세션만 유지. 로그인 때 지문을 저장하지 못하면 로그인 실패(`/login?error=true`)로 처리하고, 지문 없이 로그인된 세션은 끊음
- 계정이 `ACTIVE`가 아니게 되면(차단·탈퇴) 그 계정의 기존 로그인 세션도 다음 요청에서 끊김(관리자·회원 공통)
- 로그인 시도 제한(폼 로그인·HTTP Basic 공통): 한 계정이 연속 5회 실패하면 15분간 잠금(`users.failed_login_count`, `users.locked_until`, 로그인 성공 시 횟수 초기화). 한 IP에서 15분 안에 20회 실패하면 그 IP는 남은 시간 동안 모든 계정 로그인 불가(서버 메모리, 인스턴스별). 잠긴 동안은 맞는 비밀번호도 거부하고 `LOGIN_FAILURE`(`ACCOUNT_LOCKED`)로 기록, 로그인 화면은 잠금 안내 문구 표시. 값은 `javaboard.security.login.*` 설정
- 성공한 로그인(주로 HTTP Basic)은 5분 동안 기억해 같은 아이디·비밀번호로 다시 오면 BCrypt 확인을 생략. 비밀번호 자체는 저장하지 않고(HMAC 키), 쓸 때마다 계정이 `ACTIVE`이고 비밀번호가 그대로인지 확인하므로 비밀번호 변경·차단·탈퇴는 즉시 반영(`javaboard.security.login.success-cache-ttl`)
- 비밀번호 규칙: 공백 없이 8~72자, 영문·숫자·특수문자를 각각 1자 이상 포함(관리자·회원 공통)
- 로그인 IP는 서버가 받은 접속 주소(`getRemoteAddr`) 그대로 기록. 개발 기본값에서는 프록시 뒤라면 프록시 주소가 기록됨. 운영 프로필(`prod`)은 내부망 프록시가 보낸 `X-Forwarded-For`만 믿어 실제 접속 주소를 기록
- 관리자 권한은 `admin_users`(`admin_role`, `is_active`), 리소스 접근 정책은 `acl_policies`(`ALLOW`/`DENY`, `priority`), IP/사용자 차단은 `access_blocks`(`expires_at`)로 제어

## 포인트, 감사 로그, 방문 통계, 설정
- 포인트 변동은 `point_histories`에 적립/사용/만료/조정/취소 이력과 잔액(`balance_after`)을 남김
- 관리자 행위 이력은 `admin_access_logs`, 일별 순방문자(UV)는 `visit_logs` 및 `daily_visit_stats`로 집계
- 폼 로그인 성공은 `LOGIN_SUCCESS`로 감사 기록(누가·언제·어느 IP·User-Agent). 관리자·회원 모두 기록하며 회원은 `admin_user_id`가 비어 있음. 업무 변경이 없으므로 별도 트랜잭션(`REQUIRES_NEW`)이고, 기록 실패가 로그인을 막지 않음. 비밀번호·요청 내용은 남기지 않음. 요청마다 인증하는 HTTP Basic(API)은 기록하지 않음. 대시보드의 "최근 24시간 성공 작업"에 로그인 성공도 포함
- 보안 실패(`LOGIN_FAILURE`, `ACCESS_DENIED`) 감사 기록은 IP별로 1분에 30건까지만 저장하고, 넘는 것은 애플리케이션 로그에 한 번 경고만 남김(익명 요청으로 감사 테이블을 채우는 공격 방지, `javaboard.security.audit.max-failures-per-ip-per-minute`)
- 감사 로그 전체 건수(페이지 번호, 대시보드 "전체 감사 로그")는 30초 동안 재사용하므로 최대 30초 늦게 반영될 수 있음. 목록의 행 자체는 항상 최신(`javaboard.admin.audit-total-cache-ttl`)
- 목록 건수 설정(`admin.page_size`)은 60초 동안 메모리에 두고, 설정 화면에서 저장하면 즉시 반영(다른 서버 인스턴스는 최대 60초 뒤, `javaboard.admin.page-size-cache-ttl`)
- 화면·API에 보이는 시각(`yyyy-MM-dd HH:mm:ss`)은 서버 시간대가 아니라 서비스 시간대(`site.time_zone`, 기본 `Asia/Seoul`) 기준. 저장 시 올바른 시간대 ID(`Asia/Seoul`, `UTC`, `+09:00` 등)만 허용하고, 60초 캐시이지만 설정 화면에서 저장하면 즉시 반영(`javaboard.site.time-zone-cache-ttl`)
- DB에 저장하는 시각은 화면용 서비스 시간대와 별개인 저장 시간대(환경변수 `JAVABOARD_STORAGE_TIME_ZONE`, 기본 `Asia/Seoul`) 기준. 서버 시간대가 바뀌어도 저장·조회 시각이 어긋나지 않음. 잘못된 시간대 ID면 기동 실패
- 모든 페이지의 문서 언어(`<html lang>`)는 사이트 설정 `site.language`(기본 `ko`). BCP 47 언어 태그(`ko`, `en`, `en-US` 등)만 저장되고 표준 표기로 바뀜. 60초 캐시이지만 설정 화면에서 저장하면 즉시 반영(`javaboard.site.language-cache-ttl`)
- 앱이 아는 설정(목록 건수·포인트 사용·시간대·문서 언어 등)은 저장 시 검증하고 정해진 값 유형으로 저장(클라이언트가 보낸 유형은 무시): `admin.page_size`는 1~100 정수, `point.enabled`는 true/false(소문자로 저장). 그 밖의 키는 입력한 값·유형 그대로 저장
- 사이트 설정은 `site_settings` 키-값 테이블로 관리하며 초기 시드는 앱 기동 시 멱등하게 처리
