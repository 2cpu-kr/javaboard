# AGENTS.md — javaboard 작업 규칙

## 역할 분담
- 설계, 스키마, 도메인 정책, 작업 범위 결정은 협의 후 반영합니다.
- 코드 작성, 수정, 테스트 및 빌드 확인은 이 저장소 기준으로 수행합니다.

## 핵심 제약 및 원칙
1. 루트 패키지 및 구조: 루트 패키지는 com.javaboard이며, 엔티티는 com.javaboard.domain.*에 위치합니다.
2. 스키마 및 엔티티 보존: 스키마의 유일한 기준은 Flyway 마이그레이션(src/main/resources/db/migration)입니다. 마이그레이션과 domain 엔티티의 컬럼명, 제약조건, 타입을 임의로 변경하지 마세요. 필요한 변경은 먼저 협의 후 새 버전의 마이그레이션으로 반영하고, 적용된 마이그레이션은 수정하지 않습니다.
   - 게시판 스킨이 글마다 값을 저장해야 하면 `articles`의 여분 칸(`extra_1`~`extra_5`, `extra_num_1`·`extra_num_2`, `extra_date_1`, V44)을 `SkinField`로 먼저 쓰고, 테이블 칸 추가는 여분 칸으로 안 되는 경우로 최소화합니다(docs/FEATURES.md "Skin fields").
   - 게시판 단위로 스킨 값(수수료, 한도 등)이 필요하면 `boards`에 칸을 추가하지 말고 `BoardSkin.options()`에 `SkinOption`으로 선언해 `boards.skin_options`에 둡니다(관리자 게시판 화면의 "스킨 설정", docs/FEATURES.md "Skin settings").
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
- `docs/COMMON_CODE.md`에 영역별(Java·템플릿·스크립트·테스트)로 정리되어 있습니다. 새 코드를 쓰기 전에 해당 영역을 찾아보고, 공통 코드를 새로 분리하면 그 목록에 추가합니다.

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

## 설치 매뉴얼
- `INSTALL.md`는 git에서 소스를 받아 설치하는 사람을 위한 매뉴얼입니다.
- 설치 관련 사항(환경변수, 필요 프로그램·버전, DB 준비, 빌드·실행 방법, 업로드 폴더, 운영 프로필·프록시, 첫 관리자 만들기, 업데이트 절차)이 바뀌면 같은 작업에서 `INSTALL.md`를 고칩니다.
- README.md "설치" 절은 `INSTALL.md`를 가리키게 둡니다.
- `.env.bak`은 배포용 샘플 `.env`(가짜 값만)입니다. `.env`·`application*.yml`·코드에서 환경변수가 생기거나 바뀌거나 없어지면 같은 작업에서 `.env.bak`도 고칩니다(`EnvSampleTest`가 yml 변수를 검사). 실제 비밀번호·키·토큰은 넣지 않습니다.

## 개발 매뉴얼 (받아서 쓰는 사람용)
- `DEVELOPMENT.md`는 javaboard를 받아 자기 사이트에 맞게 고치는 사람을 위한 매뉴얼입니다.
- 사용자 화면은 배포 파일(`src/main/**`)이 아니라 `custom/` 폴더(`JAVABOARD_CUSTOM_DIR`, git 제외)에 같은 경로로 복사해 고칩니다. 템플릿과 `/site-ui/**` 파일은 파일 단위로 덮어쓰고, `custom.css`·`custom.js`는 모든 사이트 화면에 붙습니다(`config/custom/CustomFiles`).
- 관리자 템플릿, 관리자 화면이 쓰는 조각(`fragments/form`·`editor`·`policy`)과 관리자 화면이 읽는 사이트 파일(`editor.js`·`rich.css`)은 덮어쓸 수 없습니다(`ProtectedTemplates`가 자동으로 찾음).
- 사이트 템플릿 구조·화면 값·`custom/` 동작·CSP 규칙·스킨 확장·업데이트 절차가 바뀌면 같은 작업에서 `DEVELOPMENT.md`를 고치고, 복사해 쓰는 사람이 옮겨야 할 템플릿 변경(값 이름, 필수 `id`·`data-*`, 보안 수정)은 작업 기록에 적습니다.

## 참고 문서
- README.md
- INSTALL.md (설치·배포·업데이트)
- DEVELOPMENT.md (받아서 쓰는 사람의 화면 고치기·확장)
- docs/ARCHITECTURE.md
- docs/DB_DESIGN.md
- docs/DOMAIN_RULES.md
- docs/FEATURES.md (기능별 규칙)
- docs/COMMON_CODE.md (공통 코드 목록)
