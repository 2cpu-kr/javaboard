# manual/

관리자 매뉴얼의 원본입니다. `main`에 이 폴더가 바뀌어 올라가면 `.github/workflows/manual.yml`이 GitHub Pages로 올립니다.

- 화면 사진: `scripts/manual-screenshots.sh`가 테스트 서버(H2)에 예시 데이터를 넣고 관리자 화면을 찍어 `assets/images`에 둡니다. 관리자 화면을 바꾸면 다시 찍습니다.
- 그림 넣기: `![설명]({{ '/assets/images/<이름>.png' | relative_url }})`
