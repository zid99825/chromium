package cn.com.dragontec.webview;

import android.graphics.Bitmap;
import android.view.View;

import org.chromium.android_webview.AwConsoleMessage;
import org.chromium.android_webview.AwContentsClient;
import org.chromium.android_webview.AwGeolocationPermissions;
import org.chromium.android_webview.JsPromptResultReceiver;
import org.chromium.android_webview.JsResultReceiver;
import org.chromium.android_webview.permission.AwPermissionRequest;
import org.chromium.base.Callback;

public class AwChromeClient {
	public Bitmap getDefaultVideoPoster(AwWebView view) {
		return null;
	}

	public View getVideoLoadingProgressView(AwWebView view) {
		return null;
	}

	public void getVisitedHistory(AwWebView view, Callback<String[]> callback) {

	}

	public void onCloseWindow(AwWebView view) {

	}

	public boolean onConsoleMessage(AwWebView view, AwConsoleMessage consoleMessage) {
		return false;
	}

	public boolean onCreateWindow(AwWebView view, Boolean isDialog, Boolean isUserGesture) {
		return false;
	}

	public void onGeolocationPermissionsHidePrompt(AwWebView view) {

	}

	public void onGeolocationPermissionsShowPrompt(
			AwWebView view,
			String origin,
			AwGeolocationPermissions.Callback callback
	) {

	}

	public void onHideCustomView(AwWebView view) {
	}

	public void handleJsAlert(AwWebView view, String url, String message, JsResultReceiver receiver) {
		receiver.cancel();
	}

	public void handleJsBeforeUnload(
			AwWebView view,
			String url,
			String message,
			JsResultReceiver receiver
	) {
		receiver.confirm();
	}

	public void handleJsConfirm(AwWebView view, String url, String message, JsResultReceiver receiver) {
		receiver.cancel();
	}

	public void handleJsPrompt(
			AwWebView view,
			String url,
			String message,
			String defaultValue,
			JsPromptResultReceiver receiver
	) {
		receiver.cancel();
	}

	public void onPermissionRequest(AwWebView view, AwPermissionRequest awPermissionRequest) {
	}

	public void onPermissionRequestCanceled(AwWebView view, AwPermissionRequest awPermissionRequest) {
	}

	public void onProgressChanged(AwWebView view, int progress) {
	}

	public void onReceivedIcon(AwWebView view, Bitmap bitmap) {
	}

	public void onReceivedTitle(AwWebView view, String title) {
	}

	public void onReceivedTouchIconUrl(AwWebView view, String url, Boolean precomposed) {
	}

	public void onRequestFocus(AwWebView view) {
	}

	public void onShowCustomView(AwWebView view, View v, AwContentsClient.CustomViewCallback callback) {

	}

	public void showFileChooser(
			AwWebView view,
			Callback<String[]> uploadFilePathsCallback,
			AwContentsClient.FileChooserParamsImpl fileChooserParams
	) {

	}
}
