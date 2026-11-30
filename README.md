# eclip: Eclipse 3.6.2 다크 테마 + Shift 휠 가로 스크롤

[English](#english) | 한국어

CSS 테마가 없는 Eclipse 3.6.2(Helios, Windows 32bit)에 다크 모드를 입히는 플러그인과,
편집기와 탐색기에서 Shift + 마우스 휠로 가로 스크롤하게 해 주는 플러그인입니다.
두 플러그인 모두 `dropins` 폴더에 jar 하나만 넣으면 되고, Java 5 바이트코드로 빌드해서
Eclipse가 어떤 자바(5 ~ 21)로 돌아도 로드됩니다.

| 전 (기본 화면) | 후 (eclip.darktheme) |
|---|---|
| ![기본 화면](dist/screenshots/before-white.png) | ![다크 테마](dist/screenshots/after-editor.png) |

## 플러그인

### 편집기 플러그인 3종 (따로 설치)

- `eclip.brackets`: 괄호 짝 색 구분, `eclip.indentguides`: 들여쓰기 안내선, `eclip.recentfiles`: 최근 파일(`Ctrl+Alt+E`),
  `eclip.minimap`: 미니맵 뷰
- 자세한 내용은 `dist/README-편집기플러그인.md`

### eclip.darktheme (다크 테마)

- 색은 IntelliJ 다크 테마(New UI)와 같음: 편집기·콘솔 `#1E1F22`, 뷰·패널 `#2B2D30`, 구문 색도 IntelliJ와 같음
- 에디터 배경·글자색, Java·C/C++(CDT)·XML(WTP, .xsql) 구문 색, 자동완성 팝업, 콘솔
- C/C++ 편집기는 CLion(IntelliJ의 C/C++ IDE)처럼: 굵은 글씨 없음, 전역 변수·매크로 색, 라이브러리 함수 호출은 보통 글자색
- 뷰(패키지 탐색기, Outline, Problems 등)의 트리·표·배경, 탭, 스크롤바
- 어두운 배경에서 안 보이는 글자색(프레임워크가 넣은 파란 파일명, Ant 콘솔의 파랑·검정 메시지 등)을
  같은 색 계열로 밝게 다시 그림 (WCAG 명암비 4.5:1 미만일 때만)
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

## 설치

1. Eclipse를 종료합니다.
2. [`dist/`](dist) 의 jar를 `<Eclipse 설치 폴더>\dropins\` 에 복사합니다.
   - 다크 테마: `eclip.intellijtheme_1.0.0.jar`
     (예전 이름 `eclip.darktheme_1.0.0.jar` 가 dropins에 있으면 지웁니다. 같은 플러그인입니다)
   - 가로 스크롤: `eclip.hscroll_1.0.0.jar`
3. 처음 한 번은 `eclipse.exe -clean` 으로 실행합니다.

스크립트로 다크 테마를 넣을 수도 있습니다.

```powershell
powershell -ExecutionPolicy Bypass -File dist\install-dark-theme.ps1 -EclipseHome "D:\eclipse"
```

플러그인을 쓸 수 없는 환경에서는 `dist/eclip-dark.epf` 를 File > Import > Preferences 로 가져오면
에디터와 구문 색만 어둡게 바뀝니다.

제거는 dropins 에서 jar를 지우고 `eclipse.exe -clean` 으로 실행하면 됩니다.

## 지원 환경

| 항목 | 내용 |
|---|---|
| Eclipse | 3.6.2 (Helios) 32bit. SDK, Java EE 패키지, CDT 7.0.2에서 시험 |
| Windows | Windows 11에서 시험. 다크 스크롤바·입력창은 Windows 10 1809 이상 필요 |
| 자바 | Java 5 이상 (시험은 OpenJDK 21 32bit) |

알려진 한계: 창 제목표시줄, 메인 메뉴바, 대화상자(Preferences, 마법사 등)는 Windows가 그려서 밝게 남습니다.
Windows 10과 64bit Eclipse에서는 시험하지 않았습니다. 전체 목록은
[다크 테마 README의 5. 한계](dist/README-다크테마.md#5-한계-정직하게)를 보세요.

## 폴더 구성

```
plugin/           다크 테마 플러그인 소스 (plugin.xml, MANIFEST.MF, src/)
plugin-hscroll/   가로 스크롤 플러그인 소스
plugin-verify/    시험 전용 플러그인 (시험 화면, 색 덤프 등. 배포하지 않음)
dist/             배포 파일: jar, epf, 설치 스크립트, 사용 안내서, 스크린샷
scripts/          빌드·시험·측정·배포 PowerShell 스크립트
research/         조사용 스크립트와 SWT 프로브 소스 (probe-swt/, probe-plugin/)
testproj/         시험에 쓰는 샘플 파일 (.java, .c, .xsql 등)
NOTES.md          작업 노트: 조사 내용, 설계, 시험 방법과 결과
```

시험용 Eclipse 설치본(`cdt-test/`, `xsql-test/`), ECJ 컴파일러(`tools/`), 시험 때 생기는
로그·스크린샷(`research/`)은 저장소에 넣지 않습니다(`.gitignore` 참고).

## 빌드

필요한 것
- Eclipse 3.6.2 SDK 32bit 설치본 (컴파일 classpath 용)
- JDK (`jar.exe` 포함). 개발에는 Liberica JDK 21.0.4 32bit를 사용
- ECJ: `scripts\get-ecj.ps1` 이 Maven Central에서 `tools\ecj-3.33.0.jar` 를 받습니다(SHA-1 확인)

```powershell
# 다크 테마 -> dist\eclip.intellijtheme_1.0.0.jar
powershell -ExecutionPolicy Bypass -File scripts\build-plugin.ps1 `
  -EclipseHome "D:\eclipse-SDK-3.6.2-win32\eclipse" -Jdk "D:\jdk-21"

# 가로 스크롤 -> dist\eclip.hscroll_1.0.0.jar
powershell -ExecutionPolicy Bypass -File scripts\build-plugin.ps1 `
  -EclipseHome "D:\eclipse-SDK-3.6.2-win32\eclipse" -Jdk "D:\jdk-21" `
  -PluginDir plugin-hscroll -JarName eclip.hscroll_1.0.0.jar -LogName build-hscroll-log.txt
```

ECJ로 `-source 1.5 -target 1.5` 컴파일하고(class 버전 49), ECJ가 없거나 실패하면 `javac --release 8` 로
대신 빌드합니다. 빌드 로그는 `research\build-log.txt` 에 남습니다.

스크립트는 저장소 위치를 스크립트 폴더 기준으로 찾습니다. JDK와 Eclipse SDK의 기본 경로는
`%USERPROFILE%\.jdks\jdk-21.0.4`, `%USERPROFILE%\Downloads\eclipse-SDK-3.6.2-win32\eclipse` 이고,
다른 곳에 있으면 `-Jdk`, `-EclipseHome` 인자(또는 시험 스크립트 안의 `$jdk`, `$real`)를 바꿔서 쓰세요.

## 시험 방법 요약

시험은 실제 설치본과 분리된 Eclipse 복사본과 새 워크스페이스에서 돌립니다. 기능을 끈 상태(또는 이전 jar)와
켠 상태를 같은 화면으로 캡처하고, 화면 픽셀로 색과 명암비를 재고, 창 전체를 픽셀 단위로 비교해서 의도한 곳만
바뀌었는지 확인합니다. Eclipse `.log` 에 플러그인 관련 오류가 없는지도 확인합니다.
기능별 시험 스크립트는 `scripts\run-*-tests.ps1`, 결과와 숫자는 [NOTES.md](NOTES.md) 에 있습니다.

## 기능별로 끄기

`eclipse.ini` 의 `-vmargs` 아래에 한 줄씩 추가합니다.

| 옵션 | 끄는 기능 |
|---|---|
| `-Declip.darktheme=off` | 다크 테마 전체 |
| `-Declip.darkscrollbars=off` | 다크 스크롤바 |
| `-Declip.readablecolors=off` | 트리·표·콘솔·폼 글자색 보정 |
| `-Declip.darktoolbars=off` | 툴바 ▼ 화살표 |
| `-Declip.darkinputs=off` | 입력창·체크박스 |
| `-Declip.darktables=off` | 표의 열 제목 줄·격자선 |
| `-Declip.darkframes=off` | 2px 테두리 |
| `-Declip.darkcontrols=off` | 날짜·달력·슬라이더·눈금 막대·누르는 버튼 |
| `-Declip.darkforms=off` | 폼 화면 |
| `-Declip.darkcells=off` | 표·트리 칸의 배경색, 칸 안의 입력 컨트롤 |

가로 스크롤은 Window > Preferences > General > Startup and Shutdown 에서 끕니다.

---

## English

Two plugins for Eclipse 3.6.2 (Helios, Windows 32-bit), which predates the CSS theming added in Eclipse 4.x:

- **eclip.darktheme**: a dark theme for the workbench, editors and views.
- **eclip.hscroll**: Shift + mouse wheel scrolls sideways in editors and tree views.

Each plugin is a single jar you drop into the `dropins` folder. Both are built as Java 5 bytecode,
so they load whichever Java (5 to 21) runs Eclipse.

| Before (stock) | After (eclip.darktheme) |
|---|---|
| ![Stock Eclipse](dist/screenshots/before-white.png) | ![Dark theme](dist/screenshots/after-editor.png) |

The detailed guides in `dist/` are in Korean.

### eclip.darktheme

- The colours of IntelliJ's dark theme (New UI): editor and consoles `#1E1F22`, views and panels
  `#2B2D30`, IntelliJ's syntax colours
- Editor background and text, syntax colours for Java, C/C++ (CDT) and XML (WTP, including `.xsql`),
  content assist popups, consoles
- The C/C++ editor looks like CLion (IntelliJ's C/C++ IDE): no bold text, global variables and macros
  coloured, calls into library headers in the normal text colour
- Trees, tables and backgrounds of views (Package Explorer, Outline, Problems, ...), tabs, scroll bars
- Text colours that other plugins chose for a light background (blue file names, the Ant console's blue and
  black messages, ...) are redrawn in a lighter shade of the same hue, only when their WCAG contrast
  ratio is below 4.5:1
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

### Install

1. Close Eclipse.
2. Copy the jar(s) from [`dist/`](dist) into `<Eclipse folder>\dropins\`:
   `eclip.intellijtheme_1.0.0.jar` (dark theme) and/or `eclip.hscroll_1.0.0.jar` (horizontal scroll).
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
so they stay light. Windows 10 and 64-bit Eclipse have not been tested.

### Turning features off

Add a line under `-vmargs` in `eclipse.ini`:

| Option | Turns off |
|---|---|
| `-Declip.darktheme=off` | the whole dark theme |
| `-Declip.darkscrollbars=off` | dark scroll bars |
| `-Declip.readablecolors=off` | text colour correction in trees, tables, consoles and forms |
| `-Declip.darktoolbars=off` | toolbar drop-down arrows |
| `-Declip.darkinputs=off` | input fields and check boxes |
| `-Declip.darktables=off` | table header rows and grid lines |
| `-Declip.darkframes=off` | 2px control borders |
| `-Declip.darkcontrols=off` | date fields, calendars, sliders, scales, push buttons |
| `-Declip.darkforms=off` | form editors |
| `-Declip.darkcells=off` | cell background colours and controls inside table/tree cells |

Horizontal scrolling is turned off in Window > Preferences > General > Startup and Shutdown.

### Repository layout

```
plugin/           dark theme plugin source (plugin.xml, MANIFEST.MF, src/)
plugin-hscroll/   horizontal scroll plugin source
plugin-verify/    test-only plugin (test views, colour dumps; not shipped)
dist/             release files: jars, epf, install script, guides, screenshots
scripts/          PowerShell scripts for building, testing, measuring, deploying
research/         investigation scripts and SWT probe sources
testproj/         sample files used by the tests (.java, .c, .xsql, ...)
NOTES.md          work notes (Korean): findings, design, test method and results
```

### Building

You need an Eclipse 3.6.2 SDK 32-bit install (for the compile classpath), a JDK with `jar.exe`
(development used Liberica JDK 21.0.4 32-bit), and ECJ, which `scripts\get-ecj.ps1` downloads from
Maven Central into `tools\` and verifies by SHA-1.

```powershell
# dark theme -> dist\eclip.intellijtheme_1.0.0.jar
powershell -ExecutionPolicy Bypass -File scripts\build-plugin.ps1 `
  -EclipseHome "D:\eclipse-SDK-3.6.2-win32\eclipse" -Jdk "D:\jdk-21"

# horizontal scroll -> dist\eclip.hscroll_1.0.0.jar
powershell -ExecutionPolicy Bypass -File scripts\build-plugin.ps1 `
  -EclipseHome "D:\eclipse-SDK-3.6.2-win32\eclipse" -Jdk "D:\jdk-21" `
  -PluginDir plugin-hscroll -JarName eclip.hscroll_1.0.0.jar -LogName build-hscroll-log.txt
```

The build compiles with ECJ at `-source 1.5 -target 1.5` (class version 49) and falls back to
`javac --release 8` if ECJ is missing or fails.

### Testing

Tests run in separate copies of Eclipse with fresh workspaces. Each feature is captured with the
feature off (or the previous jar) and on, in the same scene. Colours and contrast are measured from
screen pixels, and whole-window pixel diffs check that only the intended areas changed. The Eclipse
`.log` is checked for errors from the plugins. Scripts: `scripts\run-*-tests.ps1`; results: [NOTES.md](NOTES.md).
