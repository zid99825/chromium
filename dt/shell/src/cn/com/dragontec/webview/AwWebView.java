package cn.com.dragontec.webview;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.net.Uri;
import android.net.http.SslCertificate;
import android.net.http.SslError;
import android.os.Bundle;
import android.os.Message;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.SparseArray;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.PointerIcon;
import android.view.View;
import android.view.ViewGroup;
import android.view.autofill.AutofillValue;
import android.view.textclassifier.TextClassifier;

import androidx.annotation.NonNull;

import org.chromium.android_webview.AwBrowserContext;
import org.chromium.android_webview.AwBrowserProcess;
import org.chromium.android_webview.AwConsoleMessage;
import org.chromium.android_webview.AwContents;
import org.chromium.android_webview.AwContentsClientBridge;
import org.chromium.android_webview.AwContentsStatics;
import org.chromium.android_webview.AwDevToolsServer;
import org.chromium.android_webview.AwGeolocationPermissions;
import org.chromium.android_webview.AwHttpAuthHandler;
import org.chromium.android_webview.AwLocaleConfig;
import org.chromium.android_webview.AwRenderProcessGoneDetail;
import org.chromium.android_webview.AwSettings;
import org.chromium.android_webview.AwWebResourceRequest;
import org.chromium.android_webview.JsPromptResultReceiver;
import org.chromium.android_webview.JsResultReceiver;
import org.chromium.android_webview.permission.AwPermissionRequest;
import org.chromium.android_webview.safe_browsing.AwSafeBrowsingResponse;
import org.chromium.base.Callback;

import org.chromium.base.CommandLine;
import org.chromium.base.ContextUtils;
import org.chromium.base.PathUtils;
import org.chromium.components.embedder_support.util.WebResourceResponseInfo;
import org.chromium.content_public.browser.NavigationHistory;
import org.chromium.ui.base.ResourceBundle;
import org.chromium.url.GURL;

import java.security.Principal;
import java.util.Map;

/** @noinspection unused*/
public class AwWebView extends AwDTContainerView {

	private static final String TAG = "AwWebView";
	private static final Object initLock = new Object();
	private static boolean isInited = false;
	private static final AwDevToolsServer awDevToolsServer = new AwDevToolsServer();
	private static boolean remoteDebuggingEnable = false;

	public static boolean isInited() {
		synchronized (initLock) {
			return isInited;
		}
	}

	public static void initialize(Context context) {
		synchronized (initLock) {
			if (!isInited) {
				ContextUtils.initApplicationContext(context.getApplicationContext());
				PathUtils.setPrivateDataDirectorySuffix("webview", "WebView");
				CommandLine.init(new String[]
						{
								"--disable-site-isolation-trials",
								"--disable-web-security",
								"--enable-logging=stderr",
								"--v=1"
						}
				);
				ResourceBundle.setAvailablePakLocales(AwLocaleConfig.getWebViewSupportedPakLocales());
				AwDTResourceProvider.registerResources(context);
				AwBrowserProcess.loadLibrary(null);
				installDrawFnFunctionTable(false);
				awDevToolsServer.setRemoteDebuggingEnabled(remoteDebuggingEnable);
				isInited = true;
				if (Looper.myLooper() == Looper.getMainLooper()) {
					AwBrowserProcess.start();
				} else {
					new Handler(Looper.getMainLooper()).post(AwBrowserProcess::start);
				}
			}
		}
	}

	public static void clearClientCertPreferences(Runnable onCleared) {
		synchronized (initLock) {
			if (isInited) {
				AwContentsStatics.clearClientCertPreferences(onCleared);
			}
		}
	}

	public static Uri getSafeBrowsingPrivacyPolicyUrl() {
		synchronized (initLock) {
			if (isInited) {
				return AwContentsStatics.getSafeBrowsingPrivacyPolicyUrl();
			} else {
				return null;
			}
		}
	}

	public static void setRemoteDebuggingEnabled(boolean enable) {
		remoteDebuggingEnable = enable;
		synchronized (initLock) {
			if (isInited) {
				awDevToolsServer.setRemoteDebuggingEnabled(enable);
			}
		}
	}


	public AwWebView(Context context) {
		super(context, true);
		AwBrowserContext awBrowserContext = new AwBrowserContext(AwBrowserContext.getDefault().getNativeBrowserContextPointer());
		initialize(
				new AwContents(
						awBrowserContext,
						this,
						context,
						getInternalAccessDelegate(),
						getNativeDrawFunctorFactory(),
						new AwClient(this),
						new AwSettings(
								context,
								true,
								false,
								true,
								true,
								false
						)
				)
		);
	}


	private static class AwClient extends NullContentsClient {
		private final AwWebView webView;

		public AwClient(AwWebView webView) {
			super();
			this.webView = webView;
		}

		@Override
		public void doUpdateVisitedHistory(String url, boolean isReload) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.doUpdateVisitedHistory(webView, url, isReload);
			} else {
				super.doUpdateVisitedHistory(url, isReload);
			}
		}

		@Override
		public void onFormResubmission(Message dontResend, Message resend) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onFormResubmission(webView, dontResend, resend);
			} else {
				super.onFormResubmission(dontResend, resend);
			}
		}

		@Override
		public void onLoadResource(String url) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onLoadResource(webView, url);
			} else {
				super.onLoadResource(url);
			}
		}

		@Override
		public void onPageCommitVisible(String url) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onPageCommitVisible(webView, url);
			} else {
				super.onPageCommitVisible(url);
			}
		}

		@Override
		public void onPageFinished(String url) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onPageFinished(webView, url);
			} else {
				super.onPageFinished(url);
			}
		}

		@Override
		public void onPageStarted(String url) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onPageStarted(webView, url);
			} else {
				super.onPageStarted(url);
			}
		}

		@Override
		public void onReceivedClientCertRequest(
				AwContentsClientBridge.ClientCertificateRequestCallback callback,
				String[] keyTypes,
				Principal[] principals,
				String host,
				int port
		) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onReceivedClientCertRequest(
						webView,
						callback,
						keyTypes,
						principals,
						host,
						port
				);
			} else {
				super.onReceivedClientCertRequest(callback, keyTypes, principals, host, port);
			}
		}

		@Override
		public void onReceivedError(AwWebResourceRequest request, AwWebResourceError error) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onReceivedError(webView, request, error);
			} else {
				super.onReceivedError(request, error);
			}
		}

		@Override
		public void onReceivedHttpAuthRequest(
				AwHttpAuthHandler handler,
				String host,
				String realm
		) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onReceivedHttpAuthRequest(webView, handler, host, realm);
			} else {
				super.onReceivedHttpAuthRequest(handler, host, realm);
			}
		}

		@Override
		public void onReceivedHttpError(
				AwWebResourceRequest request,
				WebResourceResponseInfo response
		) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onReceivedHttpError(webView, request, response);
			} else {
				super.onReceivedHttpError(request, response);
			}
		}

		@Override
		public void onReceivedLoginRequest(String realm, String account, String args) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onReceivedLoginRequest(webView, realm, account, args);
			} else {
				super.onReceivedLoginRequest(realm, account, args);
			}
		}

		@Override
		public void onReceivedSslError(Callback<Boolean> callback, SslError error) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onReceivedSslError(webView, callback, error);
			} else {
				super.onReceivedSslError(callback, error);
			}
		}

		@Override
		public boolean onRenderProcessGone(AwRenderProcessGoneDetail detail) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				return client.onRenderProcessGone(webView, detail);
			} else {
				return super.onRenderProcessGone(detail);
			}
		}

		@Override
		public void onSafeBrowsingHit(
				AwWebResourceRequest request,
				int threatType,
				Callback<AwSafeBrowsingResponse> callback
		) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onSafeBrowsingHit(webView, request, threatType, callback);
			} else {
				super.onSafeBrowsingHit(request, threatType, callback);
			}
		}

		@Override
		public void onScaleChangedScaled(float oldScale, float newScale) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onScaleChanged(webView, oldScale, newScale);
			} else {
				super.onScaleChangedScaled(oldScale, newScale);
			}
		}

		@Override
		public void onUnhandledKeyEvent(KeyEvent event) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				client.onUnhandledKeyEvent(webView, event);
			} else {
				super.onUnhandledKeyEvent(event);
			}
		}

		@Override
		public WebResourceResponseInfo shouldInterceptRequest(AwWebResourceRequest request) {
			Log.d(TAG, "shouldInterceptRequest: " + request.getUrl());
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				return client.shouldInterceptRequest(webView, request);
			} else {
				return super.shouldInterceptRequest(request);
			}
		}

		@Override
		public boolean shouldOverrideKeyEvent(KeyEvent event) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				return client.shouldOverrideKeyEvent(webView, event);
			} else {
				return super.shouldOverrideKeyEvent(event);
			}
		}

		@Override
		public boolean shouldOverrideUrlLoading(AwWebResourceRequest request) {
			AwWebViewClient client = webView.getWebViewClient();
			if (client != null) {
				return client.shouldOverrideUrlLoading(webView, request);
			} else {
				return super.shouldOverrideUrlLoading(request);
			}
		}

		@Override
		public Bitmap getDefaultVideoPoster() {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				return client.getDefaultVideoPoster(webView);
			} else {
				return super.getDefaultVideoPoster();
			}
		}

		@Override
		public View getVideoLoadingProgressView() {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				return client.getVideoLoadingProgressView(webView);
			} else {
				return super.getVideoLoadingProgressView();
			}
		}

		@Override
		public void getVisitedHistory(Callback<String[]> callback) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.getVisitedHistory(webView, callback);
			} else {
				super.getVisitedHistory(callback);
			}
		}

		@Override
		public void onCloseWindow() {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.onCloseWindow(webView);
			} else {
				super.onCloseWindow();
			}
		}

		@Override
		public boolean onConsoleMessage(AwConsoleMessage consoleMessage) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				return client.onConsoleMessage(webView, consoleMessage);
			} else {
				return super.onConsoleMessage(consoleMessage);
			}
		}

		@Override
		public boolean onCreateWindow(boolean isDialog, boolean isUserGesture) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				return client.onCreateWindow(webView, isDialog, isUserGesture);
			} else {
				return super.onCreateWindow(isDialog, isUserGesture);
			}
		}

		@Override
		public void onGeolocationPermissionsHidePrompt() {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.onGeolocationPermissionsHidePrompt(webView);
			} else {
				super.onGeolocationPermissionsHidePrompt();
			}
		}

		@Override
		public void onGeolocationPermissionsShowPrompt(
				String origin,
				AwGeolocationPermissions.Callback callback
		) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.onGeolocationPermissionsShowPrompt(webView, origin, callback);
			} else {
				super.onGeolocationPermissionsShowPrompt(origin, callback);
			}
		}

		@Override
		public void onHideCustomView() {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.onHideCustomView(webView);
			} else {
				super.onHideCustomView();
			}
		}

		@Override
		public void handleJsAlert(String url, String message, JsResultReceiver receiver) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.handleJsAlert(webView, url, message, receiver);
			} else {
				super.handleJsAlert(url, message, receiver);
			}
		}

		@Override
		public void handleJsBeforeUnload(
				String url,
				String message,
				JsResultReceiver receiver
		) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.handleJsBeforeUnload(webView, url, message, receiver);
			} else {
				super.handleJsBeforeUnload(url, message, receiver);
			}
		}

		@Override
		public void handleJsConfirm(String url, String message, JsResultReceiver receiver) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.handleJsConfirm(webView, url, message, receiver);
			} else {
				super.handleJsConfirm(url, message, receiver);
			}
		}

		@Override
		public void handleJsPrompt(
				String url,
				String message,
				String defaultValue,
				JsPromptResultReceiver receiver
		) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.handleJsPrompt(webView, url, message, defaultValue, receiver);
			} else {
				super.handleJsPrompt(url, message, defaultValue, receiver);
			}
		}

		@Override
		public void onPermissionRequest(AwPermissionRequest awPermissionRequest) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.onPermissionRequest(webView, awPermissionRequest);
			} else {
				super.onPermissionRequest(awPermissionRequest);
			}
		}

		@Override
		public void onPermissionRequestCanceled(AwPermissionRequest awPermissionRequest) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.onPermissionRequestCanceled(webView, awPermissionRequest);
			} else {
				super.onPermissionRequestCanceled(awPermissionRequest);
			}
		}

		@Override
		public void onProgressChanged(int progress) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.onProgressChanged(webView, progress);
			} else {
				super.onProgressChanged(progress);
			}
		}

		@Override
		public void onReceivedIcon(Bitmap bitmap) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.onReceivedIcon(webView, bitmap);
			} else {
				super.onReceivedIcon(bitmap);
			}
		}

		@Override
		public void onReceivedTitle(String title) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.onReceivedTitle(webView, title);
			} else {
				super.onReceivedTitle(title);
			}
		}

		@Override
		public void onReceivedTouchIconUrl(String url, boolean precomposed) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.onReceivedTouchIconUrl(webView, url, precomposed);
			} else {
				super.onReceivedTouchIconUrl(url, precomposed);
			}
		}

		@Override
		public void onRequestFocus() {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.onRequestFocus(webView);
			} else {
				super.onRequestFocus();
			}
		}

		@Override
		public void onShowCustomView(View view, CustomViewCallback callback) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.onShowCustomView(webView, view, callback);
			} else {
				super.onShowCustomView(view, callback);
			}
		}

		@Override
		public void showFileChooser(
				Callback<String[]> uploadFilePathsCallback,
				FileChooserParamsImpl fileChooserParams
		) {
			AwChromeClient client = webView.getChromeClient();
			if (client != null) {
				client.showFileChooser(webView, uploadFilePathsCallback, fileChooserParams);
			} else {
				super.showFileChooser(uploadFilePathsCallback, fileChooserParams);
			}
		}
	}

	private volatile AwChromeClient chromeClient = null;

	public AwChromeClient getChromeClient() {
		return chromeClient;
	}

	public void setChromeClient(AwChromeClient client) {
		chromeClient = client;
	}

	private volatile AwWebViewClient webViewClient = null;

	public AwWebViewClient getWebViewClient() {
		return webViewClient;
	}

	public void setWebViewClient(AwWebViewClient client) {
		webViewClient = client;
	}


	public void addJavascriptInterface(Object obj, String name) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.addJavascriptInterface(obj, name);
		}
	}

	@Override
	public void autofill(@NonNull SparseArray<AutofillValue> values) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.autofill(values);
		} else  {
			super.autofill(values);
		}
	}

	public boolean canGoBack() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.canGoBack();
		} else {
			return false;
		}
	}

	public boolean canGoBackOrForward(int step) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.canGoBackOrForward(step);
		} else {
			return false;
		}
	}

	public boolean canGoForward() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.canGoForward();
		} else {
			return false;
		}
	}

	public boolean canZoomIn() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.canZoomIn();
		} else {
			return false;
		}
	}

	public boolean canZoomOut() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.canZoomOut();
		} else {
			return false;
		}
	}

	public void clearCache(boolean includeDiskFiles) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.clearCache(includeDiskFiles);
		}
	}

	public void clearHistory() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.clearHistory();
		}
	}

	public void clearMatches() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.clearMatches();
		}
	}

	public void clearSslPreferences() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.clearSslPreferences();
		}
	}

	public void documentHasImages(Message message) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.documentHasImages(message);
		}
	}

	public void evaluateJavascript(String script, Callback<String> resultCallback) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.evaluateJavaScript(script, resultCallback);
		}
	}

	public void findAllAsync(String find) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.findAllAsync(find);
		}
	}

	public void findNext(boolean forward) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.findNext(forward);
		}
	}

	public void flingScroll(int vx, int vy) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.flingScroll(vx, vy);
		}
	}

	public SslCertificate getCertificate() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getCertificate();
		} else {
			return null;
		}
	}

	public int getContentHeight() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getContentHeightCss();
		} else {
			return 0;
		}
	}

	public Bitmap getFavicon() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getFavicon();
		} else {
			return null;
		}
	}

	public String getOriginalUrl() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getOriginalUrl();
		} else  {
			return null;
		}
	}

	public int getProgress() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getMostRecentProgress();
		} else {
			return 0;
		}
	}

	public int getRendererRequestedPriority() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getRendererRequestedPriority();
		} else {
			return 0;
		}
	}

	public AwSettings getSettings() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getSettings();
		} else {
			return null;
		}
	}

	public TextClassifier getTextClassifier() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getTextClassifier();
		} else {
			return null;
		}
	}

	public String getTitle() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getTitle();
		} else {
			return null;
		}
	}

	public String getUrl() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			GURL url = awContents.getUrl();
			if (url != null) {
				return url.getSpec();
			} else {
				return null;
			}
		} else  {
			return null;
		}
	}

	public void goBack() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.goBack();
		}
	}

	public void goBackOrForward(int steps) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.goBackOrForward(steps);
		}
	}

	public void goForward() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.goForward();
		}
	}

	public void invokeZoomPicker() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.invokeZoomPicker();
		}
	}

	public void loadData(String data, String mimeType, String encoding) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.loadData(data, mimeType, encoding);
		}
	}

	public void loadDataWithBaseURL(
			String baseUrl,
			String data,
			String mimeType,
			String encoding,
			String historyUrl
	) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.loadDataWithBaseURL(baseUrl, data, mimeType, encoding, historyUrl);
		}
	}

	public void loadUrl(String url) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.loadUrl(url);
		}
	}

	public void loadUrl(String url, Map<String, String> additionalHttpHeaders) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.loadUrl(url, additionalHttpHeaders);
		}
	}

	@Override
	public boolean onCheckIsTextEditor() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getViewMethods().onCheckIsTextEditor();
		}else {
			return super.onCheckIsTextEditor();
		}
	}

	@Override
	public void onFinishTemporaryDetach() {
		super.onFinishTemporaryDetach();
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.getViewMethods().onFinishTemporaryDetach();
		}
	}

	public void onPause() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.onPause();
		}
	}

	@Override
	public PointerIcon onResolvePointerIcon(MotionEvent event, int pointerIndex) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.onResolvePointerIcon(event, pointerIndex);
		} else {
			return super.onResolvePointerIcon(event, pointerIndex);
		}
	}

	public void onResume() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.onResume();
		}
	}

	@Override
	public void onStartTemporaryDetach() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.getViewMethods().onStartTemporaryDetach();
		}
		super.onStartTemporaryDetach();
	}

	@Override
	public void onWindowFocusChanged(boolean hasWindowFocus) {
		super.onWindowFocusChanged(hasWindowFocus);
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.getViewMethods().onWindowFocusChanged(hasWindowFocus);
		}
	}

	public boolean pageDown(boolean bottom) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.pageDown(bottom);
		}else {
			return false;
		}
	}

	public boolean pageUp(boolean top) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.pageUp(top);
		} else {
			return false;
		}
	}

	public void pauseTimers() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.pauseTimers();
		}
	}

	public void postUrl(String url, byte[] postData) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.postUrl(url, postData);
		}
	}

	public void reload() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.reload();
		}
	}

	public void removeJavascriptInterface(String name) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.removeJavascriptInterface(name);
		}
	}

	@Override
	public boolean requestChildRectangleOnScreen(
			View child,
			Rect rectangle,
			boolean immediate
	) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.requestChildRectangleOnScreen(child, rectangle, immediate);
		} else {
			return super.requestChildRectangleOnScreen(child, rectangle, immediate);
		}
	}

	public void requestFocusNodeHref(Message hrefMsg) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.requestFocusNodeHref(hrefMsg);
		}
	}

	public void requestImageRef(Message msg) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.requestImageRef(msg);
		}
	}

	public boolean restoreState(Bundle inState) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.restoreState(inState);
		} else {
			return false;
		}
	}

	public void resumeTimers() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.resumeTimers();
		}
	}

	public boolean saveState(Bundle outState) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.saveState(outState);
		} else {
			return false;
		}
	}

	public void saveWebArchive(String basename, boolean autoname, Callback<String> callback) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.saveWebArchive(basename, autoname, callback);
		}
	}

	@Override
	public void setBackgroundColor(int color) {
		super.setBackgroundColor(color);
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.setBackgroundColor(color);
		}
	}


	@Override
	public void setLayoutParams(ViewGroup.LayoutParams params) {
		super.setLayoutParams(params);
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.setLayoutParams(params);
		}
	}

	public void setNetworkAvailable(boolean networkUp) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.setNetworkAvailable(networkUp);
		}
	}

	@Override
	public void setOverScrollMode(int overScrollMode) {
		super.setOverScrollMode(overScrollMode);
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.setOverScrollMode(overScrollMode);
		}
	}

	public void setRendererPriorityPolicy(
			int rendererRequestedPriority,
			boolean waivedWhenNotVisible
	) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.setRendererPriorityPolicy(rendererRequestedPriority, waivedWhenNotVisible);
		}
	}

	@Override
	public void setScrollBarStyle(int style) {
		super.setScrollBarStyle(style);
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.setScrollBarStyle(style);
		}
	}

	public void setTextClassifier(TextClassifier textClassifier) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.setTextClassifier(textClassifier);
		}
	}

	public void stopLoading() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.stopLoading();
		}
	}

	public void zoomBy(float zoomFactor) {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.zoomBy(zoomFactor);
		}
	}

	public void zoomIn() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.zoomIn();
		}
	}

	public void zoomOut() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.zoomOut();
		}
	}

	@Override
	public int computeHorizontalScrollOffset() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getViewMethods().computeHorizontalScrollOffset();
		} else {
			return super.computeHorizontalScrollOffset();
		}
	}

	@Override
	public int computeHorizontalScrollRange() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getViewMethods().computeHorizontalScrollRange();
		} else {
			return super.computeHorizontalScrollRange();
		}
	}

	@Override
	public int computeVerticalScrollExtent() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getViewMethods().computeVerticalScrollExtent();
		} else {
			return super.computeVerticalScrollExtent();
		}
	}

	@Override
	public int computeVerticalScrollOffset() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getViewMethods().computeVerticalScrollOffset();
		}else {
			return super.computeVerticalScrollOffset();
		}
	}

	@Override
	public int computeVerticalScrollRange() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getViewMethods().computeVerticalScrollRange();
		} else {
			return super.computeVerticalScrollRange();
		}
	}

	public NavigationHistory getNavigationHistory() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			return awContents.getNavigationHistory();
		} else {
			return null;
		}
	}

	public void requestChildFocus() {
		AwContents awContents = getAwContents();
		if (awContents != null) {
			awContents.getViewMethods().requestFocus();
		}else {
			requestFocus();
		}
	}

}
