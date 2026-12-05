# AGENTS.md — javaboard 작업 규칙

## 역할 분담
- 설계, 스키마, 도메인 정책, 작업 범위 결정은 협의 후 반영합니다.
- 코드 작성, 수정, 테스트 및 빌드 확인은 이 저장소 기준으로 수행합니다.

## 핵심 제약 및 원칙
1. 루트 패키지 및 구조: 루트 패키지는 com.javaboard이며, 엔티티는 com.javaboard.domain.*에 위치합니다.
2. 스키마 및 엔티티 보존: 스키마의 유일한 기준은 Flyway 마이그레이션(src/main/resources/db/migration)입니다. 마이그레이션과 domain 엔티티의 컬럼명, 제약조건, 타입을 임의로 변경하지 마세요. 필요한 변경은 먼저 협의 후 새 버전의 마이그레이션으로 반영하고, 적용된 마이그레이션은 수정하지 않습니다.
3. DB 이관 호환성: PostgreSQL에서 MariaDB/MySQL로 이관할 수 있도록 @GeneratedValue(strategy = GenerationType.IDENTITY)를 유지하고, 특정 DB 방언 종속 문법이나 트리거 의존 로직을 넣지 마세요.
4. 감사 필드: created_at, updated_at은 엔티티의 @PrePersist / @PreUpdate로 관리합니다.
5. 작업 단위: 한 번에 너무 넓은 범위(예: 전체 CRUD + 컨트롤러 + 보안 설정 한 번에)를 바꾸지 말고, 요청한 단위(예: Repository, 시드 로더, 서비스)에 집중하세요.
6. 확장성·모듈화·중복 방지: 모든 개발·수정에 아래 "코드 구조와 재사용" 규칙을 적용합니다.
7. 시각 기록은 서버 시간대와 무관하게: 서버가 서비스 지역과 다른 시간대에 있을 수 있으므로(예: 서버는 미국, 서비스는 한국) 모든 시각·날짜는 환경설정에서 지정한 시간대 기준으로 저장합니다.
   - 저장 시간대: `JAVABOARD_STORAGE_TIME_ZONE`(`config/StorageTimeZone`, 기본 `Asia/Seoul`). 화면 표시는 서비스 시간대(`DisplayTime`)
   - 시각은 `Instant.now()`로 넣고, 날짜는 `LocalDate.now(storageTimeZone.zone())`처럼 시간대를 명시
   - 서버 시간대를 쓰는 `LocalDate.now()`·`LocalDateTime.now()`(인자 없음), `ZoneId.systemDefault()`, `new Date()`, `Calendar.getInstance()`, SQL/JPQL의 `CURRENT_TIMESTAMP`·`CURRENT_DATE`는 쓰지 않음(`ServerTimeZoneUsageTest`가 검사)

## 코드 구조와 재사용
새 코드를 쓰기 전에 이미 있는 공통 코드를 찾아 쓰고, 같은 코드를 두 번째로 쓰게 되면 그때 공통으로 분리합니다.

### 먼저 찾아볼 공통 코드
- Java
  - 상수·enum: `AuditAction`(+ `AuditActionBadges`), `MemberStatus`·`AdminRole`(엔티티에 enum으로 저장), `AdminRoles`(애너테이션용 문자열)
  - 입력 규칙: `dto/common/AccountRules`(아이디·비밀번호·닉네임·이메일 규칙과 메시지, 입력값 정규화), 확인 필드 일치는 `@FieldsMatch`, 관리용 코드(게시판·배너 그룹 등 `^[a-z][a-z0-9_]{1,29}$`, 정규화)는 `dto/common/Codes`
  - 페이징: `dto/common/PageNavigation`
  - 목록 검색(검색 대상 선택 + 검색어): 검색 값은 `dto/common/TextSearch`를 구현한 record(대상은 `SearchField` enum, 검색어 정리·페이지 링크 `link(page)`·`LIKE` 패턴 포함, 예: `ArticleSearch`·`MessageSearch`), 조건은 `repository/common/TextMatch`(`contains`·`eitherContains`), 화면은 `fragments/search :: form(주소, search, 클래스)`·`result(search, 건수, 전체 목록 주소)`
  - 시각 표시: `service/settings/DisplayTime`(서비스 시간대), 저장 시간대: `config/StorageTimeZone`
  - 통계: 기간(시작일·종료일, 기본 기간·최대 일수)은 `dto/common/DateRange.of`, 한 달을 고르는 화면(`?month=yyyy-MM`, 이전·다음 달, 그 달의 날짜·그해의 달)은 `dto/common/StatsMonth`, 값을 대신하는 해시 키(SHA-256 16진수)는 `domain/common/Sha256`, 관리자 화면 기간 입력은 `admin/stats :: period(from, to)`, 날짜별 집계 행 "수정 후 없으면 추가"(방언 upsert 없이, 별도 트랜잭션·경합 재시도)는 `repository/common/UpdateOrInsert`, 오늘 이미 센 사람·키 메모리 기억은 `service/visitor/SeenToday`
  - 설정: 한 줄에 하나인 목록 설정(신고 항목·차단 User-Agent 등)의 읽기·검사는 `service/settings/SettingLines.parse`(최대 개수·길이, 같은 항목 판단), 새 설정은 `SiteSettingDefinitions`를 구현해 `SiteSettingDefinition`(키·유형·기본값·설명·검증)으로 선언하면 시드·저장 검증이 연결됨. 값 읽기는 `CachedSetting`(TTL 캐시), 저장 후 캐시 비우기는 `SiteSettingChangedEvent`를 `@TransactionalEventListener`로 받음. 범위가 있는 정수 설정은 `SiteSettingDefinition.number`(검증 `wholeNumber`, 읽을 때 범위 밖 값 대체 `clampedNumber`)
  - 계정: `service/member/AccountService`(users+user_profiles 생성(SNS 가입은 자동 아이디·비밀번호 없음), 아이디·이메일·닉네임 중복 확인, 이메일·닉네임·비밀번호 변경, 자동 아이디 1회 변경, 비밀번호 확인), 가입 그룹 소속은 `SignupGroups`
  - 로그인 화면 분리: 관리자 `/admin/login`·회원 `/login`은 `security/AccountKind`(화면 주소·로그아웃·감사 작업)와 `security/SignInForms`(폼 로그인·로그아웃·로그인 화면 이동 설정)로 두 보안 체인에 같은 방식으로 연결. 아이디·비밀번호 입력칸은 `fragments/form :: credentials`. 로그인 실패 차단(비밀번호 대입 방어)은 `security/LoginAttemptLimiter`(IP·아이디별·IP별·계정별, 설정 `LoginLimitSettings`·`LoginLimits`, 계정 DB 기록 `AccountLockService`, 메모리 차단 `FailureLock`), 차단 안내 문구는 `LockPeriod.message` + `fragments/form :: loginLocked`
  - SNS 로그인: 새 SNS는 `security/social`에 `ConfiguredSocialProvider` 구현 빈 + application.yml 설정 + `site.css`의 `.social-<id>` 색만 추가(관리자 사용 설정 `social.<id>.enabled`는 `SocialLoginSettings`가 자동 생성). 화면 버튼은 `fragments/social :: buttons(동사)`(로그인·회원가입 화면에만, 사이드바 카드에는 없음), 비밀번호 없이 로그인시키기는 `security/SessionSignIn`, 회원 쪽 처리는 `MemberSocialService`·`SocialLinkConfirmService`·`SocialAccountQueryService`
  - 입력 규칙 애너테이션(공개·회원 폼): `@UsernameField`, `@NicknameField`, `@EmailField`(`dto/common`, 한국어 메시지 포함), 사람이 입력하는 글(제목·본문·댓글 등)의 제어 문자 거부는 `@PlainText`(`multiline = true`면 줄바꿈·탭 허용)
  - 가입 약관 동의: 가입 폼 DTO는 `dto/member/PolicyConsentForm`을 상속(이용약관·개인정보 수집·이용 `@AssertTrue`, 필드 이름 `agree<문서 id>`, 선택 동의 `optionalConsents`), 화면은 `fragments/form :: policyConsent`(필수 `consentItem`, 선택 `optionalConsent(문서, 입력 이름, 체크 여부)`, "보기" 팝업 `policyView(문서)`) + 페이지 assets에 `site-ui/consent.js`("전체 동의", 팝업 열기·닫기), 저장·회원 정보 화면의 선택 동의 변경은 `service/member/MemberConsentService`(`user_consents`, 이용약관은 `User.agreeToTerms`)
  - 회원: 조회는 `MemberQueryService`, 관리자 변경은 `MemberAdminService`, 회원 본인(가입·정보 수정·탈퇴)은 `MemberSelfService`, 화면용 변환은 `MemberViews`, 회원 찾기는 `MemberLookup`(활성 회원만 허용 `requireActive`)
  - 관리자 화면 컨트롤러: `@AdminPage`(레이아웃 값·CSRF 쿠키 자동), 목록 화면은 `AdminListPage.show`, 관리자 메뉴 항목은 `admin/layout.html`에 `admin/nav :: item(키, 아이콘, ${active})` 한 줄(주소는 `/admin/<키>`, 이름은 `@AdminMenu` label, 모르는 키는 오류)
  - 약관·방침: 문서 목록은 `service/policy/PolicyDocuments`(항목 추가 시 설정·공개 화면·관리자 폼·가입 동의가 자동 연결, 동의 방식 `PolicyConsent` 필수·선택·공개 문서, 선택 문서는 사용 설정 `policy.<id>.enabled` 자동 생성, 푸터는 `inFooter`), 읽기·저장·가입 화면 문서 목록·사용 설정은 `PolicyDocumentService`
  - 게시판 공개 화면: 게시판 열기(비활성 404)·요청자 권한 `BoardPermissions`·읽을 수 있는 게시판 메뉴(요청당 1번)는 `service/board/BoardAccess`(권한 없음 403은 `BoardAccess.require`), 글 조회 `ArticleQueryService`, 글 변경 `ArticleService`, 댓글 조회·개수 `CommentQueryService`, 댓글 변경 `CommentService`, 답글 경로 `domain/board/ReplyPath`, 추천·비추천 `ArticleVoteService`(게시판별 사용 여부 `domain/board/BoardVoting`), 투표 `service/poll`(만들기·수정·마감·삭제 `PollService`, 투표 `PollVoteService`, 화면 `PollQueryService`, 글 삭제 때 정리는 `ArticleDeletingEvent`, 화면 조각 `fragments/poll :: panel`, 날짜 입력칸 변환 `DisplayTime.fromInput`·`toInput`), 글·댓글 신고 `service/report/BoardReportService`(신고 항목 `ReportReasons`, 저장 `ReportReasonAdminService`, 관리자 목록 `BoardReportQueryService`), 글 주소 `BoardPages.postPath`, 오류 화면 `controller/board/BoardErrorAdvice`. 글쓴이 이름(탈퇴는 "탈퇴한 회원")은 `service/member/MemberDisplayNames.of(ids)`로 한 번에, 목록용 짧은 날짜는 `DisplayTime.formatShort`
  - 공개·회원 화면 컨트롤러: `@SitePage`(`SiteLayoutAdvice`가 로그인 카드 `siteMember`·서비스 시간대·저작권 연도 제공), 로그인 계정 카드는 `MemberCardService`
  - 감사: 기록은 `service/audit/AuditRecorder`(`recordAdminAction`, 회원 본인 작업은 `recordMemberAction`, 회원의 글·댓글 작업은 `recordBoardAction`(게시판 id·대상 id), 로그인·보안 실패는 `recordLoginSuccess`·`recordSecurityFailure`). 감사 테이블은 목적별 4개(`AuditLogKind`: 관리자·회원·게시판·보안, 작업 상수의 `kind()`로 결정), 엔티티 공통은 `domain/audit/AuditLogEntry`, 화면 조회는 테이블별 `AuditLogReader` 하위 클래스, 화면은 `admin/audit-logs.html` 하나를 `AuditLogScreen`으로 나눠 씀
  - 권한(ACL): 회원 대상 권한(게시판·게시판 그룹 등)은 새 대상 종류마다 `service/acl/AclResourceType` 구현 빈만 추가(상위 대상 `parentOf`로 상속), 권한을 받는 새 주체 종류(회원 등급 등)는 `AclSubjectType` 상수 + `service/acl/subject/AclSubjectSource` 구현 빈(요청자 해당 여부·키 검증·권한 표 행), 판정 규칙·주체 값은 `security/acl`(`AclDecision`, `AclSubject`), 다른 모듈의 삭제에 따른 규칙 정리는 이벤트(`MemberGroupDeletedEvent`) + `AclSubjectCleaner`, 판정은 `MemberAclService.hasPermission`(목록 화면은 `allowedKeys`로 한 번에, 상위 찾기에 쿼리가 들면 `parentsOf` 재정의) 또는 `@PreAuthorize("hasPermission(#id, '종류', '권한')")`, 관리자 화면 권한 표는 `AclRuleService`(`/api/admin/acl/{종류}/{키}`)를 그대로 사용하고 화면은 `admin/acl :: dialog` + `common-ui/acl.js`(`adminAcl.attach`, 상위 대상은 `data-parent-*`), 대상을 지울 때 규칙은 `AclRuleService.forget`, 목록에 자기 권한 여부는 `keysWithOwnRules`. 게시판 권한 대상 이름·권한 목록·새 그룹 기본 권한은 `service/board/BoardAcl`. 한 대상에 대한 요청자의 권한 전체는 `MemberAclService.permissionsOn`(상속 단계마다 쿼리 1번). 관리자 메뉴 권한: 새 관리자 컨트롤러에는 `@AdminMenu(키, label = 이름)`(같은 메뉴의 다른 컨트롤러는 키만, 서비스가 직접 검사하면 `AdminMenu.CHECKED_BY_SERVICE`)를 붙이고, 메뉴 항목 키를 같게 맞추면 권한 없는 관리자에게 숨겨짐. 서비스 안에서 검사는 `AdminMenuAccess.require(메뉴, 권한)`
  - 회원 완전 삭제: `users`를 가리키는 엔티티를 새로 만들면 그 모듈에 `MemberDataCleaner` 구현을 추가(삭제 또는 연결 끊기). 빠지면 `MemberDataCleanerCoverageTest`가 실패
  - 요청 안에서 한 번만 계산할 값(권한 규칙 등): `security/RequestMemo`
  - 배너: 화면 자리는 `fragments/banner :: slot('위치')` 한 줄(새 위치는 `domain/banner/BannerSlot` 상수 + 템플릿 한 줄), 표시·클릭은 `service/banner/SiteBanners`, 집계는 `BannerCounter`(메모리 → 주기 반영), 업로드 이미지는 `BannerImageStore`(내용으로 형식 확인), 배너가 바뀌면 `BannersChangedEvent`
  - 알림: 만들기·읽음·삭제 `service/notification/NotificationService`(다른 모듈은 이벤트만 발행 — `MessageSentEvent`·`CommentWrittenEvent`·`ArticleRepliedEvent`, 받는 쪽은 `NotificationEventListener`), 목록·안 읽은 수 `NotificationQueryService`, 알려 주는 방법(로그인 알림, 이후 웹·앱 푸시) `NotificationChannelService`·`NotificationChannel`, 새 알림 훅 `NotificationCreatedEvent`, 화면 조각 `fragments/notification :: link(클래스)`·`loginAlert`(`NotificationAdvice`가 `unreadNotifications`·`loginAlert` 제공). 기록에 남기는 제목·본문 앞부분은 `domain/common/Summary.of(글, 최대 길이)`
  - 쪽지: 보내기·삭제 `service/message/MessageService`, 쪽지함(검색 포함)·읽기·안 읽은 수 `MessageQueryService`, 차단 `MessageBlockService`, 닉네임으로 활성 회원 찾기(관리자 제외)는 `MemberLookup.activeByNickname`
  - 금지어: 회원이 쓰는 글(제목·본문·댓글·쪽지 등) 필드에는 `@NoBannedWords`(`service/wordfilter`, 글·쪽지 금지어 + 허용어), 닉네임은 `WordFilter.requireAllowedNickname`(닉네임 금지어 + 글 금지어). 비교 규칙은 `WordFilterText.normalize`(글자·숫자만, 소문자), 새 목록은 `WordFilterList` 상수
  - 방문자: 검색 로봇·모바일 판단은 `service/visitor/VisitorAgent`(배너·현재 접속자 공용), 방문자 한 명을 가리키는 해시 키(회원 id 또는 비회원 IP+브라우저, 로봇은 없음)는 `service/visitor/VisitorIdentity`(현재 접속자·일별 방문자 공용), 현재 접속자 수는 `service/presence/CurrentVisitors`(저장소는 `PresenceStore` 구현 — DB·Redis, `javaboard.presence.store`로 선택), 일별 방문자 집계·사이드바 표시는 `service/analytics/DailyVisitors`, 관리자 통계 조회는 `VisitStatsQueryService`, 게시판 검색 기록·인기 검색어 집계는 `service/search/BoardSearchLogs`(관리자 조회 `SearchStatsQueryService`)
  - 봇 차단: User-Agent 차단 규칙·일치 판단은 `service/block/UserAgentRules`(`match`, 통계 화면용 `matching`), 규칙별 차단 횟수(메모리) `BlockedAgentCounts`, robots.txt `RobotsTxt`, 관리자 저장 `BotBlockAdminService`, 필터 `security/UserAgentFilter`, 관리자 영역 판단(차단 필터 공용) `security/AdminArea`, User-Agent별 요청 집계 `service/analytics/UserAgentCounter`(조회 `UserAgentStatsQueryService`)
  - IP 차단: IPv4 주소·대역 해석·포함 여부는 `service/block/IpRange`, 요청 IP가 막혔는지는 `BlockedAddresses.isBlocked`(캐시, 바뀌면 `AccessBlocksChangedEvent`), 관리자 변경은 `IpBlockAdminService`, 차단 응답은 `security/IpBlockFilter`
  - 페이지 CSP: `config/PageContentSecurityPolicy`(기본은 엄격한 정책, 요청에 `allowAds`를 표시한 공개 화면만 광고용 정책)
  - 첨부 파일: 게시판별 규칙 `domain/board/BoardAttachments`, 글 저장 때 파일 검사·저장은 `ArticleSavedEvent`를 받는 `service/attachment/AttachmentService`(글 모듈은 이벤트만 발행), 보관 `AttachmentStore`(웹 밖 무작위 이름·작은 사본), 보내기·기록 `AttachmentFileService`, 화면 `AttachmentQueryService` + `fragments/attachment :: images|list|form` + `site-ui/attachments.js`. 내용으로 이미지 형식 판단은 `domain/common/ImageType`(배너와 공용), 업로드 파일 쓰기(임시 파일 → 이동)·무작위 이름·커밋 후/롤백 때 삭제는 `service/storage/LocalFiles`, 업로드 이름 정리·크기 표시는 `AttachmentNames`, 저장할 User-Agent 정리는 `VisitorAgent.forStorage`, 관리자 목록의 게시판 고르기는 `admin/stats :: boardFilter(주소, id, boards, boardId)`, 권한 확인 뒤 파일 보내기(`nosniff`·sandbox CSP·`no-store`)는 `controller/board/FileResponses.send` + `service/storage/FileToSend`, WebP 가로·세로 읽기는 `ImageType.webpSize`
  - 웹편집기(Tiptap): 게시판별 텍스트/웹편집기 `domain/board/BoardEditor`(`ContentFormat`), 문서 검사·HTML 만들기 `service/editor/RichDocuments`(브라우저가 보낸 HTML은 절대 쓰지 않음, 출력은 `Html`로만), 문서 요소는 `service/editor/parts`의 `DocumentNode`·`DocumentMark` 빈(레지스트리 `DocumentSchema`, 새 요소는 빈 하나 + 관리자 허용 기능 `EditorFeature` 선언 — 관리자 "웹편집기" 화면에 자동 표시), 허용 기능 설정 `EditorFeatures`(`editor.features`), 관리자 저장 `EditorPolicyAdminService`, 글 저장 때 처리 `EditorContentService`(`ArticleSavedEvent`·`ArticleDeletingEvent`), 이미지 올리기·보내기 `EditorImageService`, 정리 `EditorImageCleaner`, 글 본문 HTML 연결점은 게시판 모듈의 `service/board/ArticleBodyRenderer` 인터페이스, 게시판 삭제 알림 `BoardDeletingEvent`, 화면 조각 `fragments/editor :: box(editor)` + `site-ui/editor.js`(원본 `src/main/editor`, `scripts/build-editor.sh`로 빌드해 커밋)
  - 오류 응답: `BusinessException`(ProblemDetail로 변환, 입력 항목이 있으면 `field`), 서버 렌더링 폼에서는 `controller/FormErrors`로 항목 옆에 표시
- 템플릿
  - 공통 레이아웃: `admin/layout.html`(관리자), `layouts/default.html`(공개 화면: 헤더·본문·우측 사이드바·푸터), `layouts/narrow.html`(폼 화면: 사이드바 없음), `layouts/popup.html`(쪽지 창: 탭과 본문만)
  - 공개·회원 화면 조각: `fragments/social.html`(SNS 버튼), `fragments/head.html`, `header.html`(로고=홈, 로그인 후 계정 링크·모바일 햄버거; 비로그인은 로고만), `sidebar.html`(로그인/프로필 카드), `footer.html`, `message.html`(쪽지 창 탭 `tabs(현재)`, 안 읽은 수 `badge`, ✉ 링크 `link(클래스)`, 이름 옆 "쪽지" `sendTo(닉네임)` — 모두 `data-popup`으로 쪽지 창에 열림), `board.html`(게시판 탭 `tabs`, 목록 행 `row(row, href)`, 제목 `title(row)`, 페이지 `pagination(nav, base, search)`, 댓글 폼 `commentForm(id, action, parentId, content, 버튼, 접힘)` — 여닫기는 `site-ui/board.js`의 `button[data-toggle]`), `policy.html`(약관·방침 본문 `document(policy)` — 공개 화면과 가입 팝업 공용), `banner.html`(배너 자리 `slot(위치)`), `form.html`(`field(이름, 라벨, 유형, autocomplete, 필수 여부, 도움말)` — 필수 항목은 라벨 옆 빨간 `*`, 폼 위에는 `requiredNote`; 관리자 폼은 `required` 입력의 라벨에 `requiredMark`를 직접 넣음(`RequiredFieldMarkTest`가 검사, 선택 항목에 "(선택)" 문구 금지); `globalErrors`, `policyConsent`(가입 약관 동의), `submit`)
  - 조각: `admin/nav.html`(관리자 메뉴 항목), `admin/pagination.html`, `admin/badges.html`(활성/비활성 `active` 포함), `admin/dialogs.html`(대화상자 오류 상자 `errors`, 버튼 줄 `formActions`·`confirmActions`)
- 공개·회원 화면 스크립트: `static/site-ui/common.js`(모든 공개 화면이 불러옴: `form[data-confirm]` 확인 창, `a[data-popup]`을 쪽지 창으로 열기, 쪽지 창에서 원래 화면 ✉ 뱃지 갱신), 화면별 스크립트(`board.js`, `messages.js` 등)는 그 화면에만
- 관리자 스크립트
  - `static/admin/common-ui/`의 공통 파일(레이아웃이 모든 관리자 화면에 불러옴)
    - `api.js`: `adminApi.client(경로)`(요청·CSRF·오류 변환), `adminApi.showErrors`
    - `dialogs.js`: 닫기 버튼, `adminDialogs.confirmEach`(행 버튼 → 확인 대화상자 → 요청 → 새로고침), `adminDialogs.editor`(등록·수정 겸용 폼 대화상자: 채우기·저장·완료 문구만 넘김, 완료 문구는 저장 응답도 받음, 수정 때 읽기 전용 칸)
    - `acl.js`(권한 표가 필요한 화면만 불러옴): `adminAcl.attach(버튼)`
    - `notice.js`: `adminNotice.show`/`reloadWith`
    - `nav.js`: 왼쪽 메뉴(사이드바 안에서 스크롤)에서 현재 화면 항목이 안 보이면 보이게 스크롤
  - 화면 공통 기능은 여기에 두고 각 화면 스크립트는 그것을 씁니다.
- 테스트
  - `support/WebIntegrationTest`(폼 제출 `submitForm`, CSRF 토큰 없이 보내기 `postForm` — 값이 컬렉션이면 같은 이름으로 여러 번 보냄, 게시판 테스트는 `controller/board/BoardWebTest`(회원·게시판 시드, 글 쓰기 도우미), 회원 로그인 `loginMember`, 리다이렉트 위치 `location`, 최근 감사 행 `lastAudit` 포함), SNS 흐름은 `support/FakeSocialServer.shared()`(4개 SNS 흉내, `src/testFixtures`에 있어 개발 서버 `bootRunFakeSns`도 같이 사용), 브라우저 스크린샷은 `BrowserTestSupport.screenshot`, 가로 스크롤 없음 확인은 `expectNoSidewaysScroll`, `controller/admin/AdminWebTestSupport`, `support/*`의 도우미(테스트가 실제 DB에 붙지 않게 막는 `support/TestDatabaseGuard`(H2·PostgreSQL 마이그레이션 테스트의 임시 스키마만 허용), 소스 규칙 검사는 `support/SourceRules`, 브라우저 테스트는 `support/BrowserTestSupport` + 각 클래스에 `@BrowserTest`)

### 규칙
1. 복사·붙여넣기 금지: 다른 파일의 코드 블록(대략 5줄 이상)을 그대로 옮겨 쓰지 않습니다.
   - 두 곳 이상에서 필요하면 공통 클래스·조각·스크립트로 분리하고, 기존 사용처도 함께 바꿉니다.
   - Java, 템플릿, JS, 테스트 모두 같습니다.
2. 확장은 추가로: 새 기능(새 화면, 새 설정, 새 모듈)을 넣을 때 중앙 클래스의 `if`/`switch` 분기나 하드코딩 목록에 항목을 덧붙이는 구조를 만들지 않습니다.
   - 대신 인터페이스 구현 빈 주입(`List<인터페이스>`), 정의 목록(레지스트리), 마커 애너테이션, 이벤트(`@TransactionalEventListener`)처럼 새 클래스를 추가하기만 하면 연결되는 방식을 씁니다.
3. 한 클래스에 한 책임: 서비스가 대략 250줄 또는 생성자 의존성 8개를 넘으면 책임별로 나눕니다(예: 조회와 기록, 목록과 완전 삭제).
   - 컨트롤러는 요청·응답 변환만 하고, 업무 규칙과 검증은 서비스나 공통 규칙에 둡니다.
4. 모듈 경계:
   - 기능 코드는 해당 기능 패키지(예: `service/member`, `controller/admin/member`)에 둡니다. 패키지 기준은 docs/ARCHITECTURE.md "패키지 기준"을 따릅니다.
   - 다른 기능의 내부 구현 대신 공개된 서비스 메서드를 통해 씁니다.
   - 회원 완전 삭제처럼 여러 모듈 데이터를 다루는 작업은 각 모듈이 자기 처리를 제공하는 방식으로 만듭니다.
5. 기존 중복 처리:
   - 작업하는 범위 안에서 중복을 발견하면 함께 정리합니다.
   - 범위 밖이면 고치지 말고 결과 요약과 `docs/prompts/README.md` "3. 다음 진행 작업"에 남깁니다.
6. 협의가 필요한 정리: 엔티티·패키지 이동, 스키마 변경, 공개 API(URL·JSON 형식) 변경이 필요한 리팩터링은 먼저 협의합니다.
7. 결과 기록: 작업 결과 요약(`docs/prompts/*.txt`)에 재사용한 공통 코드와 새로 분리한 공통 코드를 적습니다.

## 참고 문서
- README.md
- docs/ARCHITECTURE.md
- docs/DB_DESIGN.md
- docs/DOMAIN_RULES.md
