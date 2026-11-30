# 편집기 플러그인 4종 (Eclipse 3.6.2)

다크 테마와 따로 쓰는 작은 플러그인 네 개입니다. 각각 독립된 jar라서 필요한 것만 골라 설치할 수 있습니다.

| jar | 기능 |
|---|---|
| `eclip.brackets_1.0.0.jar` | 괄호 짝 색 구분: `( ) [ ] { }`를 중첩 깊이마다 금색 → 분홍빛 보라 → 파랑 순으로 칠함 (C, C++, Java 파일) |
| `eclip.indentguides_1.0.0.jar` | 들여쓰기 안내선: 들여쓰기 칸에 단계마다 옅은 세로선 (모든 텍스트 편집기) |
| `eclip.recentfiles_1.0.0.jar` | 최근 파일 빠른 전환: `Ctrl+Alt+E` 또는 Navigate > Recent Files... |
| `eclip.minimap_1.0.0.jar` | 미니맵: 지금 편집기 파일 전체를 축소해 보여 주는 뷰. 클릭·끌기로 그 위치로 이동 |

## 미니맵 여는 법
- Window > Show View > Other... > **Eclip > Minimap**. 뷰 탭을 편집기 오른쪽 가장자리로 끌어다 놓으면 VS Code처럼 씁니다.
- 새로 만들거나 Window > Reset Perspective 한 C/C++·Java·Resource 원근에서는 처음부터 편집기 오른쪽에 붙어 나옵니다.
- 한 줄을 2픽셀, 글자 하나를 1픽셀로 줄여 편집기 구문 색 그대로 그리고, 편집기에 보이는 부분은 밝은 띠로 표시합니다.
  파일이 뷰보다 길면 편집기 스크롤에 맞춰 미니맵도 같이 움직입니다. 다른 편집기로 바꾸면 그 파일을 따라갑니다.
- 뷰 너비는 120~150픽셀 정도가 알맞습니다(글자 하나가 1픽셀).
- 탭이 여러 개인 편집기(.xml·.xsql의 WTP XML 편집기 등)는 Source 탭의 글 영역을 따라갑니다. Design 탭에서는
  비어 보일 수 있고 Source 탭으로 바꾸면 다시 그려집니다. (XML 편집기에서는 시험하지 못했습니다.)

## 설치
1. Eclipse 종료
2. 원하는 jar를 `<Eclipse 설치 폴더>\dropins\`에 복사
3. `eclipse.exe -clean`으로 한 번 실행

## 쓰는 법
- **괄호 색:** 따로 할 것 없이 C/C++/Java 파일을 열면 적용됩니다. 주석·문자열 안의 괄호는 세지 않습니다.
  어두운 편집기에서는 밝은 색, 밝은 편집기에서는 진한 색을 씁니다.
- **들여쓰기 안내선:** 탭 폭(편집기 설정)마다 선 하나. 빈 줄은 위아래 줄 중 작은 들여쓰기를 따라 선이 이어집니다.
- **최근 파일:** `Ctrl+Alt+E` → 최근에 연 파일 목록(최대 50개, 워크스페이스마다 저장). 글자를 치면 이름·폴더로 걸러지고,
  위/아래로 고르고 Enter로 엽니다. 바로 전에 보던 파일이 먼저 선택되어 있어서 `Ctrl+Alt+E`, Enter로 두 파일을 오갈 수 있습니다.
  팝업에서 `Ctrl`을 누른 채 `E`를 다시 누를 때마다 다음 파일로 내려가고(끝에서 처음으로, `Shift`와 함께면 거꾸로),
  그 뒤 `Ctrl`에서 손을 떼면 선택한 파일이 바로 열립니다(`Ctrl+Tab`처럼).
  단축키는 Window > Preferences > General > Keys 에서 "Recent Files"로 바꿀 수 있습니다. `Ctrl+E`로 쓰려면 같은 키를 쓰는
  "Quick Switch Editor"를 먼저 Unbind Command 하세요.

## 끄기
- jar를 빼고 `eclipse.exe -clean`, 또는 Window > Preferences > General > Startup and Shutdown 에서 체크 해제
- 실행 인자: `-Declip.brackets=off`, `-Declip.indentguides=off`

## 확인한 환경
Eclipse 3.6.2 + CDT 7.0.2 시험 복사본(Windows 11, JDK 21 32bit)에서 C++ 파일로 확인
(`screenshots\editor-plugins.png`, `screenshots\recent-files.png`). 실제 사용 설치본에서는 시험하지 못했습니다.
