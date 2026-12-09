README.md의 설치를 보면, 1에서 준비물 jdk postgres node.js를 준비할 필요가 없다고 했어. 진짜 설치를 안해도 되? 2에서 빈DB와 계정을 만들고 .env를 준비하라는거는 뭐야?
(답: JDK 25와 PostgreSQL은 꼭 설치해야 하고 Node.js만 필요 없음. 2는 PostgreSQL에 전용 계정과 빈 DB를 만들고, 그 접속 정보를 .env의 DB 세 줄에 적는 것. README 1·2번을 헷갈리지 않게 고치자고 제안)
설치의 앞부분을 고치고 commit을 해줘. 이제는 읽으면서 수정하고 싶어

사용자 결정:
- README "설치"의 앞부분을 고치고 커밋(푸시는 하지 않음). 이후는 메인테이너가 읽으면서 직접 고침

--- 답변, Claude Opus 5.5 (Claude Code)

제안하고 반영한 것
- "준비물: JDK 25, PostgreSQL. Node.js는 필요 없습니다."가 셋 다 필요 없다는 뜻으로 읽힐 수 있어, 설치할 프로그램(JDK 25, PostgreSQL 13 이상·16 권장, git)과 설치하지 않아도 되는 것(Node.js, Gradle)을 나눠 씀
- DB 준비와 .env 준비를 두 단계로 나눔: PostgreSQL에 계정과 빈 DB(테이블은 만들지 않음), 그다음 .env의 DB 세 줄을 그 값으로 바꿈

변경 내용
- README.md "설치" 1~3번을 1~4번으로 풀어 쓰고, 뒤 번호를 5·6으로 바꿈(내용은 INSTALL.md 1·3·4절과 같음)

재사용한 공통 코드
- 없음(문서만)

새로 분리한 공통 코드
- 없음

변경 파일
- README.md
- docs/prompts/README.md

테스트
- 돌리지 않음(문서만 바꿈)

남은 일·확인하지 못한 것
- 메인테이너가 README·INSTALL을 읽으면서 직접 고칠 예정
