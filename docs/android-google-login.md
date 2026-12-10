# Android 앱 Google 로그인

## 왜 따로 하나
Google은 앱 안 웹 화면(웹뷰)에서 로그인 페이지를 막는다(`disallowed_useragent`).
그래서 Android 앱(1.4.0부터)은 휴대폰 기본 Google 로그인(Credential Manager, 계정 고르는 창)으로 ID 토큰을 받고,
웹 쪽 Firebase에 `signInWithCredential`로 넘긴다. 같은 Firebase 계정이라 웹 · Windows와 동기화가 그대로 이어진다.

- Android 코드: `desktop/src-tauri/gen/android/app/src/main/java/io/github/yh_yeop/meso_calcul/GoogleSignInPlugin.kt`
- 앱(Rust) 연결: `desktop/src-tauri/src/lib.rs` (`/google-login` 다리 주소, 웹 클라이언트 ID)
- 웹: `sync.js` (`MesoApp.googleLogin` 이 있으면 그걸로 로그인 · 탈퇴 재인증)

## 콘솔 설정 (한 번만, 사용자)
Google은 "이 패키지 이름 + 이 서명 키로 만든 앱"이 등록돼 있어야 기본 로그인 창에 계정을 띄워 준다.
등록이 없으면 앱에서 로그인을 눌렀을 때 계정 창이 안 뜨거나 "로그인 실패(개발자 오류 / 10)"가 난다.

1. https://console.firebase.google.com 에서 프로젝트 **meso-save** 를 연다.
2. 왼쪽 위 **⚙ (프로젝트 개요 옆)** → **프로젝트 설정** → **일반** 탭 → 맨 아래 **내 앱** → **앱 추가** → **Android** 아이콘.
3. 앱 등록 칸:
   - **Android 패키지 이름**: `io.github.yh_yeop.meso_calcul` (밑줄 · 점 그대로. 하이픈 아님)
   - **앱 닉네임**(선택): `메소노믹스 Android`
   - **디버그 서명 인증서 SHA-1**(선택이라고 나와도 꼭 넣기):
     `73:72:88:E6:BF:FF:1E:65:D3:82:79:24:0E:2B:B4:89:C7:54:DC:EB`
   - **앱 등록** 누름.
4. `google-services.json` 다운로드 단계 → 받지 않아도 됨 → **다음**. Firebase SDK 추가 단계 → **다음** → **콘솔로 이동**.
   (이 앱은 Firebase Android SDK를 쓰지 않고 웹 SDK를 쓰므로 그 파일이 필요 없다.)
5. 같은 화면 **내 앱**에 생긴 Android 앱 카드 → **디지털 지문 추가** → SHA-256도 넣기(선택, 권장):
   `B2:18:85:3F:2A:D8:94:C8:2F:D3:AE:A3:0A:C0:34:27:D4:6E:06:79:79:83:6C:59:5A:E3:4C:E2:F6:29:EB:74`
6. 확인 (바꿀 것 없음, 보기만):
   - Firebase **Authentication → 로그인 방법 → Google** 이 "사용 설정됨".
   - https://console.cloud.google.com/apis/credentials (프로젝트 meso-save) → **OAuth 2.0 클라이언트 ID** 에
     `Android client for io.github.yh_yeop.meso_calcul (auto created by Google Service)` 가 새로 생겼는지.
     웹 클라이언트 `137169704302-k4104go965o8pm7qa0uo8l11e4b201o9` 는 이미 있음(앱이 이 ID로 토큰을 받는다).
   - 같은 곳 **OAuth 동의 화면** 게시 상태가 **프로덕션**인지(테스트면 등록한 테스트 사용자만 로그인됨). 웹 로그인이 남들도 되고 있으면 이미 프로덕션.

반영까지 몇 분 걸릴 수 있다. 그 뒤 휴대폰에서 1.4.0 앱 → 동기화 → Google 로그인.

## 서명 키를 바꾸면
SHA-1은 `~/.meso_calcul/` 의 Android 서명 키에서 나온 값이다(APK에서 `apksigner verify --print-certs` 로 확인).
키를 바꾸거나 Play 스토어(앱 서명 키가 Google 것으로 바뀜)로 배포하면 새 SHA-1을 4번처럼 **디지털 지문 추가**로 더해야 한다.

## 안 될 때
- "휴대폰에 Google 계정이 없음": 휴대폰 설정 → 계정에 Google 계정 추가.
- "개발자 오류(10)" · 계정 창이 바로 닫힘: 위 3 · 5의 패키지 이름 / SHA-1 오타, 또는 등록 직후라 아직 반영 전.
- 1.3.0 이하 앱: 로그인 버튼이 안내만 띄운다 → 1.4.0 이상으로 업데이트.
