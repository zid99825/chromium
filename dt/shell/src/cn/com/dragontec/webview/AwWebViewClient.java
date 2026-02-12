package cn.com.dragontec.webview;

import android.net.http.SslError;
import android.os.Message;
import android.view.KeyEvent;

import org.chromium.android_webview.AwContentsClient.AwWebResourceError;
import org.chromium.android_webview.AwContentsClientBridge;
import org.chromium.android_webview.AwHttpAuthHandler;
import org.chromium.android_webview.AwRenderProcessGoneDetail;
import org.chromium.android_webview.AwWebResourceRequest;
import org.chromium.android_webview.SafeBrowsingAction;
import org.chromium.android_webview.safe_browsing.AwSafeBrowsingResponse;
import org.chromium.base.Callback;
import org.chromium.components.embedder_support.util.WebResourceResponseInfo;

import java.security.Principal;

public class AwWebViewClient {
	public void doUpdateVisitedHistory(AwWebView view, String url, boolean isReload) {

	}

	public void onFormResubmission(AwWebView view, Message dontResend, Message resend) {
		dontResend.sendToTarget();
	}

	public void onLoadResource(AwWebView view, String url) {

	}

	public void onPageCommitVisible(AwWebView view, String url) {

	}

	public void onPageFinished(AwWebView view, String url) {

	}

	public void onPageStarted(AwWebView view, String url) {

	}

	public void onReceivedClientCertRequest(
			AwWebView view,
			AwContentsClientBridge.ClientCertificateRequestCallback callback,
			String[] keyTypes,
			Principal[] principals,
			String host,
			int port
	) {
		callback.proceed(null, null);
	}

	public void onReceivedError(AwWebView view, AwWebResourceRequest request, AwWebResourceError error) {

	}

	public void onReceivedHttpAuthRequest(
			AwWebView view,
			AwHttpAuthHandler handler,
			String host,
			String realm
	) {
		handler.cancel();
	}

	public void onReceivedHttpError(
			AwWebView view,
			AwWebResourceRequest request,
			WebResourceResponseInfo response
	) {
	}

	public void onReceivedLoginRequest(AwWebView view, String realm, String account, String args) {
	}

	public void onReceivedSslError(AwWebView view, Callback<Boolean> callback, SslError error) {
		callback.onResult(false);
	}

	public boolean onRenderProcessGone(AwWebView view, AwRenderProcessGoneDetail detail) {
		return false;
	}

	public void onSafeBrowsingHit(
			AwWebView view,
			AwWebResourceRequest request,
			int threatType,
			Callback<AwSafeBrowsingResponse> callback
	) {
		callback.onResult(new AwSafeBrowsingResponse(SafeBrowsingAction.SHOW_INTERSTITIAL, true));
	}

	public void onScaleChanged(AwWebView view, float oldScale, float newScale) {

	}

	public void onUnhandledKeyEvent(AwWebView view, KeyEvent event) {

	}

	public WebResourceResponseInfo shouldInterceptRequest(AwWebView view, AwWebResourceRequest request) {
		return null;
	}

	public boolean shouldOverrideKeyEvent(AwWebView view, KeyEvent event) {
		return false;
	}

	public boolean shouldOverrideUrlLoading(AwWebView view, AwWebResourceRequest request) {
		return false;
	}
}
