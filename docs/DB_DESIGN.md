# DB 설계 및 이관 기준

## 테이블 구성 (32개)
- 회원/인증: `users`, `user_profiles`, `email_verifications`, `user_consents`, `user_oauth_accounts`
- 그룹/권한/차단: `user_groups`, `user_group_members`, `admin_users`, `acl_policies`, `access_blocks`
- 포인트/감사/통계/설정: `point_histories`, `visit_logs`, `daily_visit_stats`, `site_settings`, `site_setting_groups`(V27)
- 감사(V11, 목적별): `admin_audit_logs`, `member_audit_logs`, `board_audit_logs`, `security_audit_logs`
- 게시판: `board_groups`, `boards`(V8), `articles`(V9), `article_comments`(V10)
- 배너(V12): `banner_groups`, `banners`, `banner_daily_stats`
- 쪽지(V13): `messages`, `message_blocks`
- 현재 접속자(V14): `current_visitors`
- 검색어 통계(V15): `search_logs`, `daily_search_stats`
- 알림(V18): `notifications`, `notification_channel_settings`
- 로그인 실패 시간 창(V19): `users.login_failed_since`
- 게시글 투표(V20): `polls`, `poll_options`, `poll_votes`, `poll_vote_options`, `boards.use_poll`
- User-Agent 통계(V21): `user_agent_daily_stats`
- 첨부 파일(V22): `article_attachments`, `attachment_downloads`, `boards.use_attachment`·`attachment_*`
- 웹편집기(V23): `editor_images`, `boards.content_editor`·`editor_image_max_kb`, `articles.content_format`·`content_doc`
- 새 글 표시(V24): `boards.new_mark_hours`
- 파티셔닝(V25 공통, V26 PostgreSQL 전용): 글에 딸린 행의 `board_id`(댓글·추천·첨부·투표), 게시판별·월별 파티션 — 아래 "DB 생성 규칙: 파티셔닝"
- 신고(V17): `board_reports`, `boards.use_report`
- 추천·비추천(V16): `article_votes`, `boards.use_recommend`·`use_disrecommend`·`show_votes_in_list`, `articles.recommend_count`·`disrecommend_count`
- 세션: `SPRING_SESSION`, `SPRING_SESSION_ATTRIBUTES`

## 마이그레이션 이력
- V1: 초기 스키마(17개 테이블)
- V2: `users.last_login_ip VARCHAR(45)` 추가 — `users.last_login_at`과 함께 마지막 폼 로그인 일시·IP를 저장(IPv6 길이까지 수용)
- V3: SNS 가입 — `users.password_hash` NULL 허용(SNS로만 가입해 비밀번호가 없는 계정, 비밀번호를 설정하면 채워짐), `users.username_generated BOOLEAN NOT NULL DEFAULT FALSE` 추가(SNS 가입 때 자동으로 만든 아이디이고 아직 바꾸지 않았으면 TRUE). SNS 연동은 V1의 `user_oauth_accounts`(`provider`+`provider_user_id` 유일, 회원 1:N)를 그대로 사용. MariaDB/MySQL로 옮길 때는 `ALTER COLUMN ... DROP NOT NULL` 대신 `MODIFY`로 바꿔 씀
- V4: 약관 동의 — `users.terms_agreed_at`, `users.privacy_agreed_at`(`TIMESTAMP NULL`) 추가. 회원가입(일반·SNS) 때 이용약관·개인정보처리방침 필수 동의 시각을 저장 시간대 기준으로 기록. 기존 회원과 관리자 화면에서 등록한 회원은 NULL. 2026-12-06부터 `privacy_agreed_at`은 쓰지 않고(이전 회원 기록만), 개인정보 수집·이용·선택 동의는 V1의 `user_consents`(회원·`consent_type`=문서 id `collection`·`marketing`·`third_party`별 1행, `agreed`·`agreed_at`, 철회하면 `agreed=false`·`agreed_at` NULL)에 저장(새 마이그레이션 없음)
- V5: 관리자 메뉴 권한 시드(스키마 변경 없음, Java 마이그레이션 `com.javaboard.db.migration.V5__Seed_admin_menu_permissions` — Spring 빈이라 Spring Boot가 Flyway에 넘김). 관리자 메뉴가 권한 검사(기본 거부)로 바뀌므로 적용 시점의 일반 관리자(`admin_role = 'ADMIN'`)마다 그때의 메뉴 7개(`audit-logs`, `member-groups`, `members`, `policies`, `settings`, `users`, `withdrawn-members`)에 `READ`·`MANAGE` 허용 규칙을 넣어 기존 권한 유지. 슈퍼 관리자는 넣지 않음(항상 전체). `created_at`은 DB 시계가 아니라 저장 시간대 기준 시각을 Java에서 넣음
- V6: `acl_policies`에 주체 기준 인덱스 `idx_acl_subject (subject_type, subject_key, resource_type)` 추가(관리자 메뉴 권한을 요청마다 관리자 기준으로 읽음, 회원 완전 삭제·그룹 삭제 때 주체로 규칙 삭제). `uq_acl_rule`의 앞 열과 겹치던 `idx_acl_lookup` 삭제
- V7: `acl_policies`의 enum 컬럼에 CHECK 제약 추가(`ck_acl_subject_type`: USER·GROUP·MEMBERS·EVERYONE·ADMIN, `ck_acl_action`: READ·WRITE·DELETE·DOWNLOAD·MANAGE, `ck_acl_effect`: ALLOW·DENY — 코드 enum에 없는 값이 들어가 규칙 목록 전체를 못 읽게 되는 일 방지). 이미 삭제·비활성·탈퇴된 관리자의 `ADMIN` 규칙 삭제(V5가 그런 관리자에게도 시드했고, 관리자 삭제 시 규칙 삭제는 이번 작업부터)
- V8: 게시판 그룹 `board_groups`(코드 unique, 정렬 순서, 활성)와 게시판 `boards`(그룹 FK, 코드 unique, 설명, 목록 글 수 `page_rows` 5~100 CHECK, 삭제된 댓글 표시 `deleted_comment_display` SHOW_TEXT·HIDE CHECK, 정렬 순서, 활성, 인덱스 `idx_boards_group`). 시각 컬럼에 DB 기본값 없음(Java에서 저장 시간대로 넣음). `ck_acl_action`을 지우고 다시 만들어 `REPLY`·`COMMENT` 추가. 게시판 권한은 `acl_policies`의 `BOARD_GROUP`·`BOARD`(키는 id)
- V9: 게시글 `articles`(게시판 FK, 작성자 `author_id` users FK NULL 허용 — 회원 완전 삭제 때 NULL로 끊음, 공지 `is_notice`, 제목 200자, 내용 TEXT, 조회수, 시각). 답글 순서는 그누보드 방식: `thread_no`(스레드 첫 글 id의 음수, 작을수록 최신 스레드)와 `reply_path`(단계마다 36진수 2글자, 첫 글은 빈 문자열, 최대 10단계·한 글에 답글 1296개)로 `(thread_no, reply_path)` 오름차순이 목록 순서. 같은 경로 중복은 unique 제약 대신 답글 저장 때 스레드 첫 글 행 잠금(`PESSIMISTIC_WRITE`)으로 막음(DB 공통 문법). 인덱스 `idx_articles_list`(board_id, thread_no, reply_path), `idx_articles_notice`, `idx_articles_author`, `idx_articles_recent`(board_id, created_at)
- V10: 댓글 `article_comments`(글 FK, 상위 댓글 `parent_id` 자기 FK — 2단계만, 답글의 답글은 같은 댓글 아래, 작성자 `author_id` NULL 허용(완전 삭제 시 NULL), 내용 TEXT, `is_deleted`, 시각). 답글이 있는 댓글을 지우면 행은 남기고 `is_deleted` TRUE·내용 비움, 아니면 행 삭제(답글이 모두 없어진 삭제 댓글도 함께). 글을 지울 때는 답글 → 댓글 순서로 지움(MySQL은 FK를 행마다 검사). 인덱스 `idx_article_comments_article`(article_id, id), `idx_article_comments_parent`, `idx_article_comments_author`
- V11: 감사 로그를 목적별 4개 테이블로 분리. `admin_access_logs` → `admin_audit_logs`로 이름 변경(관리자 작업만 남고 `success` 컬럼 삭제, 인덱스 `idx_admin_audit_logs_user`·`_created`로 새 이름. 기본 키 이름은 DB가 만든 그대로), 새 `member_audit_logs`(회원 본인 계정 작업), `board_audit_logs`(글·댓글, `board_id` — FK 없음: 게시판이 지워져도 기록 유지, `target_type`·`target_id`), `security_audit_logs`(로그인 성공·인증/인가 실패, `path`·`success`). 모두 `user_id` users FK ON DELETE SET NULL, `created_at`은 기본값 없이 애플리케이션이 저장 시간대로 기록. 기존 행은 작업(`action`)별로 새 테이블로 옮기고 원래 테이블에서 삭제(시각 그대로, 옮긴 게시판 기록은 `board_id` 없음). `audit-logs` 메뉴 권한(`ADMIN_MENU`)이 있던 관리자는 새 메뉴 `member-audit-logs`·`board-audit-logs`·`security-logs`에도 같은 권한을 받음
- V12: 배너. `banner_groups`(코드 UNIQUE `uq_banner_groups_code`, 표시 위치 `slot` — CHECK 없음: 위치는 앱의 `BannerSlot` enum이라 새 위치는 마이그레이션 없이 추가, 정렬·활성), `banners`(그룹 FK `fk_banners_group`, `banner_type` IMAGE/ADSENSE·`device` ALL/PC/MOBILE CHECK, 이미지는 서버가 준 파일 이름 `image_file`만, 애드센스는 게시자 ID·광고 단위 ID만 저장 — 스크립트·HTML은 저장하지 않음, 게시 기간 `starts_at`·`ends_at`), `banner_daily_stats`(배너·날짜 PK, 노출·클릭 수; 누적 클릭 수 컬럼 대신 일별 합계로 계산, 배너 삭제 때 서비스가 먼저 지움 — ON DELETE CASCADE 없음). 날짜는 저장 시간대 기준
- V13: 쪽지. `messages`(보낸 회원 `sender_id` FK NULL 허용 — 완전 삭제 때 NULL로 끊음, 받는 회원 `receiver_id` FK NOT NULL, 제목 200자, 내용 TEXT, 읽은 시각 `read_at` — NULL이면 안 읽음(별도 `is_read` 컬럼 없음), 양쪽 삭제 표시 `sender_deleted`·`receiver_deleted`, 시각 — DB 기본값 없음). 여러 명에게 보내면 받는 사람마다 1행(언제나 1대1). 한쪽이 지우면 표시만, 양쪽 모두 지우면(보낸 회원이 없으면 받는 쪽만으로) 행 삭제. 인덱스 `idx_messages_receiver (receiver_id, receiver_deleted, id)`·`idx_messages_sender (sender_id, sender_deleted, id)`(쪽지함 목록·안 읽은 수). `message_blocks`(차단한 회원·차단된 회원 PK `pk_message_blocks`, 각각 users FK, 자기 자신 차단 금지 CHECK `ck_message_blocks_not_self`, 역방향 조회 인덱스 `idx_message_blocks_blocked`, 시각). 차단은 양방향으로 막음(어느 쪽이 차단했든 서로 보낼 수 없음). FK에 ON DELETE CASCADE 없음 — 회원 완전 삭제 때 `MessageMemberCleaner`가 받은 쪽지·차단을 지우고 보낸 쪽지는 보낸 회원을 NULL로(받는 사람이 이미 지운 것은 삭제)
- V14: 현재 접속자 `current_visitors`(방문자 키 PK `pk_current_visitors` — 회원 id 또는 비회원 IP+브라우저의 SHA-256 해시 64자라 IP·회원 id를 저장하지 않고 FK 없음, 마지막 요청 시각 `last_seen_at`, 인덱스 `idx_current_visitors_last_seen`). 허용시간 밖의 행은 앱이 주기적으로 삭제. `javaboard.presence.store=redis`이면 이 테이블 대신 Redis를 씀
- V15: 게시판 검색 기록 `search_logs`(id, `board_id`, `search_field` — CHECK `ck_search_logs_field`로 TITLE_CONTENT·TITLE·CONTENT·AUTHOR만, `keyword` 50자(입력 그대로, 앞뒤 공백 제거), `is_member`, `created_at`, 인덱스 `idx_search_logs_created_at`; 회원 id·IP·브라우저 없음, FK 없음 — 게시판을 지워도 통계가 남음, 사이트 설정 `search.log_retention_days`일 지나면 앱이 삭제)와 날짜별 검색어 집계 `daily_search_stats`(PK `pk_daily_search_stats` = `stat_date`·`board_id`·`keyword`(소문자·공백 하나로 맞춘 값), `search_count` = 그날 그 게시판에서 그 검색어를 찾은 사람 수, 인덱스 `idx_daily_search_stats_board`; 수정 후 없으면 추가, 계속 보관). 글쓴이 검색은 `search_logs`에만 남음
- V16: 추천·비추천. `boards`에 `use_recommend`·`use_disrecommend`·`show_votes_in_list`(BOOLEAN NOT NULL DEFAULT FALSE), `articles`에 `recommend_count`·`disrecommend_count`(INT NOT NULL DEFAULT 0, 투표와 같은 트랜잭션에서 증감). `article_votes`(PK `pk_article_votes` = `article_id`+`user_id` — 회원마다 글 하나에 한 표, `article_id` FK `fk_article_votes_article`, `user_id` FK `fk_article_votes_user`, `vote_type` VARCHAR(10) CHECK `ck_article_votes_type`로 UP·DOWN만, `created_at` — 마지막으로 누른 시각, 인덱스 `idx_article_votes_user`). 글을 지우면 그 투표도 지우고, 회원 완전 삭제 때 그 회원의 투표를 지우며 수를 줄임
- V17: 신고. `boards.use_report`(BOOLEAN NOT NULL DEFAULT FALSE). `board_reports`(id, `board_id`, `article_id` — 글 또는 댓글이 달린 글, `target_type` CHECK `ck_board_reports_target`로 ARTICLE·COMMENT만, `target_id`, `target_author_id` FK `fk_board_reports_target_author` NULL 허용, `target_summary` 200자 — 신고 당시 제목·댓글 앞부분, `reporter_id` FK `fk_board_reports_reporter` NULL 허용, `reason` 50자 — 신고 당시 항목 문구, NULL이면 '기타', `detail` 500자, `created_at`; UNIQUE `uk_board_reports_once`(target_type, target_id, reporter_id) — 회원마다 한 번; 인덱스 `created_at`, `(board_id, created_at)`, `reporter_id`, `target_author_id`). 글·댓글에는 FK가 없어 지워져도 신고는 남고, 회원 완전 삭제 때 `reporter_id`·`target_author_id`는 NULL로. 신고 항목은 테이블 없이 사이트 설정 `report.reasons`(한 줄에 하나)
- V18: 알림. `notifications`(id, `user_id` FK `fk_notifications_user` NOT NULL, `notification_type` CHECK `ck_notifications_type`로 MESSAGE·COMMENT·COMMENT_REPLY·ARTICLE_REPLY만, `actor_id` FK `fk_notifications_actor` NULL 허용, `target_id` — 쪽지·댓글·답글 글 id, `link` 300자, `summary` 200자, `read_at` NULL = 안 읽음, `created_at`; 인덱스 `(user_id, created_at)`, `(user_id, read_at)`, `actor_id`). 대상에는 FK가 없어 대상이 지워져도 알림은 남고, 회원이 지우기 전까지 보관. 회원 완전 삭제 때 그 회원의 알림은 삭제, `actor_id`는 NULL. `notification_channel_settings`(PK `user_id`+`channel`, FK `fk_notification_channel_settings_user`, `channel` CHECK로 LOGIN_ALERT만 — 웹·앱 푸시는 이후 CHECK 확장, `enabled`, `updated_at`; 행이 없으면 켜짐)
- V19: `users.login_failed_since`(TIMESTAMP NULL) — 계정별 로그인 실패를 관리자가 정한 시간(`login.failure_window_minutes`) 안에서만 세기 위한 현재 창의 첫 실패 시각. `failed_login_count`가 `login.max_failures_per_account`에 닿으면 `locked_until`까지 잠그고 횟수·시각을 비움, 로그인 성공 시에도 비움
- V20: 게시글 투표. `boards.use_poll`(BOOLEAN NOT NULL DEFAULT FALSE). `polls`(id, `article_id` FK `fk_polls_article`·UNIQUE `uk_polls_article` — 글당 1개, `title` 100자, `starts_at`, `ends_at`, `max_choices` CHECK ≥1(1 = 1개 선택), `result_visibility` CHECK ALWAYS·AFTER_VOTE·AFTER_CLOSE, `created_at`, `updated_at`, CHECK `ends_at > starts_at`). `poll_options`(id, `poll_id` FK, `position` UNIQUE(poll_id, position), `label` 100자). `poll_votes`(id, `poll_id` FK, `user_id` FK `fk_poll_votes_user`, `created_at`, UNIQUE `uk_poll_votes_member`(poll_id, user_id) — 회원 ID 기반 중복 투표 방지, 인덱스 `user_id`). `poll_vote_options`(PK `vote_id`+`option_id`, 둘 다 FK, 인덱스 `option_id`) — 여러 개 선택도 참여는 1행. 표 수는 저장하지 않고 투표에서 셈. 글을 지우면 투표·참여 기록도 삭제, 회원 완전 삭제 때 그 회원의 참여 기록 삭제
- V21: User-Agent 통계 `user_agent_daily_stats`(id, `stat_date` DATE(저장 시간대 날짜), `agent_hash` VARCHAR(64)(User-Agent의 SHA-256 16진수), `user_agent` VARCHAR(300)(앞 300자, 제어 문자는 `?`, 없으면 ''), `request_count`, `blocked_count` BIGINT, UNIQUE `uk_user_agent_daily_stats`(stat_date, agent_hash)). 메모리에서 세고 1분마다 "수정 후 없으면 추가". 사이트 설정 `agent_stats.retention_days`(기본 400일)보다 오래된 날은 삭제. 차단 규칙·robots.txt는 사이트 설정(`bot_block.user_agents`, `bot_block.block_empty`, `seo.robots_txt`), 규칙별 차단 횟수는 메모리에만
- V22: 첨부 파일. `boards`에 `use_attachment`(기본 FALSE), `attachment_max_count`(5), `attachment_max_kb`(5120), `attachment_extensions` VARCHAR(500)(소문자 쉼표 목록, '' = 모두), `attachment_images_only`, `attachment_image_position` VARCHAR(10)(TOP/BOTTOM, CHECK `ck_boards_attachment_position`), `attachment_image_width`(800), `attachment_original_view`, CHECK `ck_boards_attachment_limits`(개수·크기 1 이상, 너비 100 이상). `article_attachments`(id, `article_id` FK `fk_article_attachments_article`, `position`, `stored_name` VARCHAR(64) UNIQUE(무작위 32자 16진수), `original_name` 255, `file_size`, `image_type`(PNG/JPEG/GIF/WEBP 또는 NULL, CHECK), `image_width`·`image_height`, `thumbnail_name`, `download_count`, `created_at`; 인덱스 (article_id, position)). `attachment_downloads`(id, `attachment_id`·`article_id`·`board_id`(FK 없음 — 글·파일을 지워도 기록 유지), `file_name` 255, `access_type` DOWNLOAD/ORIGINAL(CHECK), `user_id` FK(비회원·완전 삭제 회원 NULL), `ip_address` 45, `user_agent` 300, `created_at`; 인덱스 4개). 사이트 설정 `attachment.download_log_retention_days`(기본 365일)보다 오래된 기록은 삭제. 기존 게시판·그룹의 READ 규칙마다 같은 DOWNLOAD 규칙을 추가(받기 권한 분리 후에도 이전처럼 동작)
- V23: 웹편집기. `boards`에 `content_editor` VARCHAR(10)(TEXT/RICH, 기본 TEXT, CHECK `ck_boards_content_editor`), `editor_image_max_kb` INT(기본 5120, CHECK `ck_boards_editor_image_size` 1 이상). `articles`에 `content_format` VARCHAR(10)(TEXT/RICH, 기본 TEXT, CHECK `ck_articles_content_format`), `content_doc` TEXT(웹편집기 문서 JSON, 서버가 검사·정리한 것만; 화면 HTML은 저장하지 않음). `editor_images`(id, `board_id` FK `fk_editor_images_board`, `article_id` FK `fk_editor_images_article`(글에 넣기 전 NULL), `uploader_id` FK `fk_editor_images_uploader`(완전 삭제 회원 NULL), `stored_name` VARCHAR(64) UNIQUE `uk_editor_images_stored`, `image_type`(PNG/JPEG/GIF/WEBP, CHECK `ck_editor_images_type`), `file_size`, `image_width`·`image_height` NOT NULL, `thumbnail_name`, `created_at`; 인덱스 `idx_editor_images_article`, `idx_editor_images_uploader`(uploader_id, created_at), `idx_editor_images_created_at`). 글에 넣지 않은 이미지는 하루 뒤 삭제
- V24: 새 글 표시. `boards`에 `new_mark_hours` INT NOT NULL DEFAULT 24(글·댓글에 "N"을 붙이는 시간, 0이면 표시 안 함), CHECK `ck_boards_new_mark_hours`(0~8760). 기존 게시판은 이전과 같은 24시간
- V25: 파티셔닝 준비(H2·PostgreSQL 공통). `article_comments`·`article_votes`·`article_attachments`·`polls`에 `board_id BIGINT NOT NULL`(기존 행은 글의 게시판으로 채움), `articles`·`article_comments`에 UNIQUE `(id, board_id)`, 글을 가리키는 외래 키는 `(article_id, board_id)`, 댓글 부모는 `(parent_id, board_id)`(편집기 이미지도 `(article_id, board_id)`). 비어 있는 값(부모 없는 댓글, 글에 묶이기 전 이미지)은 지금처럼 검사하지 않음
- V26(`db/vendor/postgresql`, PostgreSQL만): 아래 파티션 구조로 바꿈. 기존 행·번호(identity)는 그대로 옮기고 키·인덱스·외래 키를 다시 만듦(임시 함수 `pg_temp.partition_table`). H2는 건너뜀(Flyway 위치 `classpath:db/migration,classpath:db/vendor/{vendor}`)
- V27: 환경설정 그룹·순서. `site_setting_groups`(id, `name` VARCHAR(50) NOT NULL UNIQUE `uk_site_setting_groups_name`, `sort_order` INT NOT NULL DEFAULT 0, `created_at`, `updated_at`). `site_settings`에 `group_id` BIGINT NULL(FK `fk_site_settings_group`, NULL = 미분류), `sort_order` INT NOT NULL DEFAULT 0, 인덱스 `idx_site_settings_group`(group_id, sort_order). 시스템 설정 여부는 칸 없이 코드의 설정 정의(`SiteSettingRegistry`)로 판단. 처음 시작할 때(그룹·그룹 지정이 하나도 없을 때) 시스템 설정을 설정 정의의 그룹 이름(`settingGroup()`)으로 묶음
- IP 차단은 V1의 `access_blocks`를 그대로 사용(새 마이그레이션 없음): `block_type` = `IP`, `block_value` = `a.b.c.d/대역`(대역의 첫 주소, 예 `192.168.1.0/24`), `reason`, `expires_at`(서비스 시간대 종료일의 다음 날 0시, NULL이면 계속), `uq_access_block`으로 같은 대역은 한 번만
- 일별 방문자는 V1의 `visit_logs`·`daily_visit_stats`를 그대로 사용(새 마이그레이션 없음). `visit_logs`에는 `visit_date`·`visitor_key`(회원 id 또는 비회원 IP+브라우저의 SHA-256 64자)·`user_id`만 넣고 `ip_address`·`path`·`referer`·`user_agent`는 비워 둠. `uq_visit_logs_date_visitor`로 하루 한 번만 세고, 31일 지난 행은 앱이 삭제. `daily_visit_stats`는 날짜별 `unique_visitors`·`logged_in_visitors`를 수정 후 없으면 추가(방언 upsert 없음)

## DB 생성 규칙: 파티셔닝 (PostgreSQL)
처음 만드는 DB도 V1부터 차례로 적용되므로 V26까지 가면 이 구조가 됩니다. 테스트용 H2에는 파티션이 없습니다(실제 확인은 `PostgresFlywayMigrationTest`).
- 게시판별(LIST `board_id`): `articles`, `article_comments`, `article_votes`, `article_attachments`
  - 게시판마다 테이블별 파티션 `<테이블>_b<게시판 id>`, 빠진 게시판의 행은 `<테이블>_default`
  - 게시판을 만들 때 같은 트랜잭션에서 만들고(`BoardCreatedEvent`), 지울 때 떼어 내고 삭제(`BoardDeletingEvent`, 글이 있는 게시판은 지울 수 없어 비어 있음). 서버 시작 때 기존 게시판 파티션 확인(`service/partition/BoardPartitions`)
  - 월별로 더 나누지 않음: 글 주소에 작성 월이 없어 글 보기·최신순 목록이 여러 파티션을 읽게 되고 파티션 수만 늘어남
- 월별(RANGE `created_at`, `visit_logs`는 `visit_date`): `admin_audit_logs`, `member_audit_logs`, `board_audit_logs`, `security_audit_logs`, `visit_logs`, `search_logs`, `attachment_downloads`
  - 달마다 `<테이블>_pYYYYMM`. 서버가 시작할 때와 매일 03시(저장 시간대)에 이번 달부터 12개월 뒤까지 없는 달만 만듦(`service/partition/MonthlyPartitions`). 기록하는 코드는 파티션을 모름
  - 기본 파티션은 두지 않음(기본 파티션에 그달 행이 들어가면 그달 파티션을 만들 수 없음)
- 파티션 대상은 코드 목록이 아니라 DB 카탈로그(`pg_partitioned_table`)에서 읽음(`service/partition/PartitionedTables`): 새 테이블을 마이그레이션에서 파티션으로 만들면 서버가 그대로 관리
- 키 규칙: 파티션 테이블의 기본 키·유일 키에는 파티션 기준 칸이 들어감(`(id, board_id)`, `(id, created_at)`, 첨부 `(stored_name, board_id)`), 글·댓글을 가리키는 테이블은 `board_id`를 함께 가짐(V25). 엔티티의 `@Id`·IDENTITY는 그대로
- 앱 DB 계정은 파티션을 만들고 지울 권한(테이블 소유자)이 있어야 함
- MySQL/MariaDB는 파티션 테이블에 외래 키를 지원하지 않으므로, 이관할 때는 파티션을 빼거나 외래 키를 빼야 함(DB 이관 원칙의 합의된 예외)

## ACL(`acl_policies`) 사용 방식
- 한 행 = 한 규칙: 대상(`resource_type`+`resource_key`, 예: `BOARD`+`12`, `ADMIN_MENU`+`members`)에 대해 누가(`subject_type`+`subject_key`) 무엇을(`action`) 허용/거부(`effect`)하는지와 우선순위(`priority`, 작을수록 먼저, 기본 100). 새 테이블 없이 V1 테이블을 그대로 사용
- `action`(`AclPermission`): `READ`, `WRITE`, `DELETE`, `DOWNLOAD`, `MANAGE`. `effect`(`AclEffect`): `ALLOW`, `DENY`. `subject_type`(`AclSubjectType`): `USER`(회원 id), `GROUP`(그룹 코드), `MEMBERS`·`EVERYONE`(키 `*`), `ADMIN`(관리자 id, 관리자 메뉴용). 모두 enum 문자열로 저장
- 판정: 요청자에 해당하는 규칙 중 우선순위가 가장 작은 것들로 결정하고, 같은 우선순위에서는 `DENY`가 이김. 해당 규칙이 없으면 거부
- 상속: 어떤 대상에 규칙이 하나도 없으면 상위 대상(예: 게시판 → 게시판 그룹)의 규칙을 따름(최대 8단계). 규칙이 하나라도 있으면 그 대상의 규칙만으로 모든 작업을 판정(규칙 없는 작업은 거부 — 권한 표에서 체크하지 않은 칸이 상위 권한으로 열리지 않도록)
- 관리자 화면이 보여 주고 바꾸는 규칙은 기본 우선순위(100)의 `ALLOW`뿐. `DENY`·다른 우선순위 규칙은 저장해도 남고(`hiddenRules`로 개수 표시), 같은 대상·작업·주체의 체크는 저장되지 않음(남은 규칙이 우선)
- 같은 대상·작업·주체에는 규칙 하나(`uq_acl_rule`, 대상·작업 조회에도 사용). V1 설계에 있던 `subject_type = 'ROLE'`, `action = 'EXECUTE'`는 쓰지 않아 enum에서 뺐고, V7 CHECK 제약으로 enum에 없는 값은 넣을 수 없음(새 상수를 추가하면 제약을 넓히는 마이그레이션 함께 추가). 주체 기준 조회·삭제는 `idx_acl_subject`(V6)

## 타임스탬프 및 감사 필드
- `created_at`, `updated_at`은 DB 트리거 대신 JPA 엔티티의 `@PrePersist` / `@PreUpdate`로 관리
- 시각 컬럼은 시간대 없는 `TIMESTAMP`이며, 값은 저장 시간대(환경변수 `JAVABOARD_STORAGE_TIME_ZONE`, 기본 `Asia/Seoul`)의 벽시계 시각으로 저장. 서버(JVM)·DB 세션 시간대와 무관(`StorageTimeZone`이 Hibernate `hibernate.jdbc.time_zone` 설정, `Instant`를 일반 TIMESTAMP로 바인딩)
- 시각은 엔티티가 Java에서 넣음. 컬럼의 `DEFAULT CURRENT_TIMESTAMP`는 DB 세션 시간대를 따르므로 직접 SQL로 행을 넣을 때는 시각을 명시
- 저장 시간대를 바꾸려면 기존 행의 시각을 먼저 변환해야 함(기존 값은 자동으로 바뀌지 않음)

## MariaDB / MySQL 이관 체크리스트
- 자동 증가 키: PostgreSQL `BIGINT GENERATED BY DEFAULT AS IDENTITY` ↔ MySQL/MariaDB `BIGINT AUTO_INCREMENT` (JPA `@GeneratedValue(strategy = GenerationType.IDENTITY)` 유지)
- 바이너리 컬럼: `SPRING_SESSION_ATTRIBUTES.ATTRIBUTE_BYTES`는 PostgreSQL `BYTEA`, MySQL/MariaDB `LONGBLOB`
- 인덱스 구문: 최상위 `CREATE INDEX IF NOT EXISTS` 문법 차이 확인. 인덱스 삭제는 PostgreSQL `DROP INDEX 이름`(V6), MySQL/MariaDB `DROP INDEX 이름 ON 테이블`
- CHECK 제약 바꾸기(V8 `DROP CONSTRAINT`): MySQL 8.0.19+는 같은 문법, MariaDB는 `DROP CONSTRAINT`(10.2.1+)
- CHECK 제약(V7): MySQL 8.0.16+·MariaDB 10.2+에서 동작. V7의 `CAST(a.id AS VARCHAR(100))`은 MySQL에서 `CAST(a.id AS CHAR)`로 바꿔야 함
- 파티셔닝(V26)은 PostgreSQL 전용(`db/vendor/postgresql`). MySQL/MariaDB용은 파티션 없이(또는 외래 키 없이) 따로 써야 함
- DB 고유 문법(`ON CONFLICT`, 트리거 등) 사용 지양
