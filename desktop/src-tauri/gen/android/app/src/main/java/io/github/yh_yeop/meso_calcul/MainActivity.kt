package io.github.yh_yeop.meso_calcul

import android.net.Uri
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import org.json.JSONObject

class MainActivity : TauriActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
  }

  // 첫 페이지를 불러오기 전에 불린다 → 웹(store.js applyTheme)이 시작할 때 window.MesoNative 가 있다
  override fun onWebViewCreate(webView: WebView) {
    webView.addJavascriptInterface(MesoNative(this, webView), "MesoNative")
  }
}

/** 웹에서 부르는 네이티브 기능. JavascriptInterface 메서드는 WebView 의 백그라운드 스레드에서 불린다. */
private class MesoNative(private val activity: TauriActivity, private val webView: WebView) {
  /**
   * 상태 표시줄 · 내비게이션 바 아이콘 색을 앱 테마에 맞춘다.
   * enableEdgeToEdge() 는 시스템 다크 여부로만 정해서, 앱 테마를 시스템과 반대로 두면 아이콘이 안 보인다.
   * light=true 면 밝은 화면용(어두운 아이콘).
   */
  @JavascriptInterface
  fun setLightStatusBar(light: Boolean) {
    activity.runOnUiThread {
      val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
      controller.isAppearanceLightStatusBars = light
      controller.isAppearanceLightNavigationBars = light
    }
  }

  /**
   * Google 로그인 (1.4.0~). Google 이 웹뷰 안 로그인 페이지를 막으므로(disallowed_useragent)
   * 기본 계정 창(Credential Manager)으로 ID 토큰을 받아 웹에 돌려준다 → 웹이 Firebase signInWithCredential.
   * 결과는 window.__mesoNativeLogin({idToken} | {error}) 로 부른다. error: cancelled · no-account · 그 밖의 메시지.
   * 콘솔에 이 패키지 + 서명 SHA-1 로 Android 앱이 등록돼 있어야 한다 (docs/android-google-login.md).
   */
  @JavascriptInterface
  fun googleLogin() {
    activity.runOnUiThread {
      activity.lifecycleScope.launch {
        val result = JSONObject()
        try {
          val option = GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID).build()
          val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
          val credential = CredentialManager.create(activity).getCredential(activity, request).credential
          if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
          ) {
            result.put("idToken", GoogleIdTokenCredential.createFrom(credential.data).idToken)
          } else {
            result.put("error", "unexpected-credential")
          }
        } catch (e: GetCredentialCancellationException) {
          result.put("error", "cancelled")
        } catch (e: NoCredentialException) {
          result.put("error", "no-account")
        } catch (e: GetCredentialException) {
          result.put("error", (e.message ?: e.type))
        } catch (e: Exception) {
          result.put("error", e.toString())
        }
        deliver(result)
      }
    }
  }

  /** 토큰은 계산기 페이지에만 넘긴다 (앱 창엔 로그인 흐름 페이지도 뜰 수 있어서) */
  private fun deliver(result: JSONObject) {
    val url = webView.url?.let { Uri.parse(it) }
    val ours = url != null && url.scheme == "https" && url.host == "yh-yeop.github.io" &&
      (url.path ?: "").startsWith("/mesonomics")
    if (!ours) return
    webView.evaluateJavascript("window.__mesoNativeLogin&&window.__mesoNativeLogin($result)", null)
  }

  companion object {
    /** Firebase(meso-save) Google 로그인의 웹 클라이언트 ID — ID 토큰의 수신자(aud)가 되어 Firebase 가 받아 준다 */
    const val WEB_CLIENT_ID = "137169704302-k4104go965o8pm7qa0uo8l11e4b201o9.apps.googleusercontent.com"
  }
}
