# 도메인 핵심 규칙

## 회원 및 인증
- 계정 상태(`status`), 탈퇴 일시(`withdrawn_at`), 로그인 실패 횟수(`failed_login_count`), 잠금 일시(`locked_until`), 2FA(`totp_enabled`, `totp_secret_enc`)를 `users`에서 관리
- 프로필/이메일 인증/동의/OAuth 연동은 역할별로 테이블 분리(`user_profiles`, `email_verifications`, `user_consents`, `user_oauth_accounts`)

## 그룹, 관리자, ACL, 차단
- 회원은 `user_groups`와 `user_group_members`로 그룹에 소속 가능
- 관리자 권한은 `admin_users`(`admin_role`, `is_active`), 리소스 접근 정책은 `acl_policies`(`ALLOW`/`DENY`, `priority`), IP/사용자 차단은 `access_blocks`(`expires_at`)로 제어

## 포인트, 감사 로그, 방문 통계, 설정
- 포인트 변동은 `point_histories`에 적립/사용/만료/조정/취소 이력과 잔액(`balance_after`)을 남김
- 관리자 행위 이력은 `admin_access_logs`, 일별 순방문자(UV)는 `visit_logs` 및 `daily_visit_stats`로 집계
- 사이트 설정은 `site_settings` 키-값 테이블로 관리하며 초기 시드는 앱 기동 시 멱등하게 처리
