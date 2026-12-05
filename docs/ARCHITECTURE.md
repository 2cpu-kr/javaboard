# javaboard 아키텍처 기준

## 기술 스택 및 실행 환경
- Java 25, Spring Boot 4.0.0, Spring Data JPA, Spring Session JDBC (세션 저장소: PostgreSQL)
- 현재 1차 대상 DB: PostgreSQL (`spring.jpa.hibernate.ddl-auto=validate`, `spring.sql.init.mode=never`)
- 스키마 변경: Flyway가 `classpath:db/migration`을 적용한 뒤 Hibernate가 매핑을 검증
- 추후 이관 대상 DB: MariaDB / MySQL

## 패키지 기준
- 루트 패키지: `com.javaboard`
- 도메인 엔티티: `com.javaboard.domain.{member,security,point,audit,analytics,settings,board,banner,message}`
  - 회원그룹(`UserGroup`, `UserGroupMember`)은 회원 기능이므로 `domain.member`(저장소는 `repository.member`)
  - `domain.security`에는 관리자 계정·역할·접근 정책(`AdminUser`, `AdminRole`, `AclPolicy`, `AccessBlock`)
- 상태·역할 값은 enum으로 저장(`@Enumerated(EnumType.STRING)`, 컬럼은 VARCHAR 그대로): `users.status` → `MemberStatus`, `admin_users.admin_role` → `AdminRole`. enum에 없는 값이 DB에 있으면 그 행을 읽을 때 오류가 나므로, 새 값은 enum에 먼저 추가
- 관리자 화면·API 컨트롤러: `com.javaboard.controller.admin.{member,account,settings,policy,audit,dashboard,board,acl,banner,wordfilter}` 기능별 패키지
  - 공통(`@AdminPage`, `AdminLayoutAdvice`, `AdminListPage`)은 `controller.admin`, 관리자 로그인 화면은 `controller.admin.login`
- 공개 화면 공통(`@SitePage`, `SiteLayoutAdvice`, 홈 `/`): `com.javaboard.controller.site`. 템플릿은 `layouts/`(default·narrow)와 `fragments/`(head·header·sidebar·footer·form)로 나눔
- 회원 로그인 화면(`/login`, `templates/login.html`, 사이트 레이아웃 사용): `controller.site.LoginPageController`
- 관리자 로그인 화면(`/admin/login`, `templates/admin/login.html`, 사이트 레이아웃·SNS 없음): `controller.admin.login.AdminLoginPageController`. 보안 설정은 체인 두 개(`/admin/**`용 `adminSecurityFilterChain`, 나머지 사이트용 `securityFilterChain`, API는 `apiSecurityFilterChain`)이며 로그인 폼 설정은 `security.SignInForms`·`security.AccountKind`가 공통으로 만듦
- SNS 로그인(OAuth2 Client): `com.javaboard.security.social` — SNS마다 `SocialProvider` 구현 빈(`NaverProvider` 등, `ConfiguredSocialProvider` 상속)을 추가하면 `SocialProviders`(ClientRegistrationRepository)가 키가 설정되고 관리자 설정 `social.<id>.enabled`가 켜진 것만 연결(설정 정의·값 읽기는 `SocialLoginSettings`, SNS마다 자동 생성). 돌아온 뒤 처리는 `SocialLoginHandler`, 애플의 cross-site POST 콜백은 `FormPostCallbackBridge`가 GET으로 바꿈. 회원 쪽 처리는 `service.member`의 `MemberSocialService`(가입·연동·해제), `SocialLinkConfirmService`(같은 이메일 계정 비밀번호 확인 연동), `SocialAccountQueryService`(마이페이지 목록)
- 공개 게시판 화면(`/boards/<코드>`, 글 보기·쓰기·답글·수정·삭제): `com.javaboard.controller.board`(`BoardReadController`, `ArticleWriteController`, 댓글 `CommentController`, 오류 화면 `BoardErrorAdvice`), 템플릿 `board/`와 조각 `fragments/board.html`, 확인 창은 공통 `site-ui/common.js`(`form[data-confirm]`), 댓글 폼 여닫기 `site-ui/board.js`
- 회원 화면 컨트롤러(회원가입 `/register`, SNS 가입·연동 화면 `/register/social`·`/login/social/link`, 마이페이지 `/my/**`): `com.javaboard.controller.member`. 서버 렌더링 폼 공통(`FormErrors`)은 `controller`
- 화면 자원: 관리자 `static/admin/*-ui`(로그인 필요), 공개·회원 화면 `static/site-ui`(누구나), 각각 Tailwind로 따로 빌드(`admin.css`, `site.css`)
- 권한(ACL): 판정 규칙·주체 값(`AclDecision`, `AclSubject`)은 `com.javaboard.security.acl`(회원 ACL·관리자 메뉴 공용, 의존 방향은 서비스 → 보안 한쪽). 회원 대상 권한은 `com.javaboard.service.acl` — 주체 종류마다 `service.acl.subject.AclSubjectSource` 빈(모든 방문자·모든 회원·그룹·회원, `@Order` 순서가 권한 표 행 순서), 메서드 보안 연결 `AclPermissionEvaluator`, 회원 완전 삭제·그룹 삭제(`MemberGroupDeletedEvent`) 때 규칙 정리 `AclSubjectCleaner`. 대상 종류마다 `AclResourceType` 구현 빈(종류 이름, 관리하는 관리자 메뉴, 줄 수 있는 권한, 존재 확인, 상위 대상)을 추가하면 `AclResourceTypes`에 연결. 판정은 `MemberAclService.hasPermission`·목록용 `allowedKeys`(상속 단계마다 규칙 쿼리 1번, 회원 주체는 요청당 1번 계산 `security.RequestMemo`, 메서드 보안 `@PreAuthorize("hasPermission(#id, 'BOARD', 'READ')")`은 `service.acl.AclPermissionEvaluator`가 연결), 규칙 계산은 `AclDecision`, 관리자 화면용 표 조회·저장은 `AclRuleService`(API `GET/PUT /api/admin/acl/{resourceType}/{resourceKey}`). 관리자 메뉴 권한은 `com.javaboard.security.menu` — 관리자 컨트롤러마다 `@AdminMenu(키, 라벨)`(메뉴 목록 `AdminMenuRegistry`), 요청 검사 `AdminMenuInterceptor`(GET·HEAD는 보기, 나머지는 관리), 판정·사이드바 숨김 `AdminMenuAccess`(관리자 규칙은 요청당 쿼리 1번), 관리자별 부여 `service.admin.AdminPermissionService`
- 서비스: `com.javaboard.service.{member,admin,audit,settings,policy,point,analytics,acl,board}` 기능별 패키지(게시판: 그룹·게시판 관리 `BoardGroupAdminService`·`BoardAdminService`, ACL 대상 종류 `BoardGroupAclType`·`BoardAclType`, 이름·권한 목록 `BoardAcl`, 공개 화면용 게시판 열기·권한·메뉴 `BoardAccess`, 글 조회 `ArticleQueryService`·변경 `ArticleService`, 댓글 조회 `CommentQueryService`·변경 `CommentService`, 홈 위젯 `BoardHomeService`; 글쓴이 이름은 `service.member.MemberDisplayNames`), 조회(`*QueryService`)와 변경 서비스를 나눔
- 감사 로그(`domain/audit`, `repository/audit`, `service/audit`, `controller/admin/audit`): 목적별 4개 테이블(관리자·회원·게시판·보안, `AuditLogKind`)마다 엔티티(공통 `AuditLogEntry`)·리포지토리(공통 `AuditLogRepository`)·조회(`AuditLogReader` 하위 클래스)·관리자 화면 컨트롤러(`@AdminMenu` 메뉴별, 공통 `AuditLogScreen` + `admin/audit-logs.html`). 기록은 `AuditRecorder` 하나가 작업 상수의 `kind()`를 확인하고 해당 테이블에 씀
- 배너(`domain/banner`, `repository/banner`, `service/banner`, `controller/admin/banner`, 공개 `controller/banner`): 관리는 `BannerGroupAdminService`·`BannerAdminService`, 이미지 저장·검사는 `BannerImageStore`(디스크 `javaboard.banner.upload-dir`, 내용으로 형식 확인), 화면 표시는 `SiteBanners`(빈 이름 `siteBanners`, 살아 있는 배너 목록 캐시 + `BannersChangedEvent`로 비움, 템플릿 `fragments/banner :: slot('위치')`), 노출·클릭 집계는 `BannerCounter`(메모리에 모았다가 관리자가 정한 주기 `banner.stats_flush_seconds`마다 `BannerStatsWriter`가 DB 방언 없는 갱신→없으면 추가 방식으로 씀, `config/SchedulingConfig`), 통계 조회 `BannerStatsQueryService`, 설정 `BannerSettings`. 애드센스가 보이는 동안만 공개 화면이 구글 광고 주소를 허용하는 CSP를 받음(`config/PageContentSecurityPolicy` + `controller/site/BannerPageAdvice`)
- 쪽지(`domain/message`, `repository/message`, `dto/message`, `service/message`, `controller/message`): 보내기·삭제 `MessageService`(받는 사람 닉네임 확인은 `MemberLookup.activeByNickname`, 하루 발송 한도 `MessageSettings`), 쪽지함·읽기·안 읽은 수 `MessageQueryService`, 차단 `MessageBlockService`, 완전 삭제 정리 `MessageMemberCleaner`. 화면은 사이트 레이아웃이 아닌 쪽지 창 레이아웃 `layouts/popup.html`(탭은 `fragments/message :: tabs`), 헤더·사이드바의 ✉ 링크와 안 읽은 수 뱃지는 `fragments/message :: link`·`badge`(`MessageBadgeAdvice`가 `unreadMessages` 제공), 글쓴이 옆 "쪽지"는 `fragments/message :: sendTo`. `a[data-popup]` 새 창 열기·쪽지 창에서 원래 화면 뱃지 갱신·`form[data-confirm]`은 모든 공개 화면 공통 `site-ui/common.js`, 받는 사람 고르기는 `site-ui/messages.js`
- 금지어(`service/wordfilter`, `dto/wordfilter`, `controller/admin/wordfilter`, 테이블 없음 — 사이트 설정 3개): 목록 정의 `WordFilterList`, 비교 규칙 `WordFilterText`(글자·숫자만 남기고 소문자), 찾기 `WordMatcher`(허용어를 먼저 지우고 포함 여부), 캐시와 검사 `WordFilter`, 글 필드 검사 애너테이션 `@NoBannedWords`(검사기는 Spring이 `WordFilter`를 넣어 만듦), 관리자 저장 `WordFilterAdminService`(`SiteSettingService`로 저장·감사)
- 세션 테이블(`SPRING_SESSION`, `SPRING_SESSION_ATTRIBUTES`): V1 마이그레이션이 만들고 Spring Session JDBC가 사용하며(쿠키 이름 `SESSION`, 30분 유휴 만료), 별도 JPA 엔티티를 두지 않음. 세션이 DB에 있으므로 재시작 후에도 로그인이 유지되고 여러 서버가 세션을 공유함

## 운영 원칙
- 민감한 DB 접속 정보는 환경변수(`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`)로 주입. SNS 키도 환경변수(`JAVABOARD_OAUTH_*`)로만 주입
- 시간대: DB 저장 시각은 `JAVABOARD_STORAGE_TIME_ZONE`(기본 `Asia/Seoul`, `config/StorageTimeZone`), 화면 표시 시각은 사이트 설정 `site.time_zone`(`DisplayTime`). 둘 다 서버 시간대와 무관
- 코드 작성·수정·테스트는 AI 코딩 도구(Claude Code)가 이 저장소 기준으로 수행하고, 스키마·도메인 정책·작업 단위는 설계 문서 기준으로 협의 후 반영
