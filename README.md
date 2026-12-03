# eclip: Eclipse 3.6.2 다크 테마와 편집기 플러그인

[English](#english) | 한국어

CSS 테마가 없는 Eclipse 3.6.2(Helios, Windows 32bit)를 위한 플러그인 7종입니다.
다크 테마, Shift 휠 가로 스크롤, 그리고 괄호 색·들여쓰기 안내선·헤더 없는 멤버 색·최근 파일·미니맵 같은 편집기 플러그인입니다.
모두 `dropins` 폴더에 jar 하나씩만 넣으면 되고, 서로 독립이라 필요한 것만 골라 설치할 수 있습니다.
Java 5 바이트코드로 빌드해서 Eclipse가 어떤 자바(5 ~ 21)로 돌아도 로드됩니다.

| 전 (기본 화면) | 후 (eclip.darktheme) |
|---|---|
| ![기본 화면](dist/screenshots/before-white.png) | ![다크 테마](dist/screenshots/after-editor.png) |

## 플러그인 한눈에 보기

| jar ([`dist/`](dist)) | 기능 | 안내서 |
|---|---|---|
| `eclip.intellijtheme_1.0.0.jar` | 다크 테마 (IntelliJ 다크 색) | [README-다크테마.md](dist/README-다크테마.md) |
| `eclip.hscroll_1.0.0.jar` | Shift + 휠 가로 스크롤, Ctrl + 휠 빠른 세로 스크롤 | [README-가로스크롤.md](dist/README-가로스크롤.md) |
| `eclip.brackets_1.0.0.jar` | 괄호 짝 색 구분 (무지개 괄호) | [README-편집기플러그인.md](dist/README-편집기플러그인.md) |
| `eclip.indentguides_1.0.0.jar` | 들여쓰기 안내선 (커서 블록 강조) | [README-편집기플러그인.md](dist/README-편집기플러그인.md) |
| `eclip.members_1.0.0.jar` | 헤더 없이 C/C++ 멤버·매크로 색 | [README-편집기플러그인.md](dist/README-편집기플러그인.md) |
| `eclip.recentfiles_1.0.0.jar` | 최근 파일 팝업 (`Ctrl+Alt+E`) | [README-편집기플러그인.md](dist/README-편집기플러그인.md) |
| `eclip.minimap_1.0.0.jar` | 코드 미니맵 뷰 | [README-편집기플러그인.md](dist/README-편집기플러그인.md) |

다크 테마 jar는 예전에 `eclip.darktheme_1.0.0.jar`라는 이름이었습니다. 플러그인 ID는 지금도 `eclip.darktheme`입니다.

## 플러그인

### eclip.darktheme (다크 테마, `eclip.intellijtheme_1.0.0.jar`)

- 색은 IntelliJ 다크 테마(New UI)와 같음: 편집기·콘솔 `#1E1F22`, 뷰·패널 `#2B2D30`, 구문 색도 IntelliJ와 같음
- 에디터 배경·글자색, Java·C/C++(CDT)·XML(WTP, .xsql) 구문 색, 자동완성 팝업, 콘솔
- C/C++ 편집기는 CLion(IntelliJ의 C/C++ IDE)처럼: 굵은 글씨 없음, 전역 변수·매크로 색, 라이브러리 함수 호출은 보통 글자색
- 뷰(패키지 탐색기, Outline, Problems 등)의 트리·표·배경, 탭, 스크롤바
- 트리·표의 선택 줄을 IntelliJ 선택 색으로, 마우스 올림 팝업(hover)·자동완성 설명 팝업도 어둡게
- 어두운 배경에서 안 보이는 글자색(프레임워크가 넣은 파란 파일명, Ant 콘솔의 파랑·검정 메시지 등)을
  같은 색 계열로 밝게 다시 그림 (WCAG 명암비 4.5:1 미만일 때만)
- 어두운 화면에 검정으로 남던 글씨(상태 표시줄, 그룹 상자 제목, SQL 글 영역, 툴바 버튼 글자 등)를 밝게
- 툴바 ▼ 화살표, 입력창·콤보·체크박스, 표의 열 제목 줄·격자선, 날짜 선택·달력, 폼 편집기(PDE 등),
  비교 화면(Compare)의 변경 표시
- 프레임워크가 표·트리의 칸마다 정한 밝은 배경색(입력 칸 흰색, 필수 칸 노랑 등)과 칸 안의 입력 컨트롤(글상자, CCombo,
  체크박스, 셀 편집기)을 같은 색 계열의 어두운 색으로 바꿈

자세한 동작, 측정값, 끄는 방법: [dist/README-다크테마.md](dist/README-다크테마.md)

### eclip.hscroll (Shift + 휠 가로 스크롤 / Ctrl + 휠 빠른 세로 스크롤)

- Shift + 휠 위 = 왼쪽, Shift + 휠 아래 = 오른쪽. 거리는 세로 스크롤 한 칸과 같음
- Ctrl + 휠 위 = 위로 빠르게(5배), Ctrl + 휠 아래 = 아래로 빠르게(5배)
- 편집기(Java, C, XML, 텍스트)와 트리 화면(Package Explorer, Project Explorer, Navigator, nexcore 탐색기, C/C++ Projects 등)
- 편집기는 SWT 공개 API만, 트리는 SWT 내부 기능(32bit)으로 스크롤. 다크 테마와 별개로 설치·제거

자세한 내용: [dist/README-가로스크롤.md](dist/README-가로스크롤.md)

### 편집기 플러그인 5종 (따로 설치)

![편집기 플러그인](dist/screenshots/editor-plugins.png)

- **eclip.brackets (괄호 색):** `( ) [ ] { }`를 중첩 깊이마다 호박색 → 청보라 → 회청록 순으로 칠합니다(C, C++, Java 파일).
  주석·문자열 안의 괄호는 세지 않습니다. 구문 색과 밝기를 맞추고 어느 구문 색과도 헷갈리지 않는 색으로 골랐습니다.
- **eclip.indentguides (들여쓰기 안내선):** 들여쓰기 칸에 탭 폭마다 옅은 세로선을 그립니다(모든 텍스트 편집기).
  빈 줄은 위아래 줄 중 작은 들여쓰기를 따라 선이 이어지고, 커서가 있는 블록의 선은 한 단계 밝게 그립니다.
- **eclip.members (헤더 없는 멤버·매크로 색):** 헤더가 로컬에 없어 CDT가 구조체를 모를 때도, 코드 모양만 보고
  `obj.field`·`p->field`의 멤버 이름에 필드 색, `MAX_LEN` 같은 대문자 이름에 매크로 색을 넣습니다(C, C++ 파일).
  호출(`p->func(x)`), `ORDER_REQ *req`처럼 타입으로 쓰인 대문자 이름, 주석·문자열은 건드리지 않습니다.
- **eclip.recentfiles (최근 파일):** `Ctrl+Alt+E` 또는 Navigate > Recent Files...로 최근에 연 파일 목록(최대 50개,
  워크스페이스마다 저장)을 띄웁니다. 글자를 치면 이름·폴더로 걸러지고, `Ctrl`을 누른 채 `E`를 반복하면
  `Ctrl+Tab`처럼 다음 파일로 넘어갑니다.
- **eclip.minimap (미니맵):** 지금 편집기 파일 전체를 구문 색 그대로 축소해 보여 주는 뷰입니다. 클릭·끌기로 그 위치로 이동합니다.
  Window > Show View > Other... > **Eclip > Minimap**으로 엽니다.

| 최근 파일 | 미니맵 |
|---|---|
| ![최근 파일](dist/screenshots/recent-files.png) | ![미니맵](dist/screenshots/minimap.png) |

헤더 없는 C 파일의 멤버·매크로 색과 커서 블록 안내선:

![멤버·매크로 색](dist/screenshots/member-colors.png)

자세한 내용: [dist/README-편집기플러그인.md](dist/README-편집기플러그인.md)

## 설치

1. Eclipse를 종료합니다.
2. [`dist/`](dist)에서 원하는 jar를 `<Eclipse 설치 폴더>\dropins\`에 복사합니다.
   - 다크 테마: `eclip.intellijtheme_1.0.0.jar`
     (예전 이름 `eclip.darktheme_1.0.0.jar`가 dropins에 있으면 지웁니다. 같은 플러그인입니다)
   - 가로 스크롤: `eclip.hscroll_1.0.0.jar`
   - 편집기 플러그인: `eclip.brackets_1.0.0.jar`, `eclip.indentguides_1.0.0.jar`, `eclip.members_1.0.0.jar`,
     `eclip.recentfiles_1.0.0.jar`, `eclip.minimap_1.0.0.jar`
3. 처음 한 번은 `eclipse.exe -clean`으로 실행합니다.

스크립트로 다크 테마를 넣을 수도 있습니다.

```powershell
powershell -ExecutionPolicy Bypass -File dist\install-dark-theme.ps1 -EclipseHome "D:\eclipse"
```

플러그인을 쓸 수 없는 환경에서는 `dist/eclip-dark.epf`를 File > Import > Preferences로 가져오면
에디터와 구문 색만 어둡게 바뀝니다.

제거는 dropins에서 jar를 지우고 `eclipse.exe -clean`으로 실행하면 됩니다.

## 지원 환경

| 항목 | 내용 |
|---|---|
| Eclipse | 3.6.2 (Helios) 32bit. SDK, Java EE 패키지, CDT 7.0.2에서 시험 |
| Windows | Windows 11에서 시험. 다크 스크롤바·입력창은 Windows 10 1809 이상 필요 |
| 자바 | Java 5 이상 (시험은 OpenJDK 21 32bit) |

알려진 한계: 창 제목표시줄, 메인 메뉴바, 대화상자(Preferences, 마법사 등)는 Windows가 그려서 밝게 남습니다.
Windows 10과 64bit Eclipse에서는 시험하지 않았습니다. 편집기 플러그인은 CDT 시험 복사본에서 C++ 파일로만 확인했습니다.
전체 목록은 [다크 테마 README의 5. 한계](dist/README-다크테마.md#5-한계-정직하게)를 보세요.

## 폴더 구성

```
plugin/               다크 테마 플러그인 소스 (plugin.xml, MANIFEST.MF, src/)
plugin-hscroll/       가로 스크롤 플러그인 소스
plugin-brackets/      괄호 색 플러그인 소스
plugin-indentguides/  들여쓰기 안내선 플러그인 소스
plugin-members/       멤버·매크로 색 플러그인 소스
plugin-recentfiles/   최근 파일 플러그인 소스
plugin-minimap/       미니맵 플러그인 소스
plugin-verify/        시험 전용 플러그인 (시험 화면, 색 덤프 등. 배포하지 않음)
dist/                 배포 파일: jar, epf, 설치 스크립트, 사용 안내서, 스크린샷
scripts/              빌드·시험·측정·배포 PowerShell 스크립트
research/             조사용 스크립트와 SWT 프로브 소스 (probe-swt/, probe-plugin/)
testproj/             시험에 쓰는 샘플 파일 (.java, .c, .cpp, .xsql, 헤더 없는 C 파일 등)
NOTES.md              작업 노트: 조사 내용, 설계, 시험 방법과 결과
```

시험용 Eclipse 설치본(`cdt-test/`, `xsql-test/`), ECJ 컴파일러(`tools/`), 시험 때 생기는
로그·스크린샷(`research/`)은 저장소에 넣지 않습니다(`.gitignore` 참고).

## 빌드

필요한 것
- Eclipse 3.6.2 SDK 32bit 설치본 (컴파일 classpath 용)
- JDK (`jar.exe` 포함). 개발에는 Liberica JDK 21.0.4 32bit를 사용
- ECJ: `scripts\get-ecj.ps1`이 Maven Central에서 `tools\ecj-3.33.0.jar`를 받습니다(SHA-1 확인)

```powershell
# 다크 테마 -> dist\eclip.intellijtheme_1.0.0.jar
powershell -ExecutionPolicy Bypass -File scripts\build-plugin.ps1 `
  -EclipseHome "D:\eclipse-SDK-3.6.2-win32\eclipse" -Jdk "D:\jdk-21"

# 다른 플러그인은 -PluginDir, -JarName, -LogName 을 바꿔서 빌드합니다 (예: 가로 스크롤)
powershell -ExecutionPolicy Bypass -File scripts\build-plugin.ps1 `
  -EclipseHome "D:\eclipse-SDK-3.6.2-win32\eclipse" -Jdk "D:\jdk-21" `
  -PluginDir plugin-hscroll -JarName eclip.hscroll_1.0.0.jar -LogName build-hscroll-log.txt
```

| `-PluginDir` | `-JarName` |
|---|---|
| `plugin-hscroll` | `eclip.hscroll_1.0.0.jar` |
| `plugin-brackets` | `eclip.brackets_1.0.0.jar` |
| `plugin-indentguides` | `eclip.indentguides_1.0.0.jar` |
| `plugin-members` | `eclip.members_1.0.0.jar` |
| `plugin-recentfiles` | `eclip.recentfiles_1.0.0.jar` |
| `plugin-minimap` | `eclip.minimap_1.0.0.jar` |

ECJ로 `-source 1.5 -target 1.5` 컴파일하고(class 버전 49), ECJ가 없거나 실패하면 `javac --release 8`로
대신 빌드합니다. 빌드 로그는 `research\` 아래(기본 `build-log.txt`)에 남습니다.

스크립트는 저장소 위치를 스크립트 폴더 기준으로 찾습니다. JDK와 Eclipse SDK의 기본 경로는
`%USERPROFILE%\.jdks\jdk-21.0.4`, `%USERPROFILE%\Downloads\eclipse-SDK-3.6.2-win32\eclipse`이고,
다른 곳에 있으면 `-Jdk`, `-EclipseHome` 인자(또는 시험 스크립트 안의 `$jdk`, `$real`)를 바꿔서 쓰세요.

## 시험 방법 요약

시험은 실제 설치본과 분리된 Eclipse 복사본과 새 워크스페이스에서 돌립니다. 기능을 끈 상태(또는 이전 jar)와
켠 상태를 같은 화면으로 캡처하고, 화면 픽셀로 색과 명암비를 재고, 창 전체를 픽셀 단위로 비교해서 의도한 곳만
바뀌었는지 확인합니다. Eclipse `.log`에 플러그인 관련 오류가 없는지도 확인합니다.
기능별 시험 스크립트는 `scripts\run-*-tests.ps1`, 결과와 숫자는 [NOTES.md](NOTES.md)에 있습니다.

## 기능별로 끄기

`eclipse.ini`의 `-vmargs` 아래에 한 줄씩 추가합니다.

| 옵션 | 끄는 기능 |
|---|---|
| `-Declip.darktheme=off` | 다크 테마 전체 |
| `-Declip.darkscrollbars=off` | 다크 스크롤바 |
| `-Declip.readablecolors=off` | 트리·표·콘솔·폼 글자색 보정 |
| `-Declip.darktext=off` | 검정 글씨 보정 (상태 표시줄, 그룹 상자 제목, 글 영역, 툴바 글자 등) |
| `-Declip.darkselection=off` | 트리·표 선택 줄 색 |
| `-Declip.darkpopups=off` | 마우스 올림·설명 팝업 |
| `-Declip.darktoolbars=off` | 툴바 ▼ 화살표 |
| `-Declip.darkinputs=off` | 입력창·체크박스 |
| `-Declip.darktables=off` | 표의 열 제목 줄·격자선 |
| `-Declip.darkframes=off` | 2px 테두리 |
| `-Declip.darkcontrols=off` | 날짜·달력·슬라이더·눈금 막대·누르는 버튼 |
| `-Declip.darkforms=off` | 폼 화면 |
| `-Declip.darkcells=off` | 표·트리 칸의 배경색, 칸 안의 입력 컨트롤 |
| `-Declip.brackets=off` | 괄호 색 |
| `-Declip.indentguides=off` | 들여쓰기 안내선 |
| `-Declip.members=off` | 헤더 없는 멤버·매크로 색 |
| `-Declip.members.macros=off` | 그중 대문자 매크로 색만 |

가로 스크롤, 괄호 색, 들여쓰기 안내선, 멤버 색, 최근 파일은 Window > Preferences > General > Startup and Shutdown에서도 끌 수 있습니다.
미니맵은 뷰를 닫으면 됩니다.

---

## English

Seven plugins for Eclipse 3.6.2 (Helios, Windows 32-bit), which predates the CSS theming added in Eclipse 4.x.
Each plugin is a single jar you drop into the `dropins` folder. They are independent, so install only
the ones you want. All are built as Java 5 bytecode, so they load whichever Java (5 to 21) runs Eclipse.

| Before (stock) | After (eclip.darktheme) |
|---|---|
| ![Stock Eclipse](dist/screenshots/before-white.png) | ![Dark theme](dist/screenshots/after-editor.png) |

| jar (in [`dist/`](dist)) | What it does |
|---|---|
| `eclip.intellijtheme_1.0.0.jar` | Dark theme for the workbench, editors and views (IntelliJ's dark colours) |
| `eclip.hscroll_1.0.0.jar` | Shift + wheel scrolls sideways; Ctrl + wheel scrolls vertically 5× faster |
| `eclip.brackets_1.0.0.jar` | Rainbow brackets |
| `eclip.indentguides_1.0.0.jar` | Indent guide lines, the caret's block highlighted |
| `eclip.members_1.0.0.jar` | C/C++ member and macro colours without headers |
| `eclip.recentfiles_1.0.0.jar` | Recent Files pop-up (`Ctrl+Alt+E`) |
| `eclip.minimap_1.0.0.jar` | Code minimap view |

The dark theme jar used to be called `eclip.darktheme_1.0.0.jar`; its plugin ID is still `eclip.darktheme`.
The detailed guides in `dist/` are in Korean.

### eclip.darktheme

- The colours of IntelliJ's dark theme (New UI): editor and consoles `#1E1F22`, views and panels
  `#2B2D30`, IntelliJ's syntax colours
- Editor background and text, syntax colours for Java, C/C++ (CDT) and XML (WTP, including `.xsql`),
  content assist popups, consoles
- The C/C++ editor looks like CLion (IntelliJ's C/C++ IDE): no bold text, global variables and macros
  coloured, calls into library headers in the normal text colour
- Trees, tables and backgrounds of views (Package Explorer, Outline, Problems, ...), tabs, scroll bars
- Selected rows of trees and tables in IntelliJ's selection colour; dark hover and documentation pop-ups
- Text colours that other plugins chose for a light background (blue file names, the Ant console's blue and
  black messages, ...) are redrawn in a lighter shade of the same hue, only when their WCAG contrast
  ratio is below 4.5:1
- Text left black on the dark background (status line, group box titles, SQL text areas, toolbar button
  labels, ...) is drawn light
- Toolbar drop-down arrows, text boxes, combos and check boxes, table header rows and grid lines,
  date pickers and calendars, form editors (PDE and others), change highlighting in Compare editors
- Light background colours that plugins give individual table and tree cells (white input cells,
  yellow required fields, ...) and the controls inside cells become dark colours of the same hue

On first start the plugin selects its "Eclip Dark" theme and writes the editor and syntax colour
preferences once. Colours you change afterwards are kept.

### eclip.hscroll

- Shift + wheel up scrolls left, Shift + wheel down scrolls right, by the same distance as one vertical wheel step
- Ctrl + wheel up/down scrolls vertically at 5× speed
- Works in text editors (Java, C, XML, plain text) and tree views (Package Explorer, Project Explorer,
  Navigator, nexcore explorer, C/C++ Projects, ...)
- Editors use only public SWT API; trees use SWT internals (32-bit). Installed and removed independently of the dark theme

### Editor plugins

![Editor plugins](dist/screenshots/editor-plugins.png)

- **eclip.brackets:** colours `( ) [ ] { }` by nesting depth (amber → blue-violet → grey-teal) in C, C++ and Java files.
  Brackets in comments and strings are skipped. The colours match the brightness of the syntax colours and
  are chosen not to be mistaken for any of them.
- **eclip.indentguides:** a faint vertical line per indent level (tab width) in every text editor.
  Blank lines continue the smaller indent of the lines around them. The guide of the block holding the caret
  is drawn one step brighter.
- **eclip.members:** where the headers are not on the machine, so CDT cannot resolve structs, colours members
  after `.`/`->` in the field colour and ALL_CAPS names in the macro colour, from the shape of the code alone
  (C, C++ files). Calls (`p->func(x)`), ALL_CAPS names used as types (`ORDER_REQ *req`), comments and strings
  are left alone.
- **eclip.recentfiles:** `Ctrl+Alt+E` (or Navigate > Recent Files...) opens a list of recently opened files
  (up to 50, per workspace). Type to filter by name or folder; hold `Ctrl` and press `E` again to step
  through the list like `Ctrl+Tab`.
- **eclip.minimap:** a view showing the whole file of the active editor, scaled down in its syntax colours.
  Click or drag to jump. Open it with Window > Show View > Other... > **Eclip > Minimap**.

### Install

1. Close Eclipse.
2. Copy the jars you want from [`dist/`](dist) into `<Eclipse folder>\dropins\`.
   If an old `eclip.darktheme_1.0.0.jar` is there, delete it (it is the same plugin as `eclip.intellijtheme_1.0.0.jar`).
3. Start Eclipse once with `eclipse.exe -clean`.

`dist\install-dark-theme.ps1 -EclipseHome "D:\eclipse"` copies the dark theme jar for you.
Where plugins can't be installed, importing `dist/eclip-dark.epf` (File > Import > Preferences)
darkens the editor and syntax colours only.

To uninstall, delete the jar from `dropins` and start once with `eclipse.exe -clean`.

### Requirements

| | |
|---|---|
| Eclipse | 3.6.2 (Helios) 32-bit. Tested with the SDK, the Java EE package and CDT 7.0.2 |
| Windows | Tested on Windows 11. Dark scroll bars and input fields need Windows 10 1809 or later |
| Java | 5 or later (tested with OpenJDK 21 32-bit) |

Known limits: Windows draws the title bar, the main menu bar and dialogs (Preferences, wizards, ...),
so they stay light. Windows 10 and 64-bit Eclipse have not been tested. The editor plugins were
checked only with C++ files in a CDT test copy.

### Turning features off

Add a line under `-vmargs` in `eclipse.ini`:

| Option | Turns off |
|---|---|
| `-Declip.darktheme=off` | the whole dark theme |
| `-Declip.darkscrollbars=off` | dark scroll bars |
| `-Declip.readablecolors=off` | text colour correction in trees, tables, consoles and forms |
| `-Declip.darktext=off` | light text for labels left black (status line, group titles, text areas, toolbar labels) |
| `-Declip.darkselection=off` | selection colour of tree and table rows |
| `-Declip.darkpopups=off` | dark hover and documentation pop-ups |
| `-Declip.darktoolbars=off` | toolbar drop-down arrows |
| `-Declip.darkinputs=off` | input fields and check boxes |
| `-Declip.darktables=off` | table header rows and grid lines |
| `-Declip.darkframes=off` | 2px control borders |
| `-Declip.darkcontrols=off` | date fields, calendars, sliders, scales, push buttons |
| `-Declip.darkforms=off` | form editors |
| `-Declip.darkcells=off` | cell background colours and controls inside table/tree cells |
| `-Declip.brackets=off` | rainbow brackets |
| `-Declip.indentguides=off` | indent guides |
| `-Declip.members=off` | member and macro colours without headers |
| `-Declip.members.macros=off` | only the ALL_CAPS macro colour of it |

Horizontal scrolling, brackets, indent guides, member colours and recent files can also be turned off in
Window > Preferences > General > Startup and Shutdown. Close the Minimap view to hide it.

### Repository layout

```
plugin/               dark theme plugin source (plugin.xml, MANIFEST.MF, src/)
plugin-hscroll/       horizontal scroll plugin source
plugin-brackets/      rainbow brackets plugin source
plugin-indentguides/  indent guides plugin source
plugin-members/       member colours plugin source
plugin-recentfiles/   recent files plugin source
plugin-minimap/       minimap plugin source
plugin-verify/        test-only plugin (test views, colour dumps; not shipped)
dist/                 release files: jars, epf, install script, guides, screenshots
scripts/              PowerShell scripts for building, testing, measuring, deploying
research/             investigation scripts and SWT probe sources
testproj/             sample files used by the tests (.java, .c, .cpp, .xsql, a C file without headers, ...)
NOTES.md              work notes (Korean): findings, design, test method and results
```

### Building

You need an Eclipse 3.6.2 SDK 32-bit install (for the compile classpath), a JDK with `jar.exe`
(development used Liberica JDK 21.0.4 32-bit), and ECJ, which `scripts\get-ecj.ps1` downloads from
Maven Central into `tools\` and verifies by SHA-1.

```powershell
# dark theme -> dist\eclip.intellijtheme_1.0.0.jar
powershell -ExecutionPolicy Bypass -File scripts\build-plugin.ps1 `
  -EclipseHome "D:\eclipse-SDK-3.6.2-win32\eclipse" -Jdk "D:\jdk-21"

# other plugins: change -PluginDir, -JarName and -LogName (example: horizontal scroll)
powershell -ExecutionPolicy Bypass -File scripts\build-plugin.ps1 `
  -EclipseHome "D:\eclipse-SDK-3.6.2-win32\eclipse" -Jdk "D:\jdk-21" `
  -PluginDir plugin-hscroll -JarName eclip.hscroll_1.0.0.jar -LogName build-hscroll-log.txt
```

The other `-PluginDir` / `-JarName` pairs are `plugin-brackets` / `eclip.brackets_1.0.0.jar`,
`plugin-indentguides` / `eclip.indentguides_1.0.0.jar`, `plugin-members` / `eclip.members_1.0.0.jar`, `plugin-recentfiles` / `eclip.recentfiles_1.0.0.jar`
and `plugin-minimap` / `eclip.minimap_1.0.0.jar`.

The build compiles with ECJ at `-source 1.5 -target 1.5` (class version 49) and falls back to
`javac --release 8` if ECJ is missing or fails.

### Testing

Tests run in separate copies of Eclipse with fresh workspaces. Each feature is captured with the
feature off (or the previous jar) and on, in the same scene. Colours and contrast are measured from
screen pixels, and whole-window pixel diffs check that only the intended areas changed. The Eclipse
`.log` is checked for errors from the plugins. Scripts: `scripts\run-*-tests.ps1`; results: [NOTES.md](NOTES.md).
