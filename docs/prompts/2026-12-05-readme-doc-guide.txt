더 하기전에 간단한 것부터 수정할거야

README.md의 문제 안내에 아래의 문서에 대한 것이 누락됨. 보완해줘
docs/prompt/README.md
README.md

--- 답변, Claude Opus 5.5 (Claude Code)

## 결과: README.md "문서 안내"에 빠진 문서 2개 추가

### 바뀐 점
- README.md "문서 안내" 목록에 다음 두 항목 추가
  - `README.md`: 프로젝트 소개, 기술 스택, 환경변수·실행 방법, SNS 로그인 설정, API·관리자 화면 안내(이 문서)
  - `docs/prompts/README.md`: 작업 프롬프트 기록 규칙과 진행 현황(완료된 작업, 현재 상태, 다음 진행 작업). 작업별 기록은 같은 폴더의 `YYYY-MM-DD-<작업>.txt`
  (요청의 `docs/prompt/README.md`는 실제 폴더 이름인 `docs/prompts/README.md`로 적음)

### 변경 파일
- README.md, docs/prompts/README.md(진행 현황), docs/prompts/2026-12-05-readme-doc-guide.txt

### 테스트 결과
- 문서만 변경, 코드·테스트 변화 없음(마지막 실행: 315개 중 298개 PASS, 17개 SKIP)

### 남은 일
- 없음
