# Eclipse 3.6.2 다크 테마 작업 노트

## 계획
1. 환경 확인: Eclipse 설치 폴더, eclipse.ini, 설치된 JRE/JDK, Windows 버전
2. 설치본의 plugin.xml / jar에서 실제 색상 preference 키와 colorDefinition id 확인
3. 산출물
   - `dark-theme.epf`: 에디터 색상 설정 파일 (File > Import > Preferences 로 수동 적용 가능)
   - `eclip.darktheme_1.0.0.jar`: dropins 플러그인
     - org.eclipse.ui.themes 다크 테마 (탭/워크벤치 색상)
     - 시작 시 epf 값을 적용 (기존 값 백업, 메뉴에서 복원 가능)
     - SWT.Skin 리스너로 뷰(Tree/Table/Composite 등) 배경 어둡게, 스크롤바는 DarkMode_Explorer
   - 빌드: Java 1.5 바이트코드 (대상 PC의 JRE 버전 미상이므로 최대 호환)
4. 테스트: 별도 테스트 workspace로 Eclipse 실행, 스크린샷으로 확인

## 진행 상황
- 환경: Windows 11 25H2 (build 26200, 64bit). Java 전혀 없음(PATH/JAVA_HOME/Program Files 없음).
  eclipse.ini에 -vm 없음, eclipse\jre 없음 -> 현재 이 PC에서는 Eclipse 실행 불가 상태.
- Eclipse 3.6.2 32bit 실행에는 32bit JVM 필요.
  - Temurin 21.0.4+7: Windows x64만 있음 (x32 없음, API 404 확인)
  - Liberica 21.0.4+9: Windows i586(32bit) zip 있음 -> 이걸로 설치(빌드+실행 겸용)
    https://github.com/bell-sw/Liberica/releases/download/21.0.4+9/bellsoft-jdk21.0.4+9-windows-i586.zip
    sha1 a240a77876c1aada897aba90d3423019c31bd77a
- JDK 21 javac는 --release 8 이상만 지원 -> Java 5/6 JRE 호환이 필요하면 ECJ로 -1.5 타깃 빌드 고려
- 설치 완료: %USERPROFILE%\.jdks\jdk-21.0.4 (Liberica 21.0.4+9, 32-Bit Client VM, sha1 일치). PATH/JAVA_HOME 미변경.
- SDK에 *.source_*.jar 포함 -> research\src 로 필요한 소스 추출해서 확인 (research\extract-src.ps1)
- 확인된 사실 (3.6.2 소스 기준)
  - SWT.Skin(45), Widget.reskin(int) 존재(@since 3.6). 위젯 생성 시 자동 skin 대상, readAndDispatch에서 runSkin.
  - OS.SetWindowTheme(int hwnd, char[], char[]) 존재. DwmSetWindowAttribute 없음(타이틀바 다크 불가).
  - Tree/Table은 explorer theme 사용, 선택 배경은 OpenThemeData(handle,"TREEVIEW") -> DarkMode_Explorer 적용 가능.
  - 에디터/JDT/콘솔 색상의 "기본값"은 현재 테마(org.eclipse.ui.themes)에서 가져오고, 테마 변경 시 갱신됨
    (EditorsPluginPreferenceInitializer.setThemeBasedPreferences, JavaUIPreferenceInitializer.setThemeBasedPreferences)
  - 단, AbstractTextEditor.Color.Background.SystemDefault 기본값 true -> 인스턴스 pref로 false 지정 필요
  - 기본 프레젠테이션은 CTabFolder 선택 탭 색만 테마로 지정, 탭 영역 배경은 지정 안 함 -> 스킨에서 설정 가능
  - 색상 정의 목록: research\colordefs.txt
- Eclipse 3.6.2를 Java 21(32bit)로 실행 성공 (scripts\run-test-eclipse.ps1). 필요 옵션:
  - `--add-opens=java.base/java.net=ALL-UNNAMED` 등 (Equinox가 URLClassLoader.addURL 리플렉션 사용)
  - `-Dosgi.java.profile=JavaSE-1.7.profile` (Java 21을 EE 프로필로 매핑 못 해서 모든 번들 미해결 문제)
- 셸 도구 출력이 한 박자 늦게 반영됨 -> 결과는 파일로 쓰고 read_file로 확인
- 스크린샷: scripts\screenshot.ps1 (PrintWindow)

## 확정된 설계 (빌드 대상)
산출물 = dropins 플러그인 `eclip.darktheme_1.0.0.jar` (주력) + `eclip-dark.epf` (경량 대안) + 설치 안내서.

### 플러그인 구성
- plugin.xml:
  - org.eclipse.ui.themes 에 `<theme id="eclip.darktheme.dark" name="Eclip Dark">` 선언,
    `<colorOverride>` 로 에디터/JDT 구문/콘솔/탭/워크벤치 색을 어둡게 재정의.
    (3.6.2 내장 r30/systemDefault 테마가 쓰는 바로 그 메커니즘)
  - org.eclipse.ui.startup 로 earlyStartup 등록.
- DarkThemeStartup (IStartup):
  - 최초 1회(appliedVersion 마커): org.eclipse.ui.editors 인스턴스 pref 설정
    * AbstractTextEditor.Color.Background.SystemDefault=false, Background=43,43,43
    * Foreground.SystemDefault=false, Foreground=220,220,220, SelectionBackground=55,85,120
    (SystemDefault 기본값이 true라 이걸 꺼야 어두운 배경이 실제로 보임)
    그리고 setCurrentTheme("eclip.darktheme.dark") -> CURRENT_THEME_ID 로 영구 저장.
  - 매 실행: SWT 스킨으로 네이티브 크롬 어둡게.
    * display.addListener(SWT.Skin, ...) 로 이후 생성 위젯 처리(워크벤치 창 Shell 소속만 게이트)
    * 기존 위젯은 워크벤치 창 Shell에서 재귀적으로 직접 색 지정
    * 대상: StyledText/Tree/Table/List/Label/CLabel/Link/Group/CTabFolder/ToolBar/CoolBar/Sash/Composite
    * Button/Combo/Text/Spinner 등 네이티브 입력 컨트롤은 가독성 위해 제외
    * 모든 작업 try/catch 로 감싸 워크벤치 기동을 절대 막지 않음
  - 끄기: -Declip.darktheme=off, 또는 dropins 에서 jar 제거
- 호환: BREE J2SE-1.5, ECJ 로 1.5 바이트코드 빌드
- 한계(정직하게 안내): 메인 메뉴바/일부 네이티브 스크롤바/모달 다이얼로그는 OS가 그려 밝게 남음.
  타이틀바 다크는 3.6.2 SWT에 DwmSetWindowAttribute 없어서 불가.


## 완료 (검증됨)
- OpenJDK 21.0.4 32bit 설치: %USERPROFILE%\.jdks\jdk-21.0.4 (SHA1 검증, 32-Bit Client VM)
- 플러그인 빌드/설치: eclipse\dropins\eclip.darktheme_1.0.0.jar (Java 8 바이트코드)
- eclipse.ini 를 JDK21로 구동하도록 설정(백업: eclipse.ini.eclip-backup), JavaSE-1.7.profile staged
- 최종 검증: eclipse.exe 를 인자 없이(모든 옵션 eclipse.ini에서) 새 워크스페이스로 기동 -> 정상(.log 무오류)
  - 워크벤치 크롬 다크: research\shot-final.png / dist\screenshots\after-workbench.png
  - 에디터+Java 구문 다크: dist\screenshots\after-editor.png (키워드 주황, 문자열 초록, 주석 회색)
  - 자동완성 팝업 다크: jdt.ui.prefs content_assist_proposals_background=43,43,43 확인
  - 최초 1회 적용 확인: org.eclipse.ui.prefs CURRENT_THEME_ID=eclip.darktheme.dark,
    org.eclipse.ui.editors.prefs Background=43,43,43 & SystemDefault=false
- 산출물: dist\ (jar, epf, install-dark-theme.ps1, README-다크테마.md, screenshots\ before/after)
- 테스트용 보조 플러그인(eclip.ssverify)은 파일 열기 스크린샷 용도로만 쓰고 제거함(미배포)


## C/C++ (CDT) 검증 (2026-11-07)
- 테스트 환경: Eclipse 3.6.2 복사본 cdt-test\eclipse + CDT 7.0.2 (archive.eclipse.org, Helios용)
  - p2 director 설치는 "certificates rejected"로 실패 -> dropins\cdt\plugins 에 번들 복사로 대체
  - cdt.scripting 번들은 Java 21에서 java.sql 접근 문제로 실패(우리 플러그인과 무관, 테스트 PC 한정)
- 문제 확인(이전 jar): CDT 구문 색은 테마를 안 따르고 자체 pref(org.eclipse.cdt.ui)만 사용.
  기본값이 c_default/operators/braces/numbers 검정, keyword 진한 보라, string 진한 파랑
  -> 어두운 배경에서 C 코드 대부분 안 보임 (dist\screenshots\c-before-fix.png)
- 수정(v3):
  - DarkThemeStartup: org.eclipse.cdt.ui 에 구문/semantic/inactiveCode/콘텐츠어시스트/빌드콘솔 색 기록,
    org.eclipse.ui.editors 에 강조 띠(occurrence/search/currentIP/linked) 색 기록
  - 적용을 단계별(appliedVersion 1/2/3)로 바꿔, 업그레이드 시 새 단계만 실행
  - plugin.xml 에 CDT 테마 색(content assist, ColoredLabels) override 추가, epf 에도 CDT 색 추가
  - 빌드: Maven Central ecj-3.33.0.jar(SHA-1 일치)로 -source/-target 1.5 -> class major 49 확인
- 검증 결과(Java 5 바이트코드 jar, JDK 21에서 실행):
  - 새 워크스페이스: appliedVersion=3, CDT 색 전부 기록, .log 에 eclip.darktheme 오류 0건
  - C 프로젝트 안 sample.c (semantic highlighting 동작): dist\screenshots\c-after-fix.png
  - 업그레이드 경로: appliedVersion=2 + 사용자 배경 30,30,30 인 워크스페이스 -> v3 실행 후
    appliedVersion=3, CDT 색 추가, Background=30,30,30 유지 확인
- 실제 설치본 dropins 의 jar 를 v3 로 교체함


## 색상 테마 플러그인(Eclipse Color Theme)과의 호환 (2026-11-09)
- 사용자 질문: Obsidian, Sublime 같은 테마 목록 -> 우리 것 아님. Eclipse Color Theme 플러그인
  (Window > Preferences > General > Appearance > Color Theme). 이 PC의 두 설치본에는 없음(검색 0건)
  -> 사용자의 다른 Eclipse에 따로 설치돼 있던 것으로 판단. 우리 plugin.xml 의 테마는 "Eclip Dark" 하나.
- 발견한 버그: SWT Skin 리스너가 모든 StyledText 배경을 43,43,43으로 덮어씀.
  Skin 이벤트는 위젯 생성 후 다음 readAndDispatch 에서 오므로, 에디터가 환경설정 색을 넣은 뒤에 덮어씀.
  -> 사용자가 바꾼 에디터 배경(30,30,30)도, Color Theme 테마 배경도 새로 연 에디터에서 무시됨
  (픽셀 측정: pref 30,30,30 인데 실제 43,43,43)
- 수정: StyledText 는 주인이 배경을 지정하지 않은 경우만 어둡게 함.
  판별: StyledText.getBackground() 는 지정된 Color 를 그대로 반환, 미지정이면 Display.getSystemColor()
  가 매번 새 Color(Color.win32_new) 를 반환 -> 두 번 호출해 같은 객체면 주인이 지정한 것.
  또 Text Editors 배경이 System Default 면 건드리지 않음.
- 검증(Java 5 바이트코드 jar, 픽셀 측정):
  - Obsidian 배경(41,49,52) 시뮬레이션: 에디터 41,49,52, 패키지 탐색기 43,43,43, 로그 오류 0
  - System Default: 에디터 255,255,255, 패키지 탐색기 43,43,43, 로그 오류 0
  - 한계: Color Theme 플러그인 자체는 설치해 보지 않음(그 플러그인이 쓰는 에디터 환경설정 값을 넣어 재현)
- 남은 점: System Default 로 되돌려도 Eclip Dark 테마의 현재 줄 강조색(50,50,55)은 남음 -> README 에 안내


## .xsql 파일 다크 모드 (2026-11-09, 진행 중)
- 문제: .xsql 은 Eclipse 표준 확장자가 아님. 어떤 편집기로 열리는지에 따라 색 설정 위치가 다름.
  - 일반 Text Editor: 이미 다크 (배경/글자색만, 구문 색 없음)
  - WTP XML Editor (org.eclipse.wst.xml.ui): 자체 구문 색 pref (태그/속성/주석 등), 밝은 배경용 기본값
  - DTP SQL Editor (org.eclipse.datatools.sqltools.sqleditor): 자체 구문 색 pref
  - 업체 전용 편집기: 이름을 알아야 함
- 계획
  1. .xsql 이 보통 무엇인지 확인 (Oracle XSQL = XML 안에 SQL, 국내 프레임워크 SQL 매핑 XML 등)
  2. 가장 가능성 높은 편집기(WTP XML / DTP SQL)의 색 pref 키와 기본값을 소스에서 확인
  3. DarkThemeStartup 에 단계 4 추가 (appliedVersion 4) -> 해당 pref 기록, 없는 플러그인이면 무해
  4. 테스트 복사본에 해당 편집기 설치 후 .xsql 열어 픽셀/스크린샷 확인
  5. 사용자에게 실제 편집기 이름 확인 요청 (파일 우클릭 > Open With 에서 체크된 항목)
- 확인: .xsql = Oracle XSQL 페이지 (XML 문서 안에 <xsql:query> SQL). Eclipse 에서는 XML Editor(WTP)로 여는 게 일반적.
- 테스트 환경: eclipse-jee-helios-SR2-win32.zip (Eclipse 3.6.2 + WTP XML Editor + DTP),
  216,434,632 bytes, SHA-1 352348f1c5087e74053905712a5eed348364a725 -> xsql-test\eclipse (scripts\xsql-setup.ps1)
- 샘플: testproj\sample.xsql (주석, PI, DOCTYPE, 태그/속성, CDATA 안 SQL, 일반 텍스트 SQL, 엔티티)
- WTP 3.2.3 XML 편집기 조사 (javap, xsql-test\eclipse\plugins\org.eclipse.wst.xml.ui_1.1.103):
  - XMLUIPreferenceInitializer 가 현재 테마 ColorRegistry 에서 id(tagName, tagBorder, tagAttributeName,
    tagAttributeValue, commentBorder, commentText, declBoder, doctypeName, doctypeExternalPubref,
    doctypeExternalId, doctypeExtrenalSysref, piBorder, cdataBorder, cdataText, entityReference)로 기본값을 읽음
    -> Eclip Dark 테마에 colorOverride 만 추가하면 됨 (인스턴스 pref 안 씀, 사용자/Color Theme 값이 우선)
  - 기본값: cdataText 0,0,0 (CDATA 안 SQL 이 검정 -> 어두운 배경에서 안 보임), doctypeName 0,0,128 등
  - 짝 태그 강조 matchingTagIndicationColor 212,212,212 (annotation pref) -> 단계 4 로 64,80,64 기록
  - SSE 자동완성 팝업 id content_assist_proposals_background/foreground 등도 테마 id -> override
  - 편집기 첫 탭은 org.eclipse.wst.xml.ui 의 lastActivePage (0=Design, 1=Source)
  - 중요: .xsql 은 XML Content Type 에 등록돼 있어야 XML 편집기가 색을 칠함
    (등록 안 하면 Design 탭에 "The document is empty", Source 는 일반 텍스트)
    -> 플러그인이 자동 등록하지는 않음(XML 검증 경고 등 동작 변화). README 에 등록 방법 안내.
  - DTP SQL 편집기: 색 pref 키가 번역 문자열(Messages.SyntaxColoring_*) -> 언어팩마다 달라 신뢰성 낮음, 이번엔 제외
- 테스트: scripts\run-xsql-tests.ps1 (before=v3 jar / after-upgrade / after-fresh)
- 결과 (sample.xsql, XML 편집기 Source 탭, *.xsql 을 XML Content Type 에 등록한 워크스페이스):
  - before (v3 jar): 속성 이름(127,0,127)/값(42,0,255), &amp;(42,0,255) 가 어두운 배경에서 거의 안 보임,
    짝 태그 강조가 밝은 회색 띠(212,212,212)라 그 위 글자가 안 보임 -> research\shot-xsql-before.png
  - after-upgrade (v4 jar, appliedVersion 3 인 워크스페이스): 태그 금색, 속성 이름 보라, 값 초록 기울임,
    주석 회색, CDATA 표시 주황, &amp; 파랑, 짝 태그 띠 어두운 녹회색. appliedVersion=4,
    matchingTagIndicationColor=64,80,64 추가, 기존 v3 에디터 값 유지, eclip 로그 오류 0
    -> research\shot-xsql-after-upgrade.png
  - after-fresh (v4 jar, 플러그인 기록 없는 새 워크스페이스): 단계 1~4 모두 적용(appliedVersion=4),
    XML 색 동일하게 어둡게 표시, eclip 로그 오류 0 -> research\shot-xsql-after-fresh.png
  - .epf 대체 경로 확인: scripts\run-epf-test.ps1 (플러그인 없이 epf 값을 워크스페이스에 넣고 XML 편집기 열기)
  - .epf 만 (플러그인 없음): XML 색 동일하게 적용 확인 -> "#RRGGBB | null | false" 형식 정상
    -> research\shot-xsql-epf.png
- 배포: dist jar (9,068 bytes, Java 5 바이트코드) -> 실제 설치본 dropins, cdt-test, xsql-test 에 복사
  (scripts\finalize-xsql.ps1, 결과 research\finalize-xsql.txt). 테스트용 opener 제거, zip 삭제.


## 네이티브 스크롤바 다크 처리 (2026-11-09, 진행 중)
- 후보
  A. SetSysColors(COLOR_SCROLLBAR): 테마 꺼진 클래식 스크롤바만, 시스템 전체 앱에 적용 -> 부적합
  B. Windows 고대비/전역 다크: 모든 앱에 영향, Win32 스크롤바는 여전히 밝음 -> 부적합
  C. 컨트롤 HWND 에 SetWindowTheme(hwnd, "DarkMode_Explorer", NULL): Win10 1809(17763)+ 의
     aero.msstyles 에 있는 DarkMode_Explorer::ScrollBar 사용. File Explorer/Notepad++/SWT 4.x 다크 테마 방식.
     SWT 3.6.2 에 OS.SetWindowTheme(int,char[],char[]) 있음 -> 플러그인 안에서 바로 호출 가능 => 채택 후보
  D. 스크롤바 숨기고 직접 그리기: 작업량 크고 깨지기 쉬움 -> 부적합
- 확인할 것: SWT Tree/Table 의 WM_THEMECHANGED 처리, 컬럼 있는 Tree 의 hwndParent(스크롤바 소유),
  Windows 빌드 확인 방법(Java 6 은 Win10 을 6.2 로 보고 -> os.version 못 믿음 -> 레지스트리 CurrentBuildNumber)
- 확인 결과(SWT 3.6.2 소스): Tree/Table 은 WM_THEMECHANGED 때 테마를 다시 걸지 않음(Display 만 캐시 해제).
  컬럼 있는 Tree 는 scrolledHandle()=hwndParent (SWT 가 만든 중간 창이 스크롤바 소유) -> GetParent 로 같이 처리.
  OS 에 RegOpenKeyExW/RegQueryValueExW/RegCloseKey/RedrawWindow/GetParent 있음.
  SWT fragment: org.eclipse.swt.internal.win32 를 x-internal 로 export (런타임엔 보임).
- 참고: zabkat 블로그 - DarkMode_Explorer 는 다크 스크롤바를 주지만 Win11 에서 ListView 선택 색 대비가 약함
  -> Tree 선택 표시 가독성도 같이 확인할 것.
- 구현(채택 C): plugin\src\eclip\darktheme\DarkScrollbars.java
  - 레지스트리 CurrentBuildNumber >= 17763 일 때만, 배경이 실제로 어두운 Scrollable 에만
    SetWindowTheme(hwnd,"DarkMode_Explorer",NULL) + RedrawWindow(RDW_FRAME|RDW_INVALIDATE)
  - 대상: StyledText(에디터/콘솔), Tree(+컬럼용 hwndParent), Table, List, 스크롤 있는 Composite
  - 끄기: -Declip.darkscrollbars=off. 실패(64bit SWT 등) 시 Throwable 잡고 기능만 끔.
  - 빌드 OK: 4개 클래스 major 49, jar 10,901 bytes
- 테스트: scripts\run-scrollbar-tests.ps1 (Long.java 407줄, Outline + Error Log 표시, before=끄기 스위치)
- 결과 (Windows 11 25H2 build 26200, Java EE 테스트 복사본, 1936x1048 최대화, 픽셀 측정 research\scrollbar-pixels.txt):
  | 영역 | before(끄기 스위치) | after |
  |---|---|---|
  | 에디터 세로 스크롤바 | 240,240,240 바탕 / 133 손잡이 | 23,23,23 바탕 / 149 손잡이 |
  | 에디터 가로 스크롤바 | 240 / 133 | 23 / 149 |
  | Outline(Tree) 세로 | 240 / 133 | 23 / 149 |
  | Error Log(컬럼 Tree) 세로 | 240 / 133 | 23 / 149 |
  | 에디터 본문 | 43,43,43 | 43,43,43 (변화 없음) |
  - Outline 선택 행: DarkMode_Explorer 의 어두운 회색 선택 표시, 밝은 글자 가독성 문제 없음
  - 두 경우 모두 eclip 관련 로그 0건. 끄기 스위치(-Declip.darkscrollbars=off) 동작 확인(before 가 그 결과)
  - 남는 것(스크롤바 아님): 컬럼 Tree/Table 의 헤더(흰색), 필터 입력칸(네이티브 Text, 의도적으로 제외)
- 배포: scripts\finalize-scrollbars.ps1 (실제 설치본/cdt-test/xsql-test dropins 교체, opener 제거)


## 네비게이터 파란 파일명 가독성 (2026-11-09 ~ 11-10, 완료)
- 상황: 다른 플러그인이 네비게이터(Package/Project Explorer, Navigator) 파일명을 파란색으로 표시 -> 다크 배경에서 안 보임
- 그 플러그인의 이름/구현을 모름. 보통 경로:
  1. lightweight label decorator 의 decoration.setForegroundColor(파랑)  (가장 흔함)
  2. label provider 의 IColorProvider.getForeground
  둘 다 최종적으로 TreeItem 의 (cell) foreground 로 들어감 -> SWT Tree 단에서 고치면 출처와 무관하게 처리 가능
- 초기 방침(아래 "구현"에서 네이티브 트리 처리 방식을 바꿈): 워크벤치 창의 Tree 에 EraseItem 리스너. 항목 글자색과 배경의 WCAG 명암비 < 4.5:1 이고 배경이 어두우면
  색상(hue)은 유지하고 HSL 밝기만 올려 4.5:1 이상인 색으로 item.setForeground(col, 색) 교체.
  - 파랑(0,0,255) 은 다크 배경(43,43,43) 대비 1.65:1 -> 약 (133,133,255)
  - JFace StyledCellLabelProvider(Package/Project Explorer)는 PaintItem 에서 cell.getForeground() 를 읽음 -> 같은 paint 에 반영
  - 네이티브로 그리는 트리(Navigator)는 확인 필요 (SWT 가 EraseItem 전에 글자색을 읽는지)
- 구현 (plugin\src\eclip\darktheme\ReadableTreeColors.java, NativeTreeRows.java)
  - 판정: 배경 상대휘도 <= 0.18(어두움) 이고 명암비 < 4.5:1 이면 같은 hue 로 HSL 밝기를 0.01씩 올려 첫 4.5:1 색.
    무채색 + max<64(검정 계열)은 기본 글자색 220. 결과 캐시(최대 4096), Color 는 display dispose 때 해제.
  - 되쓰기: getForeground(col) 이 item 전체 색과 같으면 item.setForeground(c), 다르면 셀 색 setForeground(col, c).
    JFace 는 항상 셀 색을 씀 -> 다음에 JFace/프레임워크가 넣는 색이 그대로 이김.
  - StyleRange: item data 키는 "org.eclipse.jfacestyled_label_key_" + col (Policy.JFACE 뒤에 점 없음! ViewerRow 확인).
    range 배경이 있으면 그 배경 기준. 바뀐 range 만 clone 해서 배열 교체 + 행 redraw (레이아웃은 MeasureItem 때 이미 만들어짐).
  - 모드 2가지:
    - 이미 owner-draw(EraseItem 리스너 있음: Package/Project Explorer, JFace styled label) -> EraseItem 에서 고침.
      SWT 가 post-paint 에서 글자색을 다시 읽으므로 같은 paint 에 반영.
    - 네이티브로 그리는 트리(Navigator 등) -> SWT.Paint 리스너로 방금 그린 행만 검사 후 고침(다음 paint 에 반영).
      이유: EraseItem 리스너를 붙이면 SWT 가 항목을 직접 그리는 경로로 바뀌어 아이콘/글자가 2px 오른쪽으로 밀림
      (1차 시험에서 Navigator·raw Tree 의 모든 행이 바뀐 것을 픽셀 diff 로 발견 -> 방식 변경).
      행 순회는 TVM_GETNEXTITEM(TVGN_NEXTVISIBLE) + Display.findWidget(hwnd, hItem) (형제 수와 무관, 가상 트리도 보이는 행만).
      실패하면 공개 API(getItems 캐시) 순회로 대체. 나중에 owner-draw 가 되면 EraseItem 모드로 전환.
  - 모든 리스너 try/catch(Throwable). 끄기: -Declip.readablecolors=off
- 시험 (xsql-test, Java EE Helios SR2, Windows 11)
  - 시험 전용 plugin-verify(배포 안 함): 이름 접두어로 글자색을 넣는 lightweight decorator(Blue/Blue2/Navy/Black/Gray/LightBlue),
    styled label + IColorProvider + raw SWT Tree(item/cell 색) 시험 뷰, 4개 트리를 한 화면에 놓는 시험 perspective,
    트리 항목 색 덤프(TreeColorDump), 35초 뒤 Blue3.txt 생성(늦게 들어오는 색).
  - scripts\run-navcolor-tests.ps1 (before = -Declip.readablecolors=off, after = 기본), analyze-navcolors.ps1, nav-compare.ps1
  - 결과(덤프 + 화면 픽셀): 파랑(0,0,255)->(133,133,255), 남색(0,0,128)->(133,133,255), (0,102,204)->(41,148,255),
    회색 128->146, 검정->220, 하늘색(120,200,255)/노란 배경 위 파랑/qualifier(150) 그대로. item 색은 item 에, 셀 색은 셀에 되씀.
  - 픽셀 diff(전/후): 트리 안에서 바뀐 픽셀은 보정 대상 글자뿐. demo/.project/LightBlue/Normal.txt(선택 행) 동일.
    그 밖의 차이(메뉴바 글자, 에디터 탭/테두리, 캐럿)는 창 활성 상태 차이(전: 비활성, 후: 활성)로 확인.
  - 늦게 들어오는 색: 화면이 뜬 뒤(약 35초) Blue3.txt 생성 -> 데코레이터가 파랑을 넣은 뒤 세 탐색기 모두 (133,133,255).
  - 유휴 CPU 5초: 최종 빌드(17,839 bytes) 전/후 모두 94ms -> 다시 그리기 반복 없음. 워크스페이스 .log 에 eclip 관련 0건.
  - 최종 화면 diff(창 전체): 바뀐 픽셀 6,177개가 모두 보정 대상 파일명 글자 영역(메뉴·탭·에디터 등 그 밖은 0).
- 배포 (scripts\finalize-navcolors.ps1): dist jar 17,839 bytes, SHA-1 8DA7B7874A3A34CEC741E4BE92941159290BCE6D
  -> 실제 설치본/cdt-test/xsql-test dropins 교체(해시 일치), eclip.ssverify 제거, test-ws-* 정리.
  스크린샷: dist\screenshots\navigator-colors-before/after/compare.png
- 스크립트 안전 수정: 시험 스크립트가 JDK 21 javaw 를 전부 종료하던 것을, 명령줄에 test-ws-/xsql-test/cdt-test 가
  있는 프로세스만 종료하도록 변경(실제 설치본 Eclipse 는 건드리지 않음). finalize 는 실제 Eclipse 가 실행 중이면 교체를 건너뜀.


## 툴바 드롭다운 화살표 ▼ (2026-11-10, 완료)
- 증상: 에디터를 연 상태의 상단 툴바(New, Debug, Run, Run Last Tool, New Java Class, Search, Next/Previous Annotation,
  Back/Forward)와 뷰 툴바(Console, Task List 등) 버튼 오른쪽 ▼ 가 안 보임.
- 측정(scripts\run-toolbar-tests.ps1, Win11 26200): 네이티브 화살표는 7x4 삼각형 16px, 색 (40,40,40) 고정 -> 배경 43 과 사실상 같음.
  hover 때 화살표 부분 배경도 (39,53,65) 어두운 파랑이라 여전히 안 보임. 비활성 화살표는 (112,114,118) 로 보임.
- 1차 시도(폐기): SetWindowTheme(toolbar, "DarkMode") -> DarkMode::Toolbar 는 화살표 부분을 (56) 회색 상자로 칠하고
  화살표를 아예 그리지 않음. 원근법 바 "Java" 글자도 "J..."로 잘림.
- scripts\theme-probe.ps1: DarkMode::Toolbar 의 TP_DROPDOWNBUTTONGLYPH(7) 는 밝은 화살표(215), 비활성 141.
  (DarkMode_DarkTheme / DarkMode_InfoPaneToolbar 도 같은 그림, Explorer/DarkMode_Explorer/DarkMode_CFD 는 일반 Toolbar 와 같음)
- 구현: DarkToolbars (ToolBar 에 SWT.Paint 리스너, 네이티브가 그린 뒤 실행)
  - 사용 가능한 DROP_DOWN 항목마다 TB_GETITEMDROPDOWNRECT(WM_USER+103) 영역에 DarkMode::Toolbar 화살표를 DrawThemeBackground.
  - 시작할 때 한 번 그 화살표를 어두운 사각형에 그려 보고 밝지 않으면(그 스타일이 없는 Windows) 7x4 삼각형(220)을 직접 그림.
  - 비활성 버튼은 네이티브 회색 유지, 밝은 배경 툴바는 건너뜀, 툴바 폭에 잘린(숨겨진) 버튼은 건너뜀. 끄기: -Declip.darktoolbars=off
  - 빌드 번호 제한 없음(Windows + 32bit SWT 면 동작). 실패하면 그 기능만 꺼짐.
- 결과(전: -Declip.darktoolbars=off / 후: 기본):
  - 활성 화살표 10개 모두 (40,40,40) 16px -> (215,215,215) 16px, 남은 (40,40,40) 픽셀 0 (네이티브 화살표와 정확히 겹침).
  - hover 중인 New 버튼: 강조 (39,53,65)/(34,62,85) 그대로 + 화살표만 밝게. 비활성 3개(Back, Forward, Display Selected Console) 그대로.
  - 창 전체 픽셀 diff: 바뀐 픽셀 160개 = 화살표 10개 x 16px(메인 8, Task List 1, Console 1). 툴바 항목 53개 위치/크기 동일.
  - 유휴 CPU 5초: 전 62ms / 후(최종 jar 20,718 bytes) 47ms, 워크스페이스 .log eclip 관련 0건.
- 배포 (scripts\finalize-toolbars.ps1): dist jar 20,718 bytes, SHA-1 AEE8B67B6AEFA57E768F6FBFE3850A3FA835A0FD
  -> 실제 설치본/cdt-test/xsql-test dropins 교체(해시 일치), eclip.ssverify 제거, test-ws-* 정리.
  스크린샷: dist\screenshots\toolbar-arrows-before/after/compare.png
- 미확인: Windows 10 에서 DarkMode::Toolbar 화살표 그림 유무(없으면 시작 시 검사로 직접 그린 삼각형 사용).


## Shift + 휠 가로 스크롤 플러그인 (2026-11-11, 별도 jar eclip.hscroll_1.0.0.jar)
- 요청: 편집기에서 Shift + 휠 = 가로 스크롤 (휠 위 = 왼쪽, 휠 아래 = 오른쪽), 다크 테마와 별도 jar.
- SWT 3.6.2 원래 동작(소스 확인):
  - Widget.sendMouseWheelEvent: WM_MOUSEWHEEL -> SWT.MouseWheel 이벤트 (count = delta x 줄수 / 120, 나머지는 Display.scrollRemainder 에 누적,
    stateMask 는 GetKeyState). 리스너/필터가 doit=false 하면 LRESULT.ZERO 로 끝.
  - Scrollable.wmScrollWheel: Canvas(StyledText) 는 wParam 에 MK_SHIFT|MK_CONTROL 이 있으면 아무것도 안 하고 DefWindowProc -> 부모로 전달
    -> 결국 Shift + 휠은 편집기에서 무시됨. (WM_MOUSEHWHEEL 도 SWT 이벤트만 보내고 스크롤은 안 함)
  - StyledText 자체에는 휠 리스너 없음. JFace TextViewer 에 MOD1(Ctrl)+휠 = 한 화면 스크롤 리스너 있음(Shift 만이면 무시).
  - 호버 닫기(AbstractHoverInformationControlManager)는 display filter(MouseVerticalWheel) + 가로/세로 스크롤바 Selection 리스너.
  - 비교 편집기(TextMergeViewer.hsynchViewport)는 가로 스크롤바 Selection 이벤트로 좌우 창을 맞춤.
- 구현 (plugin-hscroll\src\eclip\hscroll): IStartup 이 Display.addFilter(SWT.MouseWheel, ShiftWheelScroller)
  - 조건: doit && (stateMask & MODIFIER_MASK) == SHIFT && widget instanceof StyledText, 가로 스크롤바가 있고 보이며 word wrap 아님.
    (조건이 안 맞으면 이벤트를 그대로 둠: Ctrl+Shift, 가로 스크롤 없는 텍스트 등)
  - doit=false (세로 스크롤/부모 전달 막음), 거리 = count x 줄높이(SCROLL_PAGE 면 pageIncrement), count>0(휠 위) = 왼쪽.
  - setHorizontalPixel(공개 API, 범위 제한 포함) 후 위치가 바뀌었으면 가로 스크롤바에 SWT.Selection 통지
    (SWT 자체 휠 스크롤과 같은 detail=NONE) -> 비교 편집기 좌우 동기화, 호버 닫힘이 스크롤바 드래그 때와 같게 동작.
  - SWT 내부 API 사용 안 함. Java 5 바이트코드(49), jar 3,375 bytes. MANIFEST Require-Bundle: org.eclipse.ui, ui.workbench, swt.
  - 끄기: Startup and Shutdown 환경설정 = org.eclipse.ui.workbench/PLUGINS_NOT_ACTIVATED_ON_STARTUP 에 eclip.hscroll
    (Workbench.startPlugins 가 extension.getNamespace() 로 비교), 또는 jar 삭제.
- 빌드: scripts\build-plugin.ps1 -PluginDir plugin-hscroll -JarName eclip.hscroll_1.0.0.jar -LogName build-hscroll-log.txt
  (기본값은 예전처럼 다크 테마; 기본 경로로 다시 빌드해도 같은 20,718 bytes 확인)
- 시험 방법 (scripts\run-hscroll-tests.ps1, wheel-test.ps1, 시험 전용 WheelTarget):
  - 시험 플러그인이 편집기 StyledText 의 창 핸들/줄높이 등을 파일로 씀 -> PowerShell(C#)이 그 창에 실제 WM_MOUSEWHEEL 을 SendMessage.
  - Shift/Ctrl 은 AttachThreadInput + SetKeyboardState 로 시험 Eclipse UI 스레드에만 누른 상태로 설정
    (SWT 가 GetKeyState 로 읽음). 전역 입력(SendInput) 없음 -> 사용자 마우스/키보드에 영향 없음.
  - 단계마다 GetScrollInfo 로 가로/세로 위치 측정, SWT 계산(나머지 누적 포함)을 흉내 낸 기대값과 비교.
  - 끝나면 시험 플러그인이 getHorizontalPixel/caret/selection 기록.
- 결과 (Windows 11, 줄 수 3, Courier New 10 줄높이 17px -> 한 칸 51px):
  - hs-base (hscroll 없음): Shift+휠 모든 단계 h=0 v=0 (원래 무시됨 확인), 일반 휠 v=51, Ctrl+Shift 한 화면(697px) -> 12 PASS
  - hs-java (다크+hscroll): 51 / 153 / 102 / 왼쪽 끝 0 / 미세 휠 1/3칸 x6 = 102 / 오른쪽 끝 910(=스크롤바 최대) / 0,
    일반 휠 v=51 그대로, Ctrl+Shift 한 화면 그대로, 마지막 8칸 = 408 -> 12 PASS. caret/selection 변화 없음, hPixel = 스크롤바 = 408.
  - hs-alone (hscroll 만, 다크 테마 없음): 12 PASS
  - hs-xsql (WTP XML 편집기 Source 탭, *.xsql = XML 로 등록한 워크스페이스): 오른쪽 끝 2174 포함 12 PASS
    (등록 안 된 워크스페이스로 XML 편집기를 강제로 열면 "Unsupported Content Type" 대화상자가 떠서 1차 실행은 무효)
  - hs-c (CDT 편집기, cdt-test): 1차는 wide.c 가 한 화면에 다 들어가 Ctrl+Shift 한 화면 스크롤 단계만 FAIL(세로로 갈 곳 없음,
    플러그인 문제 아님) -> 파일을 길게 만들고, 세로 범위가 0이면 그 단계는 "안 움직임"을 기대하도록 시험 수정 -> 12 PASS (오른쪽 끝 745)
    (cdt-test 의 org.eclipse.cdt.scripting 시작 오류는 예전부터 있던 Java 21 문제, eclip 관련 로그 0건)
  - hs-off (jar 있음 + PLUGINS_NOT_ACTIVATED_ON_STARTUP=eclip.hscroll): 번들 상태 STARTING(활성화 안 됨), 결과는 hs-base 와 같음 -> 12 PASS
  - 화면: dist\screenshots\hscroll-before/after/compare.png (8칸 후 408px 이동, 가로 스크롤바 위치 이동)
- 배포 (scripts\finalize-hscroll.ps1): eclip.hscroll_1.0.0.jar 3,375 bytes, SHA-1 573A94FC66F28D9A8F82B3B061F8A1027B468611
  -> 실제 설치본/cdt-test/xsql-test dropins 에 추가(해시 일치), 다크 테마 jar 는 그대로(해시 일치), eclip.ssverify 제거, test-ws-* 정리.
- 시험 스크립트 추가 사항: run-editor-test.ps1 에 -HScroll, -WheelTest, -WheelExpect, -PluginCustomization.
- 미확인: 실제 마우스 하드웨어 입력(시험은 같은 WM_MOUSEWHEEL 메시지를 창에 직접 보냄), 64비트 Eclipse, 콘솔/비교 편집기 실제 화면.


## 콘솔·표·폼 화면 글씨색 + 입력창 다크 (2026-11-11, 다크 테마 jar 갱신)
- 요청: 콘솔이나 다른 모든 화면의 파란색·검정색 글씨가 다크 모드에서 안 보임 -> 최적화. 입력창도 어둡게.
- 원인 조사
  - Ant 콘솔 기본색(AntUIPreferenceInitializer): 정보 (0,0,255), 디버그 (0,0,0), 오류 (255,0,0), 경고 (250,100,0), 상세 (0,200,125).
    디버그 콘솔은 이미 plugin.xml colorOverride 로 처리됨. 프레임워크 MessageConsole 은 스트림마다 자기 색.
  - 콘솔 StyledText 는 LineStyleListener(TextConsoleViewer) 로 줄 색을 줌. 리스너는 등록 순서대로 같은 이벤트를 받으므로
    뒤에 붙인 리스너가 e.styles 를 고칠 수 있음. 단, 리스너가 하나도 없던 StyledText 에 붙이면 setStyleRanges 가 무시되어
    편집기 색이 사라짐 -> 이미 LineGetStyle(3002) 리스너가 있고 PageBook(Console 뷰) 안에 있을 때만 붙임
    (WTP XML 편집기 Highlighter 도 LineStyleListener 라서 PageBook 조건으로 제외).
  - 표: 트리와 같은 세 경로(항목 색, 칸 색, JFace StyleRange). 네이티브 표는 Paint 후 검사, owner-draw 표는 EraseItem.
  - Skin 이벤트는 Composite.updateLayout 직전(runSkin)에 옴 -> 입력창이 아직 폭 0 인 상태에서 스타일을 바꾸게 됨.
- 구현
  - ReadableColors: 트리 + 표 + 콘솔(LineStyleListener 로 그릴 때만 색 교체, 저장 안 함) + 폼 FormText(기본 글자색 검정 -> 보정).
  - DarkInputs (Windows 10 1809+): 텍스트 상자/콤보 DarkMode_CFD, 여러 줄 입력창 DarkMode_DarkTheme(Win11, 테두리+스크롤바
    다크; 없으면 DarkMode_Explorer 스크롤바만), 스피너 자식 창(Edit=CFD, msctls_updown32=Explorer), 체크박스/라디오
    (DarkMode_DarkTheme 이 글자색 흰색이면 그것, 아니면 체크박스 Explorer / 라디오 테마 끄기 = 클래식 + SWT 글자색).
    Win11 스타일 유무는 GetThemeColor(cue banner 글자색 밝음) + 스크롤바 트랙 그려서 어두운지로 판단.
  - 안내 문구(cue banner): Windows 가 (87,87,87) 로 그림(CFD 도 같음, DarkTheme 만 168) -> SWT.Paint 에서 EM_GETRECT 위치에
    (160,160,160) 으로 덧그림 (비어 있고 포커스 없고 enabled 일 때만, SINGLE + 왼쪽 정렬).
  - 끄기: -Declip.darkinputs=off (입력창·체크박스), -Declip.readablecolors=off (트리·표·콘솔·폼 글씨). 환경설정은 새로 안 씀.
- 시험 (scripts\run-console-tests.ps1: ci-before/after = 콘솔 시험 perspective, forms-before/after = PDE plugin.xml 편집기;
  before = 두 기능 끔) + 시험 전용 ConsoleTest(빌드 콘솔: Ant 기본색, 프레임워크 콘솔: 파랑/남색/검정/색 없음/하늘색),
  InputTestView(표, 입력창, 체크박스/라디오/버튼, FilteredTree), TreeColorDump(STYLEDTEXT/TABLE/INPUT/BUTTON 덤프)
  - 콘솔 줄 색은 StyledText.getLineStyleData(패키지 private, 리플렉션)로 모든 리스너를 거친 결과를 덤프
    (redraw 만으로는 캐시된 레이아웃 때문에 리스너가 다시 불리지 않음).
  - 측정: scripts\analyze-console.ps1 (가장 배경에서 먼 픽셀들 중 최빈색 = 글자색, ClearType 번짐 제외), measure-boxes.ps1,
    diff-ci.ps1 / diff-ci2.ps1.
- 시험 중 발견하고 고친 것
  1. 시험 콘솔 두 개가 같은 콘솔을 보여 줌: ConsoleView 가 새 콘솔 페이지를 asyncExec 으로 만들어서 display() 가 무시됨
     -> 1.5초 뒤 display + pin (시험 코드).
  2. 편집 가능한 콤보의 첫 글자가 잘림("ditable combo", 긴 글은 46자 밀림): 폭 0 일 때 SetWindowTheme -> 콤보가 편집칸을
     다시 배치하며 스크롤. 독립 SWT 프로브(research\probe-swt\InputProbe.java)로 재현 -> 폭이 생긴 첫 Resize 때 적용하니
     테마 없는 경우와 같은 결과(first=0, 긴 글 first=11).
  3. 안내 문구 명암비 1.62 -> 덧그리기로 4.48.
  4. 여러 줄 입력창: CFD 는 테두리만 어둡고 스크롤바 밝음, Explorer 는 스크롤바만 어둡고 테두리 흰색 -> Win11 DarkTheme 로 둘 다.
  5. PDE 폼 편집기 본문(FormText) 글씨가 (0,0,0) 명암비 1.48 (이전 버전부터) -> 보정 후 220. 섹션 설명(읽기 전용 Text)도 220.
  6. 체크박스/라디오 글씨가 검정 (SWT 3.6 은 테마 켜진 체크박스에 setForeground 무시, ButtonProbe 로 확인) -> 다크 스타일.
     글자색만 넣으면 SWT 가 버튼을 기본 배경(240)으로 칠해 흰 글씨가 안 보임 -> 부모(패널) 배경색도 지정, 부모가 밝으면 그대로.
- 남은 한계: 검색창 호스트(테두리 있는 Composite) 바깥 2px 테두리는 SWT 가 전역 Edit 테마로 직접 그림(밝게 남음),
  폼 페이지 바탕 흰색(이전부터), 표 머리글, Link 위젯 링크색, Mylyn TextSearchControl 은 setBackground 를 무시함(SDK 엔 Mylyn 없음).
- 결과 (최종 jar 29,676 bytes, Windows 11 26200, xsql-test)
  - 콘솔 글자색(화면 픽셀, 배경 43): 파랑 1.65 -> (133,133,255) 4.58, 남색 1.13 -> 4.58, 검정 1.48 -> 220 10.33,
    빨강 3.54 -> (255,87,87) 4.55, 주황 4.64 / 초록 6.44 / 하늘색 7.76 / 색 없음 10.33 그대로. 콘솔 StyledText readableMark=true,
    편집기 StyledText 는 false.
  - 표: 항목 파랑, 칸 남색, JFace StyleRange 파랑, IColorProvider 파랑 -> (133,133,255) 4.58, 검정 -> 220.
  - 입력창: 배경 56 / 글자 220 (8.55:1), 읽기 전용 콤보 face 51 + 흰 글자, 테두리 155, 스피너 버튼 다크(51/155),
    안내 문구 87 -> 160 (FilteredTree 4.48), FilteredTree·Error Log 검색창 호스트 56, 라벨용 Text 는 43.
    편집 가능 콤보 글자 잘림 없음. 체크박스/라디오: 전 = 240 상자 + 검정 글자, 후 = 배경 43 + 흰 글자(체크 12.3, 라디오 14.2),
    비활성 체크박스 146 (4.55), 누르는 버튼은 그대로.
  - PDE plugin.xml 편집기: FormText 본문 (0,0,0) 1.48 -> 220 10.33, 섹션 설명 1.44 -> 9.06, 링크 (86,156,214) 그대로.
  - 픽셀 diff (전/후): 자바 편집기(글자+룰러) 0, XML 편집기(.xsql Source 탭, readableMark=false) 0, Task List·Error Log 트리 0,
    메인 툴바 0. 그 밖의 차이는 의도한 영역뿐이고, 라벨 몇 곳의 최대 채널 차이 1(ClearType 반올림), 제목표시줄(창 활성 상태).
  - 유휴 CPU 5초: 16~141 ms (전/후 비슷), 워크스페이스 .log 의 eclip 관련 0건 (모든 실행).
- 배포 (scripts\finalize-console.ps1): eclip.darktheme_1.0.0.jar 29,676 bytes, SHA-1 71F5D03E05C9E1CBE4FAD558E0A3322852CD721B
  -> 실제 설치본/cdt-test/xsql-test dropins 교체(해시 일치), eclip.hscroll 은 세 곳 모두 그대로(xsql-test 는 시험 중 빠진 것을 다시 넣음, 해시 일치),
  eclip.ssverify 제거, test-ws-* / proj-* / build 폴더 정리.
  스크린샷: dist\screenshots\console-inputs-before/after/compare.png, forms-before/after.png
- 미확인: Windows 10(1809~21H2)에서의 모양(Win11 전용 스타일 대신 쓰는 경로: 여러 줄 입력창 Explorer, 라디오 클래식),
  64비트 Eclipse, 실제 Ant 빌드 출력(시험은 같은 색으로 쓴 MessageConsole), 다른 플러그인의 실제 콘솔/뷰.


## 폼 화면 + 표 머리글·격자선 + 날짜·슬라이더·버튼 다크 (2026-11-11, 다크 테마 jar 갱신)
- 요청: form 화면(PDE 편집기 등)과 Problems 등의 표(열 제목 줄), 날짜 선택, 슬라이더, 폼 편집기 페이지의 섹션 바깥 바탕.
  Windows 11 전용(그 미만 고려 안 함).
- 원인 조사 (SWT 3.6.2 / forms 3.5 소스, 독립 프로브 research\probe-swt\DarkProbe.java, research\probe-plugin\PluginProbe.java)
  - 열 제목 줄(SysHeader32): DarkMode_ItemsView(탐색기 다크 열 제목, face 25 / hot 67 / pressed 131)는 바탕만 어둡고 글자는
    검정. 머리글은 부모 창에 NM_CUSTOMDRAW 로 물어보므로 부모 창을 서브클래싱해 CDDS_PREPAINT -> CDRF_NOTIFYITEMDRAW,
    CDDS_ITEMPREPAINT -> SetTextColor(220). SWT 3.6 은 머리글의 NM_CUSTOMDRAW 를 처리하지 않음(소스 확인).
    부모: Table = ListView 자신(LVM_GETHEADER), Tree = 첫 열을 만들 때 생기는 hwndParent(SysHeader32 + SysTreeView32 를 담음,
    스킨 시점에 없을 수 있어 첫 Paint 에서 다시 시도). DarkMode_DarkTheme 머리글은 face 44 로 행(43)과 구분 안 됨.
  - 격자선: Table = ListView LVS_EX_GRIDLINES (240,240,240), 행 아래 y = 머리글 높이 + k*행높이 - 1, 열 x = HDM_GETITEMRECT.right
    - 가로 스크롤 위치. Tree = SWT 가 DrawEdge(BDR_SUNKENINNER) 로 COLOR_3DLIGHT(227), y = k*행높이 - 1, x = 표시 순서대로 열
    너비 누적 - 1. SetSysColors 는 시스템 전체라 제외, linesVisible 끄기는 앱 상태를 바꿔서 제외 -> Paint 리스너로 (62,62,62) 덧그림.
  - 2px 테두리: SWT Composite.wmNCPaint 가 CANVAS 상태 + WS_EX_CLIENTEDGE 면 전역 display.hEditTheme 로 그림(바깥 171,173,179,
    안쪽 흰색). 트리 hwndParent(borderHandle)도 같음. hEditTheme 교체는 대화상자까지 바뀌어 제외 -> 서브클래스에서 WM_NCPAINT 뒤에
    다시 그림(트리: 바깥 130,135,144 = 다크 ListView 테두리 실측값, 안쪽 = 바탕; 패널: 안쪽 줄만 바탕색). CANVAS 여부는
    Widget.state 리플렉션. 스타일을 끈 달력의 고전 3D 테두리(아래·오른쪽 흰색)도 같은 방법.
  - 날짜 칸(SysDateTimePick32): native/색 지정/Explorer/CFD/DarkTheme/클래식 어느 것도 칸이 안 어두워짐(DateProbe) ->
    SWT.Paint 에서 copyArea 후 HSL 밝기 뒤집기 L' = 0.22 + (1-L)*(0.863-0.22) (흰색 -> 56, 검정 -> 220, 색상·채도 유지, 캐시),
    위아래 화살표 창(msctls_updown32)은 빼고 DarkMode_Explorer. ClearType 가장자리 색이 뒤집히면 주황/파랑 번짐(5배 확대로 확인)
    -> 그 칸 글꼴만 같은 LOGFONT 에 lfQuality = ANTIALIASED_QUALITY(회색 부드럽게).
  - 달력(SysMonthCal32): SetWindowTheme("","") + MCM_SETCOLOR 6가지(바탕 43, 글자 220, 제목 (120,160,210), 제목 글자 20, 월 바탕 43,
    다른 달 130). 날짜 칸의 ▼ 달력: DTN_DROPDOWN(-754, 부모 창으로 오고 SWT 는 처리 안 함)에서 DTM_GETMONTHCAL 로 받아 같은 처리
    + MCM_GETMINREQRECT 로 크기 맞춤(실측: 고전 196x168 = 원래 크기, DropDown 창 202x174). F4 로 연 상태를 PrintWindow 로 캡처해 확인.
  - Slider = SCROLLBAR 컨트롤 -> DarkMode_Explorer. Scale(트랙바)는 배경색만(없으면 밝은 상자), 트랙·눈금·손잡이는 그대로 잘 보임.
    누르는 버튼: DarkMode_DarkTheme::Button BP_PUSHBUTTON 글자색이 밝을 때만(GetThemeColor) 그 스타일 + 패널 배경(둥근 모서리).
  - 폼 흰 바탕: FormToolkit.createScrolledForm 이 setExpandHorizontal(true) -> layout -> Composite.updateLayout -> display.runSkin()
    -> 테마가 먼저 칠하고 툴킷이 그 뒤 setBackground(흰색). 처음 구현(asyncExec 으로 다시 칠하기)은 asyncExec 이 메시지 큐가 빌 때
    (WM_PAINT 처리 뒤) 돌아서 흰 화면이 한 번 그려짐 -> Widget.reskin(SWT.NONE) 으로 다음 runSkin(readAndDispatch 맨 앞,
    PeekMessage 전)마다 색(배경+글자)이 바뀌었는지 확인해 바뀐 것만 다시 칠하고, 이벤트 루프가 비면(asyncExec) 마지막 확인 후 끝.
    바뀐 게 없으면 아무것도 안 함(무한 다시 그리기 방지), 컨트롤당 최대 10번.
  - 폼 제목/섹션 제목 줄: Form.setTextBackground(60->43 그라데이션), setHeadColor(H_BOTTOM_KEYLINE1 75, KEYLINE2 30, H_HOVER_*,
    TB_TOGGLE*), Form.setForeground(제목색을 ReadableColors 규칙으로 밝게). Section.setTitleBarBackground/GradientBackground
    (60,63,66), setTitleBarBorderColor (85,90,96), setTitleBarForeground(밝힌 파랑), setToggleColor/ActiveToggleColor.
    섹션은 제목 줄 그라데이션을 배경 이미지로 캐시하므로 SWT.Resize 를 알려 버리게 함.
    TITLE_BAR 섹션은 INHERIT_DEFAULT 라 제목·화살표·제목 툴바가 섹션 배경(그라데이션)을 물려받아야 하는데 테마의 패널색 때문에
    검은 상자 -> 그 셋만 setBackground(null) (textLabel 은 protected 필드, 리플렉션). 처음에 client 까지 null 로 해서 그라데이션
    이미지가 섹션 전체에 타일로 깔려 줄무늬가 생김(PDE Plug-in Content 섹션) -> 셋으로 한정해 해결.
    제목 줄 없는 TWISTIE 영역: 토글이 그릴 때마다 제목 글자색을 titleBarForeground(필드 null -> 검정)로 되돌림 -> private 필드를
    리플렉션으로 지정, 화살표 색이 null 이면 글자색 기준으로 지정.
- 구현: WindowHooks(Callback 하나로 서브클래싱, hwnd -> 원래 프로시저, 머리글 글자색/테두리 다시 그리기/DTN_DROPDOWN,
  WM_NCDESTROY 와 Dispose 에서 원래 프로시저 복원, 우리 처리의 예외는 삼키고 원래 프로시저의 예외는 그대로 전달),
  DarkLists(머리글·격자선·테두리), DarkPickers(날짜·달력), DarkForms(폼, org.eclipse.ui.forms;resolution:=optional),
  DarkInputs(applyPush/applySlider, 다시 칠할 때 안내 문구 Paint 리스너·콤보 Resize 리스너 중복 방지 MARK),
  DarkThemeStartup(colorize 분리, 새 스위치). 빌드 classpath 에 org.eclipse.ui.forms 추가. 모든 class 49(Java 5).
- 끄기: -Declip.darktables=off (머리글·격자선), -Declip.darkframes=off (2px 테두리), -Declip.darkcontrols=off
  (날짜·달력·슬라이더·Scale·누르는 버튼), -Declip.darkforms=off (폼). 넷 다 끄면 이전 jar 와 같은 화면(wt-off, 시계 칸·포커스만 다름).
- 시험 (scripts\run-widget-tests.ps1, 이전 jar = research\prev\ 의 29,676 bytes)
  - wt-*: 시험 perspective(WidgetTestView: 머리글·격자선 표/테두리 트리/늦게 열이 생기는 트리/날짜·시간·달력/Scale/Slider/버튼/
    테두리 패널, FormsTestView: FormToolkit 으로 만든 폼(제목 그라데이션, TITLE_BAR+TWISTIE+설명+제목 툴바 섹션, 표가 든 섹션,
    TWISTIE 영역, FormText) + Problems(시험용 마커 오류 2·경고 2) + Properties). wt-prev / wt-off / wt-after.
  - pf-*: PDE plugin.xml 편집기 + Problems. pp-*: FirstPaintLog(디스플레이 Paint 필터)로 폼 부품이 처음 그려질 때의 색 기록.
  - wt-life: ▼ 달력 열고 캡처(WidgetChecks), 시험 뷰·Problems·Properties 닫았다 다시 열기, 워크벤치 정상 종료.
  - ci-* / xs-*: 콘솔 시험 perspective, WTP XML 편집기(.xsql) 회귀 비교.
  - 측정: scripts\analyze-widgets.ps1 (머리글 줄, 격자선 위 픽셀, 테두리, TAG 컨트롤), measure-boxes.ps1, diff-widgets.ps1.
- 시험 중 발견하고 고친 것
  1. 폼 페이지가 asyncExec 다시 칠하기 전에 한 번 흰색으로 그려짐(asyncExec 은 WM_PAINT 뒤) -> reskin 확인 방식으로 바꿈.
     FirstPaintLog: 이전 jar 는 폼 부품 43개 중 7개가 밝게 처음 그려짐(본문 LayoutComposite 255 포함), 새 jar 는 3개뿐이고
     그 셋(FormHeading, TitleRegion, 제목 Label)은 배경색 없이 제목 영역 그라데이션 이미지를 그리는 부품(SWT 가 기본값 240 을
     돌려줄 뿐)이며 처음 그릴 때 이미 새 제목색 (77,176,255).
  2. PDE "Plug-in Content" 섹션 오른쪽에 가로 줄무늬: 섹션 client 까지 배경을 null 로 해서 제목 줄 그라데이션 이미지가 타일로
     깔림 -> 제목 줄 부품 셋으로 한정.
  3. "Twistie without title bar" 제목·화살표 검정(1.48) -> titleBarForeground 필드 + 화살표 색 지정, 220 (10.33).
  4. 날짜 칸 글씨의 ClearType 주황/파랑 번짐 -> 회색 안티앨리어싱 글꼴, 측정 글자 220 / 칸 56 (8.55, 입력창과 같음).
  5. 위아래 화살표 칸 오른쪽·아래의 흰 테두리(뒤집기 폭을 화살표 왼쪽까지로 잘라서 남음) -> 화살표 창만 클리핑에서 빼고 전체를 뒤집음.
  6. 시험 도구: 멈춘 터미널의 하네스가 계속 돌아 두 시험 Eclipse 가 겹침(서로 죽이고 스크린샷이 다른 창을 잡음)
     -> scripts\stop-harness.ps1 로 정리 후 깨끗하게 다시 돌림. ▼ 달력을 F4 로 여는 시험은 창이 뒤에 있을 때 키보드 포커스가 없어
     실패할 수 있음 -> 드롭다운 버튼 클릭으로도 시도.
- 결과 (최종 jar, Windows 11 26200, xsql-test, 이전 jar 대비)
  - 열 제목 줄: Problems·Properties·시험 표/트리·폼 안 표 모두 255/0 -> 25/220 (12.82).
  - 격자선: Problems 가로선 227 x598 (밝은 픽셀 598/598) -> 62 x598 (0/598), 표 240 -> 62, 세로선도 같음.
  - 테두리: 테두리 있는 트리 171,173,179 / 255 -> 130,135,144 / 43 (테두리 있는 표와 같음), 테두리 패널 안쪽 255 -> 56,
    달력 고전 테두리 -> 130,135,144 / 43.
  - 날짜·시간 칸 255/0 -> 56/220 (8.55), 달력 255 -> 43 + 제목 줄 (120,160,210), ▼ 달력 어둡게(PrintWindow 캡처),
    Scale 240 -> 43, Slider 240 -> 23, 누르는 버튼 253/0 -> 51/255 (12.63), 토글 선택 (204,228,247) -> 38/255, 비활성 249/131 -> 51/124.
  - 폼(시험 폼): 바탕 255 -> 43, 제목 영역 흰 그라데이션 + (0,120,215) 4.46 -> 60..43 그라데이션 + (77,176,255) 4.61,
    섹션 제목 줄 검은 상자 -> 그라데이션 + (77,176,255) 5.57, TWISTIE 제목 1.48 -> 10.33.
    PDE plugin.xml 편집기: 섹션 바깥 255 -> 43, 섹션 제목 (77,176,255) 4.6~5.63, Browse... 253/0 -> 51/255, Problems 머리글 25/220.
  - 네 스위치를 끈 새 jar(wt-off) = 이전 jar 화면 (차이: 시계 칸 초, 편집기 탭 활성 표시, 캐럿).
  - 뷰 닫았다 다시 열기 + 워크벤치 정상 종료: 40 초 안에 종료, JVM 크래시 0, .log 85줄/26 항목(WTP NLS 경고, 이전 jar 와 동일), eclip 0.
  - 회귀 비교 (diff-widgets, 이전 jar -> 새 jar): 시험 화면 편집기 0 px, 자바 편집기 0 px, 콘솔 두 개 0 px
    (콘솔 2 의 336 px 는 비교 상자 왼쪽 30 px 여백에 걸친 Error Log 격자선), .xsql XML 편집기 0 px.
    xs 창 전체 차이는 Problems 영역(머리글·격자선)뿐. 쉬는 CPU 5초: 새 jar 0~47 ms, 이전 jar 0~47 ms.
  - ▼ 달력 (wt-life 재시험, 2026-11-12): F4 로 열림, 어두운 달력 캡처 확인, 뷰 다시 열기·정상 종료·크래시 0.
- 배포 (2026-11-12, finalize-widgets.ps1): eclip.darktheme_1.0.0.jar 53,396 bytes
  SHA-1 7A90ED1A5264973266EFFFF8F2CBB78AAEA08ECE -> 실제 설치본, cdt-test, xsql-test dropins (해시 일치),
  eclip.hscroll_1.0.0.jar 3,375 bytes 세 곳 모두 유지. 시험 플러그인(ssverify)·시험 workspace 삭제.


## 비교 화면(Text Compare) 바뀐 부분 색 (2026-11-12, 다크 테마 jar 갱신)
- 증상: 다크 테마에서 Compare 화면(Text Compare)의 바뀐 부분이 제대로 안 보임.
- 원인 (org.eclipse.compare 3.5.101 TextMergeViewer 소스):
  - 변경 색은 JFaceResources.getColorRegistry() 의 테마 색 OUTGOING_COLOR(COLOR_BLACK) / INCOMING_COLOR(COLOR_BLUE) /
    CONFLICTING_COLOR(COLOR_RED) / RESOLVED_COLOR(COLOR_GREEN) (org.eclipse.compare plugin.xml 의 colorDefinition, 접두어 없음).
  - updateColors: SELECTED_X = 색 그대로(선택한 변경의 선), X = interpolate(색, 배경, 0.6)(다른 변경의 선),
    X_TEXT_FILL = 0.85(바뀐 단어 배경, ChangeHighlighter 의 StyleRange), X_FILL = 0.97(가운데·옆 막대·개요 막대 채우기).
    배경 = 에디터 배경(AbstractTextEditor.Color.Background, 다크 43).
  - 두 파일 비교(3-way 아님)는 getStrokeColor/getFillColor/getTextFillColor 가 항상 OUTGOING -> 검정 기반:
    선택 선 0(1.48), 다른 선 25(1.24), 바뀐 단어 36(1.10), 채우기 41(1.03) -> 거의 안 보임.
  - 기본 설정: USE_SINGLE_LINE=true, HIGHLIGHT_TOKEN_CHANGES=true (ComparePreferencePage.initDefaults).
  - RESOLVED 는 3-way 요약 칸(오른쪽 위 작은 사각형)에서 모두 해결됐을 때만 씀.
- 수정: plugin.xml 의 Eclip Dark 테마에 colorOverride 3개 (코드 변경 없음, APPLIED_VERSION 그대로)
  - OUTGOING_COLOR 238,238,238 / INCOMING_COLOR 31,179,235 : Eclipse 4.x e4-dark_preferencestyle.css 와 같은 값
    (https://github.com/eclipse-platform/eclipse.platform.ui/blob/master/bundles/org.eclipse.ui.themes/css/dark/e4-dark_preferencestyle.css)
  - CONFLICTING_COLOR 255,110,110 (테마의 ERROR_COLOR): 4.x 값 240,15,66 은 배경 43 에서 바뀐 단어 배경 (72,38,46) 명암비 1.07.
  - RESOLVED 초록은 어두운 배경에서도 잘 보여서 그대로.
  - eclip-dark.epf 에도 /instance/org.eclipse.ui.workbench/OUTGOING_COLOR 등 3줄 (기본 테마 키 = 색 id 그대로,
    ThemeElementHelper.createPreferenceKey).
  - 다른 사용처 검사(scripts\find-color-users.ps1, xsql-test 전체 jar 의 .class/plugin.xml/.css): 세 id 를 쓰는 건
    org.eclipse.compare 의 plugin.xml 과 TextMergeViewer.class 뿐 -> research\color-users.txt
- 시험 (scripts\run-compare-tests.ps1, xsql-test, 시험 전용 CompareTest: in-memory 텍스트 두 개(type txt -> Text Compare) 또는
  세 개(base/local/remote, LEFT_IS_LOCAL, 왼쪽 편집 가능)로 비교 편집기를 열고 최대화, TextMergeViewer 필드(리플렉션)와
  부품 위치를 research\compare-<tag>.txt 에 기록. 측정 scripts\analyze-compare.ps1 -> research\compare-pixels.txt)
  - cmp2-prev / cmp2-after (두 파일), cmp3-prev / cmp3-after (3-way), cmp2-light (플러그인 없음, 기본 밝은 화면),
    cmp2-epf (플러그인 없음 + epf), cmpadd-after (한쪽 없는 비교)
  - 두 파일, 화면 픽셀 (배경 43 기준 명암비): 바뀐 단어 36 (1.10) -> 72 (1.55) [밝은 화면 216 1.43],
    선택 선 0 (1.48) -> 238 (12.2) [0, 21], 다른 선 25 (1.24) -> 121 (3.25) [153 2.85], 채우기 41 (1.03) -> 48 (1.07) [247 1.07].
    가운데 연결선·옆 막대·개요 막대도 같은 색으로 확인.
  - 3-way: 들어오는 선 (25,25,127) 1.00 -> (38,97,119) 2.06, 바뀐 단어 (36,36,74) 1.04 -> (41,63,71) 1.28,
    충돌 선 (127,25,25) 1.39 -> (127,69,69) 1.91, 바뀐 단어 (74,36,36) 1.06 -> (74,53,53) 1.25, 나가는 선택 선 0 -> 238.
    충돌 줄 안에서도 들어오는/충돌 단어가 따로 칠해짐(토큰 diff 종류별, 원래 동작).
  - 창 전체 픽셀 diff(scripts\diff-images.ps1): 두 파일 83,562 px / 3-way 67,893 px, 전부 비교 화면 안 변경 표시
    (변경 줄 행 + 개요 막대 x 1883-1890). 메뉴·툴바·탭·상태 표시줄 0. 쉬는 CPU 0~62 ms, eclip 로그 0 (모든 실행).
  - epf 만: 기본 테마에 238/31,179,235/255,110,110 적용, 글자 창 안 측정값은 플러그인과 같음.
    단 가운데·옆 막대 바탕이 240 이라 선택 연결선(238)은 그 부분에서 안 보임(README 에 안내).
  - 한쪽 없는 비교(추가된 파일): 빈 쪽 StyledText 배경 255 (흰색). 원인 MergeSourceViewer.setEnabled(false) 가
    setBackground(null) -> 시스템 기본색. 이번 수정 범위(변경 색) 밖이라 그대로 둠, 사용자에게 알림.
- 배포: scripts\finalize-compare.ps1 -> eclip.darktheme_1.0.0.jar 53,792 bytes SHA-1 38795BA772CB09BAD412A46FD71ED399B2C472CA,
  실제 설치본/cdt-test/xsql-test dropins 교체(해시 일치), eclip.hscroll 세 곳 유지, ssverify·test-ws-* 정리
  (결과 research\finalize-compare.txt). 이전 jar 는 research\prev-compare\ 에 보관.
  스크린샷: dist\screenshots\compare-before/after.png, compare-3way-before/after.png, compare-colors-compare.png


## 표 칸 색 + 칸 안의 입력 컨트롤 다크 (2026-11-12, 다크 테마 jar 갱신)
- 요청: 표에서 입력 가능한 칸이 다크로 안 바뀜. 입력용 표 안 내용이 어떤 건 다크, 어떤 건 밝음.
  모두 다크로, 프레임워크가 표의 글자색·배경색을 바꾸는 경우 최종적으로 그려진 색을 보고 다크에 맞게.
- 원인 (SWT 3.6.2 / JFace 3.6 소스 + 시험 화면 측정 io-prev)
  - 테마는 Table/Tree 자체 배경(43)·글자(220)만 칠함. TableItem/TreeItem 의 항목 색(setBackground(Color))과 칸 색
    (setBackground(int, Color): JFace ITableColorProvider, ColumnLabelProvider, ViewerCell.setBackground)은 그대로 -> 그 칸만 밝음.
    ReadableColors 는 글자색만 고쳤고 밝은 배경 위 글자는 일부러 두었음.
  - 칸 안의 컨트롤(TableEditor/TreeEditor 의 Text·CCombo·Button, JFace 셀 편집기)은 Skin 이벤트 때 한 번만 칠함.
    프레임워크가 나중에 setBackground(흰색/노랑) 하면 그대로.
    - Text: DarkMode_CFD 스타일이 바탕을 56 으로 그리는데 글자는 프레임워크의 검정 -> 1.79.
    - CCombo: 흰 글상자·목록. ▼(SWT.ARROW 버튼)는 SWT 가 display.hScrollBarTheme()(밝은 스크롤바 테마, Button.wmDrawChild)로 그림 -> 240.
      CCombo.getChildren() 은 빈 배열, setBackground/Foreground 는 글상자·목록·▼ 에 전달. 콤보 자신은 부품에 가려 Paint 가 안 옴.
    - 체크박스: 프레임워크가 흰색을 칠하면 홀수 줄에서 240 상자.
  - SWT 그리기 순서: Table 은 EraseItem 뒤 CDDS_SUBITEMPREPAINT 에서 칸 색을 다시 읽음(같은 그리기에 반영),
    Tree 는 열 1 이상의 색을 EraseItem 전에 읽음 -> 다음 그리기부터(한 번 깜박일 수 있음).
- 수정
  - DarkBackgrounds (새): 밝은 배경(상대 휘도 > 0.18)의 다크 대응색. CIE L*a*b* 에서 L* 뒤집기
    L*out = L*base + (100 - L*in) x 0.75 + min(C, 40) x 0.1, 상한 base + 22. 채도 min(C x 0.9, 30), sRGB 밖이면 0.9배씩 줄임.
    흰색 = base 그대로, 무채색은 회색. base = 표 배경(43), 입력 컨트롤은 입력창 색(56).
    버린 안: HSL 뒤집기(파스텔이 너무 진하고 밝음), 흰색만 base 로 보내는 비단조 규칙(흰 -> 56 인데 240 -> 43 처럼 순서가 뒤집힘),
    픽셀 후처리(깜박임, 비용, 아이콘·선택 색까지 뒤집힘), 부모 창의 NM_CUSTOMDRAW 가로채기(침습적, 트리 열 1 이상은 SWT 가 직접 그림).
  - ReadableColors.fixItem 0단계: 칸을 그리는 배경(getBackground(i))이 표 배경과 다르고 밝으면 대응색을, 그 색이 항목 전체에서
    왔으면 항목에, 아니면 그 칸에 다시 씀. 이어서 글자색을 새 배경 기준 4.5:1 이상으로. fixRanges(StyledCellLabelProvider 범위)
    배경도 같은 규칙. 어둡게 바꾼 칸의 글자는 readablecolors=off 여도 맞춤(안 그러면 검정 글씨가 어두운 칸에 남음).
  - DarkCellControls (새): 표·트리와 그 안(부모 3단계까지)의 컨트롤에 Paint 리스너. 그릴 때마다 지금 색을 확인해 밝으면
    대응색(입력 컨트롤 = 56 기준, 나머지 = 표 배경 기준) + 읽히는 글자색. CCombo 의 글상자·▼ 가 그려질 때 CCombo 자체를 먼저
    확인 -> setBackground 가 글상자·목록·▼ 로 전달(펼친 목록까지 어두움). 1초에 10번 넘게 바뀌면 5초 쉼(프레임워크와 싸움 방지).
  - DarkInputs.applyArrow: SWT.ARROW 버튼을 그린 뒤 OpenThemeData("DarkMode_Explorer::ScrollBar") 의 SBP_ARROWBTN 으로
    다시 그림(보통 / BM_GETSTATE 의 BST_PUSHED 면 눌림 / 사용 불가). 테마 데이터는 Display 종료 때 닫음. darkinputs 스위치.
  - DarkThemeStartup: CCombo 가지(입력창 색, 목록 스크롤바 다크, 2px 테두리), darkenInput 에서 표·트리를 검색창 바깥 틀(FIELD_HOST)로
    보던 문제 수정(표 안의 테두리 없는 셀 편집기 때문에 표 전체가 56 이 되던 것).
  - 새 끄기 옵션 -Declip.darkcells=off (칸 배경 + 칸 안 컨트롤). 글자색은 readablecolors, ▼ 는 darkinputs.
- 시험 (scripts\run-io-tests.ps1, xsql-test, 시험 전용 IoTableTestView / IoTestPerspective, -Declip.iotest=true 로 6초 뒤 A 칸 편집,
  12초 뒤 B 다시 칠하기. 측정 scripts\analyze-io.ps1 -> research\io-pixels.txt)
  - 표: A JFace 표 + ITableColorProvider(편집 칸 흰색/검정, 0열 240/128, 키 칸 220,235,255/파랑, 필수 빈 칸 255,255,200,
    오류 줄 255,220,220/빨강, 5번 줄 색 없음) + Text/ComboBox 셀 편집기, B SWT 표 + TableEditor Text/CCombo(READ_ONLY)/체크박스
    (모두 흰색, 홀수 줄 항목 색 245, 0번 글상자 포커스 노랑), C 열 있는 TreeViewer(그룹 줄 230, 칸 흰색, 노란 칸 하나),
    D StyledCellLabelProvider(흰/노랑 칸, 검정/파랑 글씨).
  - 경우: io-prev(이전 jar), io-after, io-off(-Declip.darkcells=off), io-notext(-Declip.readablecolors=off), io-light(플러그인 없음),
    io-list-prev / io-list(36초에 B 마지막 CCombo 목록을 펼쳐 Control.print 로 저장 research\list-<tag>.png).
  - 결과(t+59s 덤프 + 캡처): 밝게 그려진 칸 io-prev A 15/25, B 7/12, C 14/18, D 6/6 (42/61) -> io-after 0/61.
    칸을 그리는 색 기준 최저 명암비 A 3.15 -> 4.53, B 10.33 -> 9.49, C 10.33 -> 8.42, D 8.34 -> 4.57 (모두 4.5 이상).
    화면 픽셀 최저값(A 2.23, C 3.86)은 "1", "10" 같은 가는 글자의 ClearType 번짐(밝은 화면에서도 "1" 은 2.41 로 잼).
    색: 흰 칸 -> 43, 240/128 -> 51/156 (4.60), 220,235,255/파랑 -> 47,59,73/153,153,255 (4.53), 255,255,200 -> 50,53,14,
    255,220,220/빨강 -> 79,55,56/255,133,133 (4.62), 245 -> 49 (9.49), 230 -> 57 (8.42), D 노랑/파랑 -> 50,53,14/143,143,255 (4.57).
    편집 중인 행(선택 37)의 검정 글씨 1.37 -> 220 (11.18).
  - 칸 안 컨트롤: 전 Text 56 + 검정 1.79 x3, 노란 Text, CCombo 255 x4 + ▼ 240 x4, 체크박스 240 x2 -> 후 Text 56/220 8.55,
    노랑 -> 64,67,27/220 7.52, CCombo 56/220 (콤보·글상자·목록·▼ 모두 56), ▼ 그림 23, 체크박스 43. 셀 편집기 56/흰 11.73 그대로.
  - 펼친 목록(research\list-io-list*.png, Control.print): 255/검정 -> 56/220 8.55, 선택 항목은 시스템 강조색.
    (io-list 는 ReadableColors 수정 전 빌드 61,950 bytes 로 찍음. DarkCellControls 는 최종 61,970 과 같은 코드.)
  - io-off: 칸 결과가 io-prev 와 같음(스위치 동작). io-notext: 어둡게 바꾼 칸은 모두 4.53 이상, 배경을 안 바꾼 칸(표 바탕 43 위
    검정: B 0열 짝수 줄, C 자식 줄 0열)은 1.48 그대로(그 스위치의 뜻).
  - 쉬는 CPU 새 jar io 실행 0~16 ms, eclip 로그 0 (모든 실행).
  - 회귀 (scripts\run-io-regression.ps1 + diff-widgets.ps1 -Report, 이전 jar vs 새 jar 같은 화면):
    rg-wt(위젯 시험 화면) 109 px = 시계 칸의 초, 편집기 0 / rg-pf(PDE 폼 편집기 + Problems) 0 / rg-ci(콘솔 2 + 입력창 화면
    + 편집기) 0 / rg-xs(XML Source) 0 / rg-xd(XML Design, 열 있는 트리) 0 / rg-nav(탐색기 3 + 시험 트리) 1,186 px = 시험 트리의
    노란 배경 StyleRange("Blue on yellow") 255,255,128 + 0,0,255 -> 56,58,7 + 153,153,255 (4.70), 의도한 변경.
    쉬는 CPU 새 jar 0~47 ms / 이전 jar 0~78 ms, eclip 로그 0. 결과 research\io-regression.txt, io-regression-diff-*.txt.
  - 측정 중 주의: 이전 세션 끝에 본 research\zoom-io-after-ccombo.png(흰 CCombo)는 빌드 실패 전 jar 로 찍은 옛 캡처였음.
    새 jar 캡처를 픽셀로 다시 재서 글상자 56 / ▼ 23 을 확인, 남은 문제는 CCombo 자체와 펼친 목록(255) -> 위 CCombo 수정.
- 배포: scripts\finalize-io.ps1 -> eclip.darktheme_1.0.0.jar 61,970 bytes SHA-1 904181A019160DF9D0491333ECDD4C5C9EED8BAD,
  실제 설치본(Eclipse 꺼져 있음 확인)/cdt-test/xsql-test dropins 교체(해시 일치), eclip.hscroll 세 곳 유지(해시 일치),
  ssverify·test-ws-* 정리 (결과 research\finalize-io.txt). 이전 jar 는 research\prev-io\ 에 보관(53,792 bytes, 38795BA7...).
  스크린샷: dist\screenshots\io-table-before/after.png, io-table-compare.png, io-combo-list-before/after.png


## 탐색기 트리 Shift + 휠 가로 스크롤 (2026-11-13, eclip.hscroll jar 갱신)
- 요청: 왼쪽 Explorer 탭(Package Explorer 등)에서도 Shift + 휠 가로 스크롤.
- SWT 3.6.2 Tree 소스 확인 (research\src\...\widgets\Tree.java, ScrollBar.java, Scrollable.java):
  - Tree 는 CANVAS 가 아니라 Scrollable.wmScrollWheel(update=false): SWT.MouseWheel 을 보낸 뒤 WM_MOUSEWHEEL 을 Windows 트리
    컨트롤(SysTreeView32)에 그대로 넘김. 필터가 doit=false 면 네이티브까지 안 감(Tree.WM_MOUSEWHEEL 은 그 뒤 항목 툴팁만 숨김).
  - 가로 스크롤 방식이 두 가지:
    (가) Windows 가 그리는 트리(Navigator, C/C++ Projects): 트리 창(handle)이 자기 가로 스크롤바를 가지고 스스로 스크롤.
    (나) 열이 있거나 MeasureItem 리스너가 있는 트리(Package/Project Explorer = JFace styled label, Problems 같은 열 트리):
         MeasureItem 이면 첫 NM_CUSTOMDRAW 에서 createParent() -> SWT 가 만든 창 hwndParent(+숨은 머리글) 안에 트리 창이 들어가고
         트리 창은 TVS_NOHSCROLL. 가로 스크롤바는 hwndParent 것이고 WM_HSCROLL(hwndParent) -> wmScroll(update=true) ->
         setScrollWidth() 가 트리 창과 머리글을 -위치 만큼 옮김. 범위(scrollWidth)는 열 너비 합 또는 MeasureItem 의 x+width 최대값.
    ScrollBar 공개 메서드(getSelection/getMaximum/getThumb/getVisible/setSelection)는 Scrollable.scrolledHandle() 창을 씀
    = (가) 트리 창, (나) hwndParent (열 0개 + scrollWidth 0 이면 트리 창).
  - 공개 API 로 트리를 옆으로 스크롤할 방법 없음: ScrollBar.setSelection 은 스크롤 상자만 옮김((가) 네이티브는 자기 위치를 따로 가짐,
    (나) setScrollWidth 가 안 불림). showItem/showColumn 은 위치를 정할 수 없음.
- Windows 트리 컨트롤의 Shift + 휠 (research\treeview-wheel-probe.ps1: Eclipse·SWT 없이 WinForms TreeView(=SysTreeView32, Explorer
  스타일, hot tracking), 메시지 좌표 = 11번째 줄): 휠 아래 = 세로 3줄 / Shift + 휠 아래 = 아무 일 없음 / Shift + 휠 위 = 스크롤 없이
  좌표 아래 줄(11) 선택 / Ctrl + 휠 위 = 없음 / Ctrl+Shift + 휠 위 = 좌표 아래 줄 선택 -> research\treeview-wheel-probe.txt.
  Eclipse(이전 jar)도 같음: 첫 Shift + 휠 위 메시지에서 Package/Project Explorer, 열 있는 트리의 선택이 메시지 좌표 아래 줄로 바뀜
  (TVN_SELCHANGED -> SWT.Selection). 처음엔 사람이 PC 를 쓰는 줄 알았는데, 이벤트 로그(MouseDown/KeyDown 0건)와 단계 시간으로 확인.
- 구현 (plugin-hscroll\src\eclip\hscroll)
  - ShiftWheelScroller: StyledText 경로는 그대로. Tree: Shift 만 눌린 휠이면 항상 doit=false (가로 스크롤바가 없어도: 위의 줄 선택
    방지, 네이티브 Shift + 휠은 그 밖에 하는 일이 없음). 가로 스크롤바가 보이면 거리 = count x getItemHeight() (SCROLL_PAGE 면
    getThumb() = 보이는 너비), 범위 0 .. getMaximum()-getThumb(), 위치가 같으면(끝) 아무것도 안 함.
  - TreeScroll (새 클래스, SWT 내부 API, 32bit 시그니처): hwnd = Scrollable.scrolledHandle() (리플렉션, Method 캐시),
    bar.setSelection(x) 후 OS.SendMessage(hwnd, WM_HSCROLL, MAKEWPARAM(SB_THUMBPOSITION, x), 0).
    (나) SWT 처리기가 nTrackPos(= 방금 넣은 위치, 끌기 중이 아니면 nPos 와 같음)를 읽고 setScrollWidth 로 이동,
    (가) 네이티브가 wParam 위치로 이동. 둘 다 SWT 를 거쳐 ScrollBar.wmScrollChild -> SWT.Selection(detail NONE) = 스크롤 상자를
    놓을 때와 같음(TreeEditor/ControlEditor 가 따라 움직임).
  - 64bit SWT 면 scrolledHandle 결과가 Long -> ClassCastException (아무것도 바꾸기 전) -> trees=false, 트리만 원래 동작.
  - jar 4,589 bytes, class 4개 모두 major 49. MANIFEST 변경 없음(Require-Bundle org.eclipse.swt 로 internal.win32 보임, 다크 테마와 같음).
- 시험 (scripts\run-hscroll-tree-tests.ps1 -> run-editor-test.ps1 -WheelTrees, scripts\wheel-tree-test.ps1, analyze-hscroll-tree.ps1)
  - 시험 perspective TreeTestPerspective: [Package Explorer / Navigator] [Project Explorer / C/C++ Projects 또는 짧은 트리] [편집기 /
    열 4개 x 600px 트리]. 탐색기 폭 194px. 시험 프로젝트 testproj\hscroll-tree: 이름 164자 파일 60개(스크립트가 만듦), 첫 파일을
    열고 세 탐색기에서 선택(프로젝트 펼침). 짧은 트리(ShortTreeView) = 60줄 "row NN", 가로 스크롤바 없음.
  - wheel-tree-test.ps1 (32bit PowerShell): 트리 창에 WM_MOUSEWHEEL (Shift/Ctrl 은 wheel-test.ps1 처럼 그 UI 스레드에만),
    좌표 = 셋째 줄. 단계마다 가로 위치(scrolledHandle 의 SB_HORZ), 세로 위치(트리 창 SB_VERT), 줄의 실제 위치(Eclipse 프로세스 안에서
    TVM_GETITEMRECT -> 첫 줄 글자의 화면 x, VirtualAllocEx/ReadProcessMemory), 선택 줄(TVM_GETNEXTITEM TVGN_CARET) 비교.
    plugin 기대: Shift 단계 = 가로만 계산값, 줄이 같은 만큼 이동, 세로·선택 그대로. baseline 기대: 가로 그대로.
    Shift 없는 휠 = 세로로 움직이고 가로 그대로, Ctrl+Shift = 가로 그대로(세로·선택은 기록만).
  - 시험 플러그인(WheelTarget.startTrees): 트리별 가로 스크롤바 Selection 이벤트 수, 휠·클릭·키·선택 이벤트 로그(시간) ->
    analyze-hscroll-tree.ps1 이 선택 변화가 몇 번째 단계에서 났는지, 스크립트가 보내지 않는 클릭/키가 있었는지 보고.
- 결과 (Windows 11 26200, 휠 3줄, 줄 높이 18px, research\hscroll-tree-results.txt)
  | 경우 | 결과 |
  |---|---|
  | ht-prev (이전 jar 3,375 bytes + 다크) | 60/60 baseline: 5개 트리 모두 가로 0 그대로. 단계 3(첫 Shift + 휠 위)에서 Package/Project Explorer, 열 트리 선택이 02 로 바뀜 |
  | ht-after (새 jar + 다크) | 60/60: 한 칸 54px, 끝 0 / 792(탐색기) / 917(열 트리), 1/3칸 x6 = 108, 줄이 정확히 같은 만큼 이동, Shift 단계 선택 변화 0, 짧은 트리 안 움직임, 가로 스크롤바 Selection 이벤트 48/48/48/0/52 = 예상과 같음 |
  | ht-alone (새 jar만) | ht-after 와 같음 (darktheme 번들 없음) |
  | ht-off (새 jar, PLUGINS_NOT_ACTIVATED_ON_STARTUP) | 번들 STARTING, ht-prev 와 같음 |
  | ht-cdt (cdt-test, C 프로젝트) | 60/60: C/C++ Projects 는 (가) 방식(Windows 가 그림), Package/Project Explorer·Navigator·열 트리와 같은 결과 |
  - Shift 없는 휠: 모든 경우 세로 0 -> 3 -> 0, 가로 그대로. Ctrl+Shift + 휠 위(단계 11)에서는 새 jar 에서도 선택이 02 로 바뀜
    (플러그인이 건드리지 않는 조합, 위 Windows 동작). 펼친 항목 수 그대로, 클릭/키 이벤트 0, 워크스페이스 .log eclip 관련 0,
    쉬는 CPU 0~31 ms.
  - 화면: dist\screenshots\hscroll-tree-before/after/compare.png (8칸 후: 전 = 그대로, 후 = 432px, 열 트리는 머리글도 같이 이동)
  - 편집기 회귀 (새 jar, run-hscroll-tests.ps1): hs-java 12 PASS (hPixel 408, caret 그대로), hs-c 12 PASS, hs-off 12 PASS
    (번들 STARTING, hPixel 0), eclip 로그 0.
- 미확인: 실제 마우스 하드웨어 입력(메시지를 창에 직접 보냄), 64비트 Eclipse, Outline/Problems/Type Hierarchy 실물(같은 Tree 위젯),
  Windows 10 트리 컨트롤의 Shift + 휠 동작, 오른쪽에서 왼쪽 쓰기(RTL) 트리.


## 검정으로 남던 글씨: 상태 표시줄, 그룹 상자 제목, SQL 글 영역, 툴바 글자 (2026-11-13, 다크 테마 jar 갱신)
- 요청: (1) SQL 문장정보 화면의 쿼리가 검정 -> 다크에서 검은 글씨를 다 없애기, (2) 단위테스트 화면에서 폼을 감싸는 제목이
  검정, (3) 오른쪽 아래 Writable / Smart Insert / 433:1 이 검정. 검정으로 그리는 것은 모두 흰색 계열로.
  사용자는 워크스페이스 UI 캐시 때문일 수도 있다고 봤음 -> 플러그인이 놓친 것인지 확인.
- 기준 jar: 그때 배포돼 있던 61,970 bytes (SHA-1 904181A0..., 표 칸 작업) -> research\prev-text\ 에 보관.
  (이 세션 앞부분 요약은 53,396 jar 기준이었지만, 그 뒤 Compare(53,792)·표 칸(61,970)·트리 가로 스크롤 작업이 있었음.)
- 원인 (소스 확인 + 프로브 research\probe-plugin\eclip\darktheme\TextProbe / ToolbarProbe / FixProbe)
  1. 상태 표시줄: org.eclipse.ui.texteditor.StatusLineContributionItem.updateMessageLabel() 이 setText 마다
     fLabel.setForeground(display.getSystemColor(SWT.COLOR_WIDGET_FOREGROUND)) = 검정. jface StatusLine.updateMessageLabel()
     (왼쪽 메시지)도 같음. 테마는 CLabel 을 Skin 때 한 번 칠함 -> 커서 이동/편집기 전환 뒤 검정. 앞선 시험에서는 커서를 안 움직여서 못 봄.
  2. 그룹 상자 제목: SWT 3.6 Group 은 BS_GROUPBOX 버튼, 제목은 테마가 DrawThemeText 로 그림(SWT 에 글자색 처리 없음, Group.java 확인).
     GetThemeColor(BP_GROUPBOX=4, TMT_TEXTCOLOR): Button 0,0,0 / DarkMode_Explorer 0,0,0 / DarkMode_CFD 0,0,0 /
     DarkMode_DarkTheme 255,255,255 (Windows 11 26200). DarkTheme 그룹 테두리 82,82,82. 고전(SetWindowTheme "","")은 SWT 글자색을
     쓰지만 테두리가 160 + 흰 선.
  3. SQL 글 영역: 소유자가 StyleRange(검정, 파랑 키워드) 또는 자기 배경 + 검정 글자색, 또는 LineStyleListener 로 색을 줌.
     ReadableColors 는 콘솔(PageBook 안 LineStyleListener)만 고쳤고, 편집기 구문 색을 지키려고 다른 글 영역은 안 건드렸음.
     실물 예: DTP SQL 편집기(.sql) = 식별자 0,0,0 / 키워드 127,0,85 / 문자열 0,0,255 / 주석 64,128,128.
  4. 툴바 버튼 글자(perspective 이름, 글자 있는 뷰 툴바): SWT 3.6 ToolBar 의 NM_CUSTOMDRAW 처리는 CDDS_PREERASE 뿐, 글자는 테마 검정.
     부모 창 NM_CUSTOMDRAW 에서 clrText 만 바꾸면 무시, SetTextColor 도 무시, clrText + TBCDRF_USECDCOLORS 는 적용(ToolbarProbe).
     단 USECDCOLORS 면 체크된 버튼(밝은 파랑 강조)의 글자도 밝아져 안 보임 -> 상태별로 다르게.
  -> 워크스페이스 캐시와 무관(세 가지 모두 매번 코드가 검정을 넣음). 워크스페이스 workbench.xml 에는 perspective 막대 폭 같은
     배치만 저장됨(PerspectiveSwitcher.saveState).
- 구현
  - DarkText (새, 끄기 -Declip.darktext=off)
    - CLabel: 자기 Paint 리스너보다 앞에 우리 리스너(리스너 제거 -> 우리 것 -> 원래 것 다시 추가, EventTable 순서 유지).
      그리기 직전 글자색이 어두운 바탕(상대 휘도 <= 0.18)에서 4.5:1 미만이면 readable 색으로 setForeground -> 같은 그리기에 반영.
      주인이 그라데이션·배경 이미지를 줬으면(gradientColors/backgroundImage 필드) 건드리지 않음.
    - StyledText: 같은 방식으로 앞에 Paint 리스너. 위젯 글자색 + 그릴 줄 범위의 StyleRange(getStyleRanges(start,len,true))를 보고
      3:1 미만이면 4.5:1 색 복사본으로 replaceStyleRanges 한 번(안쪽 객체는 안 건드림, 렌더러가 내부 StyleRange 를 그대로 돌려주는
      경우가 있어서 전부 clone). LineStyleListener 모드면 소유자 리스너 뒤에 우리 리스너(e.styles 복사본), redrawRange 로 줄 캐시 버림.
      콘솔(PageBook)은 ReadableColors 담당 그대로(readablecolors=off 면 그대로 둠).
      기준 3:1: 테마 구문 색 최저가 주석 회색 128 = 3.58, 필드 보라 152,118,170 = 3.71 -> 테마 색은 안 바뀜.
    - 네이티브 Label / Text / Combo / Spinner / List: 그린 뒤(Paint 리스너) 4.5:1 미만이면 setForeground -> 바로 다음 그리기에 반영.
      (Combo.setForegroundPixel·Spinner.setForegroundPixel 은 자기 창도 InvalidateRect 하므로 글자칸만 바뀌어도 Paint 가 옴, 소스 확인)
    - ToolBar: 글자 있는 항목이 있으면 WindowHooks.toolBarText (없으면 Paint 때 다시 확인, perspective 막대 대비).
    - 되돌리기 싸움 방지: 컨트롤마다 2초에 400번 넘게 고치면 그 컨트롤은 포기(스크롤은 화면 갱신당 1번, 2초 120번 정도).
  - WindowHooks.toolBarText: 툴바의 부모 창 서브클래스, NM_CUSTOMDRAW: 원래 처리 뒤 CDDS_PREPAINT 에 CDRF_NOTIFYITEMDRAW,
    CDDS_ITEMPREPAINT 에서 uItemState 에 SELECTED/GRAYED/DISABLED/CHECKED/HOT/MARKED/INDETERMINATE 가 없으면
    NMTBCUSTOMDRAW.clrText(32bit 오프셋 60) = 220 + TBCDRF_USECDCOLORS. 툴바 바탕이 밝으면 안 함. 툴바 Dispose 때 목록에서 뺌.
  - DarkInputs.applyGroup: GetThemeColor 로 BP_GROUPBOX 글자가 밝은 스타일(DarkMode_DarkTheme, 없으면 Explorer, 그것도 없으면 고전).
    그룹 Paint 마다 바탕 밝기 확인: 주인이 흰색으로 칠하면 SetWindowTheme(null,null)로 원래 스타일(검정 제목), 다시 어두우면 다크.
  - ReadableColors.readable(fg, bg, normal, trigger) 추가(바꾸는 기준만 다르고 목표는 항상 4.5:1), isConsole(StyledText).
  - DarkThemeStartup: colorize 의 StyledText / Label·CLabel·Group / ToolBar / List 가지와 darkenInput(Text·Combo·Spinner)에서
    DarkText 설치, darktext 만 켜져도 DarkInputs·WindowHooks 생성.
- 시험 (scripts\run-text-tests.ps1, 측정 scripts\analyze-text.ps1 -> research\text-pixels.txt, 비교 diff-widgets.ps1)
  - 시험 전용 BlackTextTestView / TextTestPerspective (plugin-verify): "SQL 문장정보" 그룹(글 영역 3개: StyleRange 검정·파랑·
    진한 빨강 / 자기 배경 43 + 검정 / LineStyleListener, 읽기 전용 Text, Label), "단위테스트 입력값"·"결과" 그룹(입력칸, 읽기 전용 콤보,
    편집 콤보·List(소유자가 검정으로 다시 칠함), 체크박스, 버튼, 글자 바꿀 때마다 COLOR_WIDGET_FOREGROUND 를 넣는 CLabel, 글자 있는
    툴바), 흰색으로 칠하는 그룹. 소유자가 뷰를 만든 뒤 3초·9초에 글자·색을 다시 넣음(테마가 칠한 뒤).
  - OpenFileStartup: -Declip.extraperspectives (Java, Debug 먼저 열기), -Declip.caretline=200 (200 줄, 9초 뒤 Other.java 를 같은
    자바 편집기로 열고 12초 뒤 Long.java 로 돌아와 201 줄 -> 상태 칸 setText), -Declip.perspectivebarwidth=700 (CBanner.setRightWidth,
    좁으면 이름 없는 버튼만 보임).
    TreeColorDump: CLABEL / GROUP(제목 크기) / TOOLBAR(부모 창 프로시저, 표시) / TOOLITEM 줄.
  - sq-*: DTP SQL 편집기로 testproj\sample.sql. 이 시험 복사본(JDK 21 + Equinox 3.6)에서는 java.sql 이 번들에 안 보여
    SQLScrapbookEditor 가 NoClassDefFoundError: java/sql/SQLException -> 시험에만 -Dosgi.parentClassloader=ext.
  - 시험 도구 주의: 터미널이 "exited" 로 보여도 체인의 다음 스크립트(run-text-regression)가 이미 떠 있어서 다음 배치와 겹침 ->
    서로 시험 Eclipse 를 죽여 colours 누락. stop-harness.ps1 이 run-*-tests / run-*-regression / final-*-batch 도 멈추게 고침
    (자기를 부른 부모 체인은 남김).
- 결과 (최종 jar 74,360 bytes, Windows 11 26200, xsql-test, 기준 jar 61,970 대비, research\text-pixels.txt)
  - 검정 픽셀(세 채널 < 30) bt-prev -> bt-after: 상태 표시줄 Writable 92 / Smart Insert 131 / "201 : 1" 34 -> 0 (220, 10.33),
    그룹 제목 "SQL 문장정보" 149 / "단위테스트 입력값" 170 / "결과" 63 -> 0 (255, 14.16, 테두리 220 -> 82),
    글 영역 3개 879 / 1,318 / 879 -> 0 (식별자 220 10.33, 파랑 키워드 0,0,255 1.65 -> 133,133,255 4.58),
    읽기 전용 Text 732 -> 0 (56 위 220, 8.55), Label 223 -> 0, 편집 Combo 58 -> 0 (8.55), List 501 -> 0 (10.33),
    상태 흉내 CLabel 257 -> 0, 시험 툴바 "실행" 61 / "Debug" 83 -> 0, perspective 막대 "Debug" 83 / "Java" 37 -> 0 (220).
    그대로(의도): 선택된 툴바 버튼 "결과 고정" 204,232,255 위 검정 16.55, 사용 불가 "닫기" 160 (5.41), 흰 바탕 그룹 검정 21.
  - bt-off(-Declip.darktext=off) = bt-prev: 창 전체 0 px (diff-widgets).
  - DTP SQL 편집기(sq-prev -> sq-after, research\sample-box.txt): 식별자 0,0,0 1.48 -> 220 10.33, 키워드 127,0,85 1.37 ->
    255,66,192 4.58, 문자열 0,0,255 1.65 -> 133,133,255 4.58, 주석 64,128,128 3.11 그대로, "Connection profile" 그룹 제목 검정 -> 255,
    상태 표시줄 메시지 "Database type: ..." 검정 -> 220. 창 전체 차이는 그 셋뿐.
  - bt-life: 시험 뷰 닫았다 다시 열기(다시 만든 뷰도 소유자가 검정을 넣은 뒤 밝게 그려짐), 75초에 워크벤치 정상 종료,
    40초 안에 프로세스 끝, JVM 크래시 0, .log 85줄 / 26 항목(이전 jar 와 같은 WTP NLS 경고), eclip 0.
  - 쉬는 CPU 5초: bt-after 31 ms, bt-off 62 ms, bt-prev 16 ms, bt-life 0 ms, sq-after 16 ms.
  - 회귀: RESULT_NOTES_REGRESSION
  - 관찰(이번 범위 밖): SWT.BORDER 인 List 의 테두리는 이전 jar 부터 흰 선(Windows 가 그림, DarkLists 프레임 처리 대상 아님).


## IntelliJ 다크 색 (2026-11-20, 다크 테마 jar 갱신)
- 요청: 첨부한 IntelliJ Dark.ectheme(JetBrains intellij-community 536da82, New UI 다크)과 잘 어울리게, IntelliJ처럼.
  배경까지 바꾸고, 편집기와 뷰를 IntelliJ처럼 두 톤으로.
- 빌드 환경을 새로 받음(이 PC에 자바/SDK 없음): Liberica JDK 21.0.4+9 i586 zip (SHA-1 a240a778..., BellSoft API 와 일치),
  eclipse-SDK-3.6.2-win32.zip (SHA-1 179bd80a..., archive.eclipse.org 의 .sha1 과 일치), ecj-3.33.0.jar (SHA-1 4041d27f...,
  Maven Central .sha1 과 일치). 바꾸기 전 소스를 다시 빌드한 클래스 39개가 배포 jar 와 바이트 단위로 같음(재현 가능 확인).
- 설계
  - 색을 Palette.java 한 곳으로: 편집기·콘솔·입력창 #1E1F22(EDITOR), 뷰·패널·탭 줄·팝업 #2B2D30(PANEL), 회색 단계 #393B40 /
    #43454A / #4E5157 / #5A5D63, 글자 #DFE1E5, 편집기 글자 #BCBEC4, 구문 색. plugin.xml 과 eclip-dark.epf 는 같은 값을 글로 가짐.
  - 이전 값과 거의 그대로 대응: HEAD_TOP 60,63,65 -> #393B40, HOVER 66,70,74 -> #43454A, TITLE_BORDER 85,90,96 -> #5A5D63 등.
  - 입력창은 IntelliJ처럼 패널보다 어두운 #1E1F22(이전: 패널보다 밝은 56). 안내 문구 #868A91 (입력창 위 4.7:1).
  - 주인이 색을 안 정한 StyledText 는 패널색 대신 편집기색. 편집기 눈금자(AnnotationRulerColumn, VerticalRuler,
    OverviewRuler)는 fCanvas.getBackground() 로 칠하므로(3.6.1 소스) 두 톤이 되면 거터가 패널색으로 갈라짐 ->
    SourceViewer/CompositeRuler 의 RulerLayout 안(3단계까지)의 Composite 는 그 StyledText 의 배경을 씀. 텍스트가 밝으면
    (System Default) 눈금자도 건드리지 않음(이전에는 43 으로 칠했음). SourceViewer 의 1px 간격도 같은 색.
  - 적용 단계 5 (APPLIED_VERSION 5): 단계 1~4 의 표에 "이전 버전이 쓴 값" 열을 두고, 아직 그 값인 것만 새 색으로 바꿈
    (직접 바꾼 색, Color Theme 플러그인 색은 유지). Java 편집기 모양(키워드 굵게 끔, Javadoc·TODO 기울임, 메서드 선언·숫자
    시맨틱 하이라이트 켬)은 워크스페이스에 값이 없을 때만 씀.
- 발견: JDT 3.6.2 시맨틱 하이라이트 기본값(SemanticHighlightings 소스): staticMethodInvocation(켜짐, 0,0,0 기울임),
  deprecatedMember(켜짐, 0,0,0 취소선), annotation(켜짐, 100,100,100). 색은 테마 id "org.eclipse.jdt.ui." + key + "Highlighting"
  에서 읽음. 이전 plugin.xml 은 field/staticField/number 만 지정 -> static 메서드 호출과 deprecated 멤버가 어두운 편집기에서
  검정으로 거의 안 보였음. 이제 21개 시맨틱 하이라이트 모두 색 지정.
- 시험 도구: run-editor-test.ps1 -JavaProject (프로젝트 폴더를 소스·출력으로 쓰는 .classpath, JRE 라이브러리 없음: JDT 3.6 은
  Java 21 의 클래스를 못 읽으므로 java.lang 은 안 풀리지만 파일 안의 필드·메서드·타입 바인딩은 풀림), OpenFileStartup
  -Declip.javaproject, 시험 파일 testproj\IntelliJColors.java. 시험 복사본 cdt-test\eclipse 는 SDK 를 복사하고 eclipse.ini 에
  -vm(JDK 21 32bit), -Dosgi.java.profile, --add-opens 를 넣음(--launcher.XXMaxPermSize 제거).
- 발견 2: JDT 3.6 은 테마가 바뀌면 JavaUIPreferenceInitializer.setThemeBasedPreferences 로 구문 색(키워드, 문자열, 주석,
  Javadoc 등)만 다시 읽고, 시맨틱 하이라이트 색은 JDT UI 가 시작할 때 한 번(SemanticHighlightings.initDefaults ->
  findRGB(현재 테마)) 정함. 새 워크스페이스 첫 실행은 JDT 가 기본 테마로 먼저 시작하므로 그 세션 내내 필드가 0,0,192
  (DarkText 가 121,121,255 로 밝혀 그림), static 호출이 검정 -> 다음 실행부터 맞음(이전 jar 도 같았음).
  수정: watchTheme - 테마가 바뀔 때 JDT UI 번들이 ACTIVE 면 DefaultScope 의 semanticHighlighting.<key>.color 21개를
  현재 테마 레지스트리 값으로 다시 채움(저장 안 됨, 사용자 값 우선, 기본 테마로 돌리면 JDT 원래 색). ScopedPreferenceStore 는
  Instance 노드만 듣기 때문에 이미 열린 편집기에는 반영되지 않고 그 뒤에 여는 편집기부터 적용(새 워크스페이스는 열린 편집기 없음).
  JDT 가 아직 시작 전이면 아무것도 안 함(DefaultScope 를 건드리면 JDT 초기화가 끌려 나와 시작이 느려지므로).
- DarkText 의 글 영역 기준(명암비 3.0 미만만 보정)에 IntelliJ 색은 걸리지 않음: 가장 낮은 주석 #7A7E85 가 편집기 위 4.0:1,
  현재 줄 위 3.6:1, Javadoc #5F826B 3.8:1 -> 원래 색 그대로 그려짐(픽셀 확인).
- 결과 (최종 jar 81,023 bytes, 클래스 42개 모두 major 49, Windows 11 26200, cdt-test = SDK 3.6.2 복사본, JDK 21 32bit)
  - 창 전체 픽셀(1024x768, Java 원근, research\shot-ij-*.png): 이전 jar 43,43,43 73.9% -> 새 jar 0 px,
    #2B2D30 47.7%(뷰·패널·탭 줄), #1E1F22 26.2%(편집기), 현재 줄 #26282E 1.0%. 업그레이드(이전 jar 워크스페이스 재사용)도 같음.
  - 편집기 가운데 줄: 범위 표시 막대 뒤 마커 줄부터 본문까지 30,31,34, 오른쪽 개요 줄도 30,31,34 (거터가 패널색으로 갈라지지 않음).
  - 환경설정: 새 워크스페이스 appliedVersion=5, 편집기 30,31,34 / 188,190,196 / 선택 33,66,131, 강조 띠 새 값, JDT 스타일 8개 기록.
    업그레이드: 43,43,43 등 이전 값이 모두 새 값으로 바뀜.
  - 구문 색(최대화 편집기, IntelliJColors.java 를 sum() 까지 스크롤, research\shot-ij4-*.png, 정확히 같은 색 픽셀):
    새 jar 첫 실행 = 업그레이드: 키워드 889, 필드 427, 메서드 선언 174, static 호출 25, 숫자 69, 어노테이션 64, Javadoc 942,
    TODO 20, 문자열 26, 이전 색 0, 검정 0. deprecated oldTotal 취소선. 이전 jar 첫 실행: 필드 121,121,255(JDT 0,0,192 를 DarkText 가 밝힘).
  - 폼 편집기(PDE plugin.xml, ijf-*): 바탕 패널색, 섹션 제목 줄 #393B40, 입력칸 #1E1F22(패널보다 어두움), 글자 읽힘.
  - 모든 장면 workspace .log 에 eclip 0건, 쉬는 CPU 5초 0~31 ms.
  - README 스크린샷 after-editor.png 를 새 색으로 바꿈(before-white.png 는 그대로).
  - 시험 못 한 것: CDT(C/C++)와 WTP XML 편집기(이 SDK 에 없음, 색 값은 표/epf 일치만 확인), Windows 10, 64bit Eclipse, 실제 사용 설치본.

## C/C++ 편집기를 IntelliJ(CLion) 모양으로 (2026-11-20, 다크 테마 jar 갱신)
- 증상(사용자, C++ 사용): IntelliJ 색으로 바꾼 뒤 C++ 구문 색이 어색함. Java 편집기는 IntelliJ 글꼴 모양(굵기·기울임)까지
  맞췄지만 CDT 는 색만 바꾸고 CDT 기본 모양이 남아 있었음.
- 시험 환경: cdt-test\eclipse 에 CDT 7.0.2(cdt-master-7.0.2.zip, archive.eclipse.org, 57,424,398 bytes,
  MD5 01A34887D24BDED98769F44FCCC51282, 공개 .md5 파일은 없음)의 번들 56개를 dropins\cdt\plugins 로(소스·시험 번들 제외).
  CDT UI 5.2.2 / core 5.2.1 소스를 research\src 에 풀어 기본값을 읽음.
- 발견 (CDT 7.0.2 PreferenceConstants.initializeDefaultValues, SemanticHighlightings):
  - 굵게: 키워드(c_keyword), 기본 자료형(c_type), #include 등 지시어(pp_directive), TODO(c_comment_task_tag),
    asm_label/asm_directive, 시맨틱 methodDeclaration·functionDeclaration·templateParameter·externalSDK(모두 켜짐),
    function·problem(꺼짐). IntelliJ 에는 굵은 글씨가 없음.
  - 켜짐: staticField, field, methodDeclaration, staticMethod, functionDeclaration, templateParameter, class, typedef,
    enumerator, externalSDK. 꺼짐: globalVariable, macroSubstitution, macroDefinition, function, method, 지역 변수, 매개변수,
    enum, namespace, label, problem, overloadedOperator. CLion 은 전역 변수와 매크로에 색이 있음.
  - externalSDK("External SDK calls") = 워크스페이스 밖 헤더에 선언된 함수(IFunction, 멤버 함수 포함: printf, STL 의
    push_back 등) 호출, 기본 100,40,128 굵게. 이전 jar 는 색만 180,140,220 으로 바꿔서 굵은 연보라 = 필드색 #C77DBB 와 비슷.
    우선순위가 3번째(매크로·problem 다음)라 SDK 클래스의 static 멤버 함수 호출 색도 가림. CLion 에는 이런 구분이 없음.
  - CEditorPreferencePage: matchingBracketsColor 170,170,170. DoxygenHelper: ...doctools.doxygen.multi/single 63,95,191,
    recognizedTag 127,159,191 (문서 도구가 Doxygen 일 때만 쓰임, 기본 문서 도구는 없음 -> /** */ 도 일반 주석색).
  - 소스 hover(c\hover\SourceViewerInformationControl): sourceHoverBackgroundColor.SystemDefault=true(기본)면 배경이
    SWT.COLOR_INFO_BACKGROUND(밝은 노랑)이고 그 위에 C 구문 색을 칠함 -> IntelliJ 의 밝은 구문 색이 거의 안 읽힘.
    DarkText 는 밝은 바탕의 글자는 건드리지 않음.
- 수정: 적용 단계 6 (APPLIED_VERSION 6), CDT_STYLES 를 워크스페이스에 값이 없을 때만 씀(putUnset, JDT_STYLES 와 같은 방식).
  - 굵게 끔: c_keyword, c_type, pp_directive, asm_directive, asm_label, c_comment_task_tag(기울임 켬), 시맨틱
    methodDeclaration, functionDeclaration, function, templateParameter, externalSDK.
  - externalSDK 끔, globalVariable·macroDefinition·macroSubstitution 켬. 색은 단계 3 표 그대로(전역 #C77DBB 기울임,
    매크로 #B3AE60, externalSDK 는 다시 켤 때를 위해 180,140,220 유지).
  - matchingBracketsColor 111,115,122(Java 와 같음), sourceHoverBackgroundColor 43,45,48 + .SystemDefault=false
    (IntelliJ 팝업색 #2B2D30. 팝업 안의 INFO_FOREGROUND 검정 글자는 어두운 바탕이 되면 DarkText 가 밝힘).
  - Doxygen 색 #5F826B 기울임 / 태그 #67A37C. 문서 도구 자체는 고르지 않음(Doxygen 은 /** Enter 때 주석 틀을 넣는 편집
    동작도 켜므로).
  - Palette 에 DOC, DOC_TAG, MATCHING_BRACKET. eclip-dark.epf 에 같은 키 24개(표와 대조해 불일치 0).
- 시험 도구: testproj\cpp\IntelliJColors.cpp(+ config.h), testproj\cpp-sdk\sdk_io.h(시험 때 xsql-test\sdk 로 복사해 모든
  프로젝트 밖에 둠: SDK 헤더 흉내). run-editor-test.ps1 -Project -ProjectFrom testproj\cpp -ExtraVm "-Declip.cproject=<proj>".
  OpenFileStartup: cproject 의 C++ 파일은 cnature+ccnature, -Declip.cdthover=<초>(CDT hover 컨트롤을 hover 관리자 없이
  직접 띄움: 시험 창이 활성 창이 아니면 F2/마우스 hover 는 바로 닫힘), -Declip.cdthoverlog=<파일>.
- 결과 (최종 jar 81,698 bytes, SHA-1 356879E47BF6A455DF982514CF431EF542B279B0, 클래스 42개 major 49):
  - 편집기(최대화, 1800x800 영역, 정확히 같은 색 픽셀, research\shot-cpp-*.png) 이전 jar(v5) -> 새 jar:
    키워드·자료형 1162 -> 989(굵기 빠짐), 함수·메서드 선언 153 -> 117(굵기 빠짐), TODO 24 -> 20(기울임),
    지시어·매크로 278 -> 462, 필드·전역 435 -> 579(전역 변수 g_total 기울인 보라), 기본 글자 1380 -> 1022.
    static 호출 20, 템플릿 인자 64, 문자열 224, 숫자 47, 주석 772 는 같음. 검정 0, 이전 SDK 보라 0.
  - 매크로 이름: #define 줄의 MAX_ITEMS 61 px, SQUARE 46 px, 코드 안의 사용처도 같은 수가 모두 #B3AE60 (이전 jar 0 px).
  - 새 워크스페이스 = v5 워크스페이스 업그레이드(cpp-upgrade, cpp-final-up): 색별 픽셀 수 완전히 같음, appliedVersion=6,
    CDT_STYLES 키 모두 기록.
  - hover 팝업(-Declip.cdthover, research\popup-cpp-hover*.png; run-editor-test 의 스크린샷은 주 창만 PrintWindow 하므로
    팝업 창은 따로 PrintWindow): 이전 jar 는 밝은 노랑 바탕에 기본 글자 #BCBEC4 라 코드가 거의 안 보임. 새 jar 는 바탕
    43,45,48, 기본 글자·괄호 188,190,196, 키워드 굵기 없음, TODO 기울임. 아래 "Press 'F2' for focus" 는 CDT 가 정한
    105,105,105(2.5:1, 힌트 글자라 그대로 둠).
  - workspace .log 에 eclip 0건, 쉬는 CPU 5초 0~16 ms.
  - 시험 못 한 것: External SDK 호출의 화면(이 시험 환경은 툴체인·인덱스 설정이 없어 프로젝트 밖 헤더의 함수가
    인덱스 바인딩으로 잡히지 않음 -> 이전 jar 에서도 연보라 0 px, 설정값 enabled=false 만 확인), 실제 사용 설치본,
    Windows 10, 64bit Eclipse.


## Javadoc·함수 호버 팝업 배경색 다크 처리 (2026-11-26)

### 문제
함수 이름에 마우스를 올리면 뜨는 호버 팝업(Javadoc, CDT 소스 뷰 등)이
노란색(크림색) 배경에 흰 계열 글자로 나타나 가독성이 나쁨.

### 원인
Eclipse의 모든 호버 팝업 HTML은 `org.eclipse.jface.internal.text.html.HTMLPrinter`가 생성한다.
이 클래스는 배경색(`BG_COLOR_RGB`)과 글자색(`FG_COLOR_RGB`)의 기본값을
`SWT.COLOR_INFO_BACKGROUND`(시스템 툴팁 배경, Windows = 노란색/크림색)와
`SWT.COLOR_INFO_FOREGROUND`(검정)에서 읽어온다.
`JavadocHover.getStyleSheet()`가 `insertPageProlog(buffer, 0, styleSheet)` 를 호출할 때
fg/bg를 null로 전달하므로 이 기본값이 그대로 사용됨.

JDT에는 hover 배경색을 지정하는 preference 키가 없어서 `plugin.xml`이나
워크스페이스 preference로는 수정 불가. CDT의 `sourceHoverBackgroundColor`는
CDT 자체 hover에만 적용되고, Javadoc hover는 별개 경로를 사용.

### 수정 (`DarkThemeStartup.patchHtmlPrinter`)
`installSkinning` 완료 후 `patchHtmlPrinter(display, Palette.PANEL, Palette.TEXT)` 를 한 번 호출.
리플렉션으로 `HTMLPrinter.BG_COLOR_RGB` = `Palette.PANEL` (#2B2D30),
`HTMLPrinter.FG_COLOR_RGB` = `Palette.TEXT` (#DFE1E5) 로 교체.

추가로 `HTMLPrinter`는 `SWT.Settings` 이벤트(Windows 디스플레이 설정 변경 시)에서
`cacheColors()`를 호출해 시스템 색으로 덮어쓰는 리스너를 갖고 있음.
그 리스너 뒤에 우리 `SWT.Settings` 리스너를 추가해 다시 덮어씀(등록 순서 보장).

```
결과:
  호버 팝업 배경: 노란색 -> #2B2D30 (패널 색)
  호버 팝업 글자: 검정 -> #DFE1E5 (패널 텍스트)
```

적용 범위: Javadoc hover, CDT hover, WTP XML hover 등
`HTMLPrinter.insertPageProlog`를 경유하는 모든 팝업.
실패 시 (클래스 없음, 필드명 변경 등) `try/catch`로 조용히 무시.

### 변경 파일
- `plugin/src/eclip/darktheme/DarkThemeStartup.java`: `patchHtmlPrinter()` 추가
- `dist/eclip.darktheme_1.0.0.jar`: 82,728 bytes (이전 81,698 bytes)


## Ctrl+휠 세로 빠른 스크롤 + 탐색기 가로 스크롤 추가 (2026-11-26)

### 변경 내용
`eclip.hscroll` 플러그인 (`ShiftWheelScroller`, `TreeScroll`) 기능 추가.

| 조합 | 이전 | 이후 |
|---|---|---|
| Shift+휠 | 에디터 가로 스크롤만 | 에디터 + 모든 Tree(Navigator·nexcore 등) 가로 스크롤 |
| Ctrl+휠 | 없음(Eclipse 기본) | 에디터 + 모든 Tree 세로 빠른 스크롤 |

**Ctrl+휠 이동량**
- 에디터: Windows 기본(3줄) + `FAST_EXTRA_TEXT(12)` = 15줄/notch
- 탐색기(Tree): Windows 기본(3행) + `FAST_EXTRA_TREE(37)` = 40행/notch

**Tree 세로 스크롤 구현**
기존 `TreeScroll.scrollTo()`(가로, `WM_HSCROLL`)와 같은 방식으로
`TreeScroll.scrollVTo()`(세로, `WM_VSCROLL SB_THUMBPOSITION`) 추가.
`bar.setSelection()` + `notifyListeners(SWT.Selection)` 만으로는 SWT Tree가
실제 행을 다시 그리지 않는 문제를 `SendMessage(WM_VSCROLL)` 로 해결.

**트리 Shift+휠 가로 스크롤**
`scrollH(Tree, Event)` 추가. Shift+휠업이 트리 행을 선택하는 Windows 버그를
막기 위해 가로 스크롤바 유무와 무관하게 `doit=false`.

### 변경 파일
- `plugin-hscroll/src/eclip/hscroll/ShiftWheelScroller.java`
- `plugin-hscroll/src/eclip/hscroll/TreeScroll.java`
- `dist/eclip.hscroll_1.0.0.jar`: 5,086 bytes
- `dist/README-가로스크롤.md`, `README.md`: 기능 설명 갱신

## 함수 설명 팝업 가독성 (2026-11-27, 다크 테마 jar 갱신)
- 증상(사용자): 함수 설명이 흰 바탕에 밝은 글씨로 나와 읽기 어려움.
- 원인: 편집기 팝업(hover)은 주 창이 아닌 별도 Shell 이라 플러그인이 칠하지 않음. CDT 소스 팝업(함수 위 설명 주석 + 선언,
  CSourceHover -> SourceViewerInformationControl)은 sourceHoverBackgroundColor 가 System Default 면 Windows 툴팁 색(255,255,225)
  위에 테마의 밝은 구문 색을 칠함(v5 jar, 또는 설정이 사용자/Color Theme 플러그인 값으로 남은 경우). 매크로 전개 팝업
  (CMacroExpansionControl)은 코드 바탕은 설정을 따르지만 제목 "Macro Expansion"·상태줄은 늘 시스템 툴팁 색.
- 수정: DarkPopups (-Declip.darkpopups=off 로 끔). SWT.Skin 으로 주 창에 딸린 팝업(TOOL/ON_TOP Shell)의 StyledText 를 지켜보다가
  그리기 직전에 (가) 바탕이 밝고(휘도 > 0.5) 글자색이나 색 범위 중 3:1 미만이 있으면, (나) 글 영역은 어두운데 팝업 창이나 옆 라벨이
  밝으면, 팝업 전체(창, 패널, 제목·상태 라벨, 글 영역)를 #2B2D30, 글자 밝게(상태 글자는 #868A91). 밝은 바탕에서 읽히는 팝업은 그대로.
- 시험 도구: OpenFileStartup -Declip.realhover=<글>|<글>(^ 로 위치), 편집기의 실제 hover(BestMatchHover)를 골라 정보와 그 팝업
  컨트롤을 띄움(hover 관리자 없이, 창이 비활성이어도 유지). 시험 파일 testproj\cpp-hover\Describe.cpp(설명 주석 있는 함수, static
  멤버, 함수형 매크로, SDK 함수).
- 결과 (jar 87265 bytes, SHA-1 2670AD16371472DF9A28CBAD3DF2AC290C1EFD65): 함수 add(설명 주석 포함), Counter::create, CLAMP 매크로 팝업 모두 바탕 #2B2D30.
  소스 팝업 설정을 System Default(밝은 노랑)로 되돌린 워크스페이스에서도 같음. 이전 jar: 매크로 팝업 제목·상태줄 노랑.
  workspace .log eclip 0건. 남은 것: 상태줄 위 1px 구분선은 Windows 가 그려 밝게 남음. 시험 못 한 것: 실제 사용 설치본.

## IntelliJ 테마와 어긋난 부분 맞춤 (2026-11-30, 다크 테마 jar 갱신)
- 대조: IntelliJ Dark.ectheme 값과 plugin.xml / epf / Palette. 구문 색·편집기·강조 띠는 일치. 다른 곳 5가지를 맞춤.
  1. 편집기·뷰 탭: 활성 탭 30,31,34(편집기 바탕), 비활성·포커스 없는 탭 43,45,48(패널), 그라데이션 없음.
  2. 트리·표 선택 줄: DarkSelection (-Declip.darkselection=off). EraseItem 에서 선택 칸을 #2E436E(포커스) / #393B40(포커스 없음)로
     칠하고 SELECTED·BACKGROUND·HOT 비트를 지움. 이미 owner-draw 인 트리·표(Package/Project Explorer, Outline 등)만,
     네이티브 트리는 EraseItem 을 붙이면 SWT 가 항목을 직접 그려 아이콘·글자가 움직이므로 그대로(나중에 owner-draw 가 되면 Paint 에서 확인).
     팝업의 표(content assist 목록)는 항상 적용.
  3. 경계선·제목 줄: Palette.SEPARATOR / SURFACE_RAISED = #1E1F22 (ectheme border / surfaceRaised). 폼 머리 그라데이션 시작,
     키라인, 섹션 제목 줄과 테두리, 표 격자선(GRID).
  4. 비교 색: OUTGOING 107,155,250(강조 파랑), INCOMING 106,171,115(문자열 초록), CONFLICTING 247,84,100(오류 빨강).
  5. 편집기 선택 글자색: 적용 단계 7, AbstractTextEditor.Color.SelectionForeground=188,190,196 + SystemDefault=false (값 없을 때만).
- 결과 (jar 90337 bytes, SHA-1 8651CF2787C5241CF2BDBFE8BAAC0233237B2E70, 시험 cdt-test, Java 프로젝트 ui-before/after, 비교 cmp-before/after):
  - 탭: 이전 그라데이션 48,50,54 -> 43,45,48 평면. 시험 창이 비활성이라 "포커스 있는 활성 탭"(30,31,34)은 화면으로 확인 못 함.
  - 선택 줄: Package Explorer·Outline 의 선택 줄이 #393B40 띠로 보임(이전 56,57,59 의 옅은 네이티브 사각형).
  - 비교: 바뀐 줄 선·바뀐 단어 배경이 파랑 계열. 선택 글자색 설정 두 키 기록 확인. appliedVersion=7. .log eclip 0건, 쉬는 CPU 0 ms.
  - 시험 못 한 것: 포커스 있는 선택 줄·활성 탭 색(창 비활성), 폼 편집기의 새 제목 줄 톤, 네이티브 트리(Navigator)는 의도적으로 제외.

## 괄호 색 톤, 커서 블록 안내선, 헤더 없는 멤버·매크로 색 (2026-12-03, 편집기 플러그인)
- 배경: 회사 구조상 로컬에 헤더가 없는 경우가 대부분 -> CDT 인덱서가 구조체를 못 풀어 필드(#C77DBB)·매크로(#B3AE60) 시맨틱 색이
  안 나옴. 헤더를 로컬에 두는 방법은 불가.
- 괄호 색 (eclip.brackets): VS Code 색 #FFD700/#DA70D6/#179FFF 는 #1E1F22 대비 최대 12:1(키워드 6:1)이고 #DA70D6 은 필드 분홍
  #C77DBB 와 CIEDE2000 6.6(색상각 8° 차이). 대비 5.5~8:1, 채도 있는 후보 중 구문 색 13개 모두와 ΔE >= 14, 서로 >= 27 인 세 색으로:
  #E4A43C(호박, 최근접 매크로 16.9) / #B49CFC(청보라, 필드 16.1) / #94B2AC(회청록, 숫자 14.1). 밝은 편집기 색은 그대로.
- 커서 블록 안내선 (eclip.indentguides): 커서 줄의 가장 안쪽 안내선(블록을 여는 줄이면 다음 줄 블록, 혼자 있는 "{" 는 건너뜀)을
  위아래로 그 칸보다 깊은 줄까지 #4E5157(밝은 편집기 #AAAAAA). CaretListener + Modify(비동기)로 다시 계산, 바뀐 범위만 redraw.
- 경쟁 상태 수정 (brackets, indentguides): 밝기 판단을 편집기 설치 때 한 번 -> 그릴 때마다. 이전 jar 시험에서 다크 테마가 배경을
  바꾸기 전에 설치되면 밝은 편집기용 #DCDCDC 안내선이 어두운 바탕에 그려지는 것을 봄(같은 jar 로 다음 실행에서는 #393B40, 순서에 따라 다름).
- 새 플러그인 eclip.members (plugin-members): C/C++ 편집기의 text presentation 에 색을 합침(괄호 색과 같은 방식, 글꼴 모양 유지).
  - 문서 전체를 훑어 이름 목록을 만들고(편집 때 다시), 주석·문자열·문자·숫자(1.5e-3, .25, 0x1p+3)·#include/#pragma/#error 등 줄은 건너뜀.
  - `.`/`->` 바로 뒤 이름(앞이 `..` 가 아니고 뒤가 `(` 가 아님) = 필드 색. 대문자·숫자·밑줄 2글자 이상 = 매크로 색, 단 편집기가
    기본 글자색(위젯 전경색) 또는 색 없음으로 둔 곳만(CDT 가 아는 enum 값 등은 그대로).
  - 대문자 타입 제외: 뒤에 이름이 오면(`ORDER_REQ req`), 또는 `; { } ( ,`·static/const 등 뒤에서 `*` 다음 이름이나 `)` 가 오면
    (`(ORDER_REQ *req`, `(SESSION *)p`). #define/#undef/#ifdef/#ifndef 바로 뒤 이름은 항상 매크로. FILE·DWORD 등 고정 목록.
  - 색은 CDT 설정 semanticHighlighting.field.color / macroSubstitution.color, 없으면 어두운 #C77DBB·#B3AE60, 밝은 0,0,192·128,96,0.
  - 끄기 -Declip.members=off, 매크로만 -Declip.members.macros=off. 디버그 -Declip.members.debug=<파일>.
- 시험 (cdt-test, testproj\cpp-noheader\members.c: 없는 헤더 2개를 include, run-editor-test.ps1 -Project -ProjectFrom ... 
  -ExtraVm -Declip.cproject=<proj> -Reveal log_write, 이전 jar(HEAD) / 새 jar 두 번, 시험 뒤 dropins 의 편집기 jar 는 다시 뺌):
  - 이름 35개 = 필드 23 + 매크로 12, 대문자 타입 7개 제외(디버그 로그). 주석 속 p->x, 문자열 속 a.b->c 는 색 없음. p->func( 는 기본색.
  - 화면 픽셀: 커서 블록(log_write~continue) 안내선 #4E5157, 다른 안내선 #393B40. 괄호 새 색 확인. 스크린샷 dist\screenshots\member-colors.png.
  - .log: org.eclipse.cdt.scripting 시작 오류 1건은 이전 jar 실행에도 똑같이 있음(시험 복사본 문제), eclip 관련 0건.
  - jar: brackets 11706 bytes SHA-1 D20F9FC9879766F55A940BA88C2459FAFC1F4145, indentguides 9724 bytes
    C5450DB97FEA8EA1EB5AF169620B98B4DB198AE7, members 14820 bytes AC5E4DA62FFE75738A80530958891BAA23EBD700.
  - 한계: sizeof(ORDER_ITEM) 처럼 괄호 속 대문자 타입은 매크로 색, (MAX * n) 의 MAX 는 타입으로 보고 색 없음, this-> 없는 멤버는 색 없음.
  - 시험 못 한 것: 글자 입력 중 갱신(파일을 연 화면만 확인), 실제 사용 설치본, 회사 실제 코드.
- 수정 (같은 날, 사용자: "세번째 괄호가 너무 안 보임"): 회청록 #94B2AC 는 대비 7.2:1 이지만 채도(CIELAB C) 11 로 거의 회색이라
  기본 글자색 #BCBEC4 와 ΔE 14.2 -> 코드에 묻힘. 채도 40 이상, 분홍·자홍(285~345°) 제외, 구문 색과 ΔE >= 12, 호박·청보라와 >= 25 로
  다시 찾아 산호 #FF9B9B(0°, 채도 41, 대비 8.2:1, 최근접 오류 빨강 14.7, 필드 분홍 21.9, 기본 글자 24.6, 호박 30.8, 청보라 30.2).
  시험 cdt-test 스크린샷(shot-brackets-coral)에서 2단계 괄호가 산호색으로 구분됨을 눈으로 확인(ClearType 번짐 때문에 픽셀 값으로는 확인 못 함).
- 다시 수정 (사용자: 산호색도 거의 안 보임): 실제 스크린샷을 4배 확대해 보니 Courier New 10 의 괄호는 세로 획 1픽셀이고 ClearType 이
  하위 픽셀(R,G,B)에 나눠 그려서, 산호 #FF9B9B 괄호의 가장 밝은 픽셀이 #BC9B88 정도. 계산상 대비(8.2:1)는 굵은 획 기준이라 틀렸음.
  밝기의 대부분은 초록 하위 픽셀이 내므로 초록 성분이 강한 색이 얇은 획에서 덜 어두워짐. GDI ClearType 으로 후보를 그려 비교
  (research\bracket-colors-compare.png: 산호, 민트, 하늘, 라임, 초록 x 보통/굵게) -> 사용자가 민트 #A2FE9C, 굵게는 쓰지 않기로.
  민트: 대비 13.5:1, 채도 60, 최근접 TODO 초록 ΔE 19.3, 호박·청보라와 25 이상. 굵게(SWT.BOLD)는 시험만 하고 되돌림.
  시험: 기존 screenshot.ps1 이 제목에 Eclipse 가 든 첫 창(160x28 작은 창)을 찍는 일이 두 번 있어, 가장 큰 시험 창을 찍도록
  따로 찍음(1936x1048). 2단계 괄호(if (…) {, [i], (1.0 - rate))가 민트로 잘 보임을 확인.
