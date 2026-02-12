package cn.com.dragontec.webview;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.DragEvent;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowInsets;
import android.view.accessibility.AccessibilityNodeProvider;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.FrameLayout;

import org.chromium.android_webview.AwContents;
import org.chromium.android_webview.gfx.AwDrawFnImpl;
import org.chromium.base.Callback;
import org.chromium.content_public.browser.WebContents;

/**
 * A View used for testing the AwContents internals.
 *
 * This class takes the place android.webkit.WebView would have in the production configuration.
 */
public class AwDTContainerView extends FrameLayout {
    private static HandlerThread sRenderThread;
    private static Handler sRenderThreadHandler;

    private AwContents mAwContents;
    private final AwContents.InternalAccessDelegate mInternalAccessDelegate;

    private HardwareView mHardwareView;
    private HardwareWrapper mHardwareWrapper;
    private boolean mAttachedContents;

    private Rect mWindowVisibleDisplayFrameOverride;

    private static final class WaitableEvent {
        private final Object mLock = new Object();
        private boolean mSignaled;

        public void waitForEvent() {
            synchronized (mLock) {
                while (!mSignaled) {
                    try {
                        mLock.wait();
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                }
            }
        }

        public void signal() {
            synchronized (mLock) {
                assert !mSignaled;
                mSignaled = true;
                mLock.notifyAll();
            }
        }
    }

    public static void installDrawFnFunctionTable(boolean useVulkan) {
        AwDrawFnImpl.setDrawFnFunctionTable(ContextManager.getDrawFnFunctionTable(useVulkan));
    }

	private static class HardwareWrapper implements SurfaceHolder.Callback {
		 private static final String TAG = "HardwareWrapper";
		private Context mContext = null;
		private Surface mSurface = null;
		private int mWidth = 0;
		private int mHeight = 0;
		private int mLastScrollX = 0;
		private int mLastScrollY = 0;
		private boolean mHaveSurface;
		private final SurfaceView mOverlaysSurfaceView;

		// Only accessed on render thread.
		private final ContextManager mContextManager;

		public HardwareWrapper(Context context, Surface surface) {
			mContext = context;
			if (sRenderThread == null) {
				sRenderThread = new HandlerThread("RenderThreadInstr");
				sRenderThread.start();
				sRenderThreadHandler = new Handler(sRenderThread.getLooper());
			}
			mContextManager = new ContextManager();
			// Main SurfaceView needs to be positioned above the media content.

			mOverlaysSurfaceView = new SurfaceView(context);
			mOverlaysSurfaceView.getHolder().addCallback(this);
            mOverlaysSurfaceView.getHolder().setFormat(PixelFormat.TRANSLUCENT);

			// This SurfaceView is used to present media and must be positioned below main surface.
			mOverlaysSurfaceView.setZOrderMediaOverlay(false);

			setSurface(surface);
		}

		public void setSurface(Surface surface) {
			if (mSurface != surface) {
				mSurface = surface;
				if (mSurface != null) {
					mHaveSurface = true;
                    if (mWidth != 0 && mHeight != 0) {
                        sRenderThreadHandler.post(
                                () -> {
                                    mContextManager.setSurface(mSurface, mWidth, mHeight);
                                });
                    }
				} else {
					mHaveSurface = false;
					WaitableEvent event = new WaitableEvent();
					sRenderThreadHandler.post(
							() -> {
								mContextManager.setSurface(null, 0, 0);
								event.signal();
							});
					event.waitForEvent();
				}
			}
		}

		public void setSize(int width, int height) {
			mWidth = width;
			mHeight = height;
			if (mSurface != null) {
				WaitableEvent event = new WaitableEvent();
				sRenderThreadHandler.post(
						() -> {
							mContextManager.setSurface(mSurface, width, height);
							event.signal();
						});
				event.waitForEvent();
			}
		}

		public void readbackQuadrantColors(Callback<int[]> callback) {
			sRenderThreadHandler.post(
					() -> {
						callback.onResult(
								mContextManager.draw(
										mWidth,
										mHeight,
										mLastScrollX,
										mLastScrollY,
										/* readbackQuadrants= */ true));
					});
		}

		public SurfaceView getOverlaysView() {
			return mOverlaysSurfaceView;
		}

		@Override
		public void surfaceCreated(SurfaceHolder holder) {
		}

		@Override
		public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
			Surface surface = holder.getSurface();
			sRenderThreadHandler.post(
					() -> {
						mContextManager.setOverlaysSurface(surface);
					});
		}

		@Override
		public void surfaceDestroyed(SurfaceHolder holder) {
			WaitableEvent event = new WaitableEvent();
			sRenderThreadHandler.post(
					() -> {
						mContextManager.setOverlaysSurface(null);
						event.signal();
					});
			event.waitForEvent();
		}

		public void destroy() {
			WaitableEvent syncEvent = new WaitableEvent();
			sRenderThreadHandler.post(
					() -> {
						mContextManager.destroy();
						syncEvent.signal();
					});
			syncEvent.waitForEvent();
		}

		public void updateScroll(int x, int y) {
			mLastScrollX = x;
			mLastScrollY = y;
		}

		public void drawWebViewFunctor(int functor) {
			if (!mHaveSurface) {
				return;
			}

			WaitableEvent syncEvent = new WaitableEvent();
			sRenderThreadHandler.post(
					() -> {
						drawOnRt(syncEvent, functor, mWidth, mHeight, mLastScrollX, mLastScrollY);
					});
			syncEvent.waitForEvent();
		}

		private void drawOnRt(
				WaitableEvent syncEvent,
				int functor,
				int width,
				int height,
				int scrollX,
				int scrollY) {
			mContextManager.sync(functor, false);
			syncEvent.signal();
			mContextManager.draw(width, height, scrollX, scrollY, /* readbackQuadrants= */ false);
		}
	}

    private static class HardwareView extends SurfaceView implements SurfaceHolder.Callback {
        // Only accessed on UI thread.
        private int mWidth;
        private int mHeight;
        private int mLastScrollX;
        private int mLastScrollY;
        private boolean mHaveSurface;
        private final SurfaceView mOverlaysSurfaceView;

        // Only accessed on render thread.
        private final ContextManager mContextManager;

        public HardwareView(Context context) {
            super(context);
            if (sRenderThread == null) {
                sRenderThread = new HandlerThread("RenderThreadInstr");
                sRenderThread.start();
                sRenderThreadHandler = new Handler(sRenderThread.getLooper());
            }
            mContextManager = new ContextManager();
            getHolder().setFormat(PixelFormat.TRANSPARENT);
            getHolder().addCallback(this);

            // Main SurfaceView needs to be positioned above the media content.
            setZOrderMediaOverlay(true);

            mOverlaysSurfaceView = new SurfaceView(context);
            mOverlaysSurfaceView.getHolder().setFormat(PixelFormat.TRANSLUCENT);
            mOverlaysSurfaceView.getHolder().addCallback(this);

            // This SurfaceView is used to present media and must be positioned below main surface.
            mOverlaysSurfaceView.setZOrderMediaOverlay(false);
        }

        public void readbackQuadrantColors(Callback<int[]> callback) {
            sRenderThreadHandler.post(
                    () -> {
                        callback.onResult(
                                mContextManager.draw(
                                        mWidth,
                                        mHeight,
                                        mLastScrollX,
                                        mLastScrollY,
                                        /* readbackQuadrants= */ true));
                    });
        }

        public SurfaceView getOverlaysView() {
            return mOverlaysSurfaceView;
        }

        @Override
        public void surfaceCreated(SurfaceHolder holder) {}

        @Override
        public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            if (holder == mOverlaysSurfaceView.getHolder()) {
                Surface surface = holder.getSurface();
                sRenderThreadHandler.post(
                        () -> {
                            mContextManager.setOverlaysSurface(surface);
                        });
                return;
            }

            mWidth = width;
            mHeight = height;
            mHaveSurface = true;

            Surface surface = holder.getSurface();
            sRenderThreadHandler.post(
                    () -> {
                        mContextManager.setSurface(surface, width, height);
                    });
        }

        @Override
        public void surfaceDestroyed(SurfaceHolder holder) {
            if (holder == mOverlaysSurfaceView.getHolder()) {
                WaitableEvent event = new WaitableEvent();
                sRenderThreadHandler.post(
                        () -> {
                            mContextManager.setOverlaysSurface(null);
                            event.signal();
                        });
                event.waitForEvent();
                return;
            }

            mHaveSurface = false;
            WaitableEvent event = new WaitableEvent();
            sRenderThreadHandler.post(
                    () -> {
                        mContextManager.setSurface(null, 0, 0);
                        event.signal();
                    });
            event.waitForEvent();
        }

		public void destroy() {
			WaitableEvent syncEvent = new WaitableEvent();
			sRenderThreadHandler.post(
					() -> {
						mContextManager.destroy();
						syncEvent.signal();
					});
			syncEvent.waitForEvent();
		}

        public void updateScroll(int x, int y) {
            mLastScrollX = x;
            mLastScrollY = y;
        }

        public void drawWebViewFunctor(int functor) {
            if (!mHaveSurface) {
                return;
            }

            WaitableEvent syncEvent = new WaitableEvent();
            sRenderThreadHandler.post(
                    () -> {
                        drawOnRt(syncEvent, functor, mWidth, mHeight, mLastScrollX, mLastScrollY);
                    });
            syncEvent.waitForEvent();
        }

        private void drawOnRt(
                WaitableEvent syncEvent,
                int functor,
                int width,
                int height,
                int scrollX,
                int scrollY) {
            mContextManager.sync(functor, false);
            syncEvent.signal();
            mContextManager.draw(width, height, scrollX, scrollY, /* readbackQuadrants= */ false);
        }
    }

	public AwDTContainerView(Context context, boolean allowHardwareAcceleration) {
        this(context, allowHardwareAcceleration, false);
    }

    public AwDTContainerView(
            Context context,
            boolean allowHardwareAcceleration,
            boolean allowMultipleHardwareViews) {
        super(context);
        if (allowHardwareAcceleration) {
            mHardwareView = new HardwareView(context);
        }
        if (isBackedByHardwareView()) {
            addView(
                    mHardwareView.getOverlaysView(),
                    new FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT));
            addView(
                    mHardwareView,
                    new FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT));
        } else {
            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }
        mInternalAccessDelegate = new InternalAccessAdapter();
        setOverScrollMode(View.OVER_SCROLL_ALWAYS);
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

	public AwDTContainerView(Context context, Surface surface) {
		super(context);

		mHardwareWrapper = new HardwareWrapper(context, surface);

		addView(
				mHardwareWrapper.getOverlaysView(),
				new FrameLayout.LayoutParams(
						FrameLayout.LayoutParams.MATCH_PARENT,
						FrameLayout.LayoutParams.MATCH_PARENT));

		mInternalAccessDelegate = new InternalAccessAdapter();
		setOverScrollMode(View.OVER_SCROLL_ALWAYS);
		setFocusable(true);
		setFocusableInTouchMode(true);
	}

    public void initialize(AwContents awContents) {
        mAwContents = awContents;
    }

    public void setWindowVisibleDisplayFrameOverride(Rect rect) {
        mWindowVisibleDisplayFrameOverride = rect;
    }

    @Override
    public void getWindowVisibleDisplayFrame(Rect outRect) {
        if (mWindowVisibleDisplayFrameOverride != null) {
            outRect.set(mWindowVisibleDisplayFrameOverride);
        } else {
            super.getWindowVisibleDisplayFrame(outRect);
        }
    }

    public boolean isBackedByHardwareView() {
        return mHardwareView != null;
    }

	public boolean isBackedByHardwareWrapper() {
		return mHardwareWrapper != null;
	}

	/** Use glReadPixels to get 4 pixels from center of 4 quadrants. Result is in row-major order. */
	public void readbackQuadrantColors(Callback<int[]> callback) {
		if (isBackedByHardwareView()) {
			mHardwareView.readbackQuadrantColors(callback);
		}
		if (isBackedByHardwareWrapper()) {
			mHardwareWrapper.readbackQuadrantColors(callback);
		}
	}

    public WebContents getWebContents() {
        return mAwContents.getWebContents();
    }

    public AwContents getAwContents() {
        return mAwContents;
    }

    public static class RoutingDrawFnAccess implements AwDrawFnImpl.DrawFnAccess {
        private HardwareView mHardwareView;
        private HardwareWrapper mHardwareWrapper;

        public void setHardwareView(HardwareView hardwareView) {
            mHardwareView = hardwareView;
        }

		public void setHardwareWrapper(HardwareWrapper hardwareWrapper) {
            mHardwareWrapper = hardwareWrapper;
        }

        @Override
        public void drawWebViewFunctor(Canvas canvas, int functor) {
            if (mHardwareView != null) {
                mHardwareView.drawWebViewFunctor(functor);
            }
			if (mHardwareWrapper != null) {
				mHardwareWrapper.drawWebViewFunctor(functor);
			}
        }
    }

    public AwContents.InternalAccessDelegate getInternalAccessDelegate() {
        return mInternalAccessDelegate;
    }

    public void destroy() {
		if (isBackedByHardwareView()) {
			mHardwareView.destroy();
		}
		if (isBackedByHardwareWrapper()) {
			mHardwareWrapper.destroy();
		}
        mAwContents.destroy();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        mAwContents.getViewMethods().onConfigurationChanged(newConfig);
    }

    private void attachedContentsInternal() {
        assert !mAttachedContents;
        mAwContents.getViewMethods().onAttachedToWindow();
        mAttachedContents = true;
    }

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        attachedContentsInternal();
    }

    @Override
    public void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (mAttachedContents) {
            mAwContents.getViewMethods().onDetachedFromWindow();
            mAttachedContents = false;
        }
    }

    @Override
    public void onFocusChanged(boolean focused, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(focused, direction, previouslyFocusedRect);
        mAwContents.getViewMethods().onFocusChanged(focused, direction, previouslyFocusedRect);
    }

    @Override
    public InputConnection onCreateInputConnection(EditorInfo outAttrs) {
        return mAwContents.getViewMethods().onCreateInputConnection(outAttrs);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        return mAwContents.getViewMethods().onKeyUp(keyCode, event);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        return mAwContents.getViewMethods().dispatchKeyEvent(event);
    }

    @Override
    public void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        mAwContents.getViewMethods().onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    @Override
    public void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        mAwContents.getViewMethods().onSizeChanged(w, h, ow, oh);
    }

    @Override
    public void onOverScrolled(int scrollX, int scrollY, boolean clampedX, boolean clampedY) {
        mAwContents
                .getViewMethods()
                .onContainerViewOverScrolled(scrollX, scrollY, clampedX, clampedY);
    }

    @Override
    public void onScrollChanged(int l, int t, int oldl, int oldt) {
        super.onScrollChanged(l, t, oldl, oldt);
        if (mAwContents != null) {
            mAwContents.getViewMethods().onContainerViewScrollChanged(l, t, oldl, oldt);
        }
    }

    @Override
    public void computeScroll() {
        mAwContents.getViewMethods().computeScroll();
    }

    @Override
    public void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        mAwContents.getViewMethods().onVisibilityChanged(changedView, visibility);
    }

    @Override
    public void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        mAwContents.getViewMethods().onWindowVisibilityChanged(visibility);
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        return mAwContents.onApplyWindowInsets(insets);
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        super.onTouchEvent(ev);
        return mAwContents.getViewMethods().onTouchEvent(ev);
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent ev) {
        super.onGenericMotionEvent(ev);
        return mAwContents.getViewMethods().onGenericMotionEvent(ev);
    }

    @Override
    public boolean onHoverEvent(MotionEvent ev) {
        super.onHoverEvent(ev);
        return mAwContents.getViewMethods().onHoverEvent(ev);
    }

    @Override
    public void onDraw(Canvas canvas) {
        RoutingDrawFnAccess routingAccess = null;
        if (mAwContents != null) {
            routingAccess = (RoutingDrawFnAccess) mAwContents.getDrawFnAccess();
            routingAccess.setHardwareView(mHardwareView);
			routingAccess.setHardwareWrapper(mHardwareWrapper);
        }
        try {
            if (isBackedByHardwareView()) {
                mHardwareView.updateScroll(getScrollX(), getScrollY());
            }
            if (isBackedByHardwareWrapper()) {
                mHardwareWrapper.updateScroll(getScrollX(), getScrollY());
            }
            if (mAwContents != null) {
                mAwContents.getViewMethods().onDraw(canvas);
            }
        } finally {
            if (routingAccess != null) {
                routingAccess.setHardwareView(null);
				routingAccess.setHardwareWrapper(null);
            }
        }
        super.onDraw(canvas);
    }

    @Override
    public AccessibilityNodeProvider getAccessibilityNodeProvider() {
        AccessibilityNodeProvider provider =
                mAwContents.getViewMethods().getAccessibilityNodeProvider();
        return provider == null ? super.getAccessibilityNodeProvider() : provider;
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle arguments) {
        return mAwContents.getViewMethods().performAccessibilityAction(action, arguments);
    }

    @Override
    public boolean onDragEvent(DragEvent event) {
        return mAwContents.getViewMethods().onDragEvent(event);
    }

	public void setSurface(Surface surface) {
		if (isBackedByHardwareWrapper()) {
			mHardwareWrapper.setSurface(surface);
		}
	}

	public void setSurfaceSize(int width, int height) {
		if (isBackedByHardwareWrapper()) {
			mHardwareWrapper.setSize(width, height);
		}
	}

    // TODO: AwContents could define a generic class that holds an implementation similar to
    // the one below.
    private class InternalAccessAdapter implements AwContents.InternalAccessDelegate {

        @Override
        public boolean super_onKeyUp(int keyCode, KeyEvent event) {
            return AwDTContainerView.super.onKeyUp(keyCode, event);
        }

        @Override
        public boolean super_dispatchKeyEvent(KeyEvent event) {
            return AwDTContainerView.super.dispatchKeyEvent(event);
        }

        @Override
        public boolean super_onGenericMotionEvent(MotionEvent event) {
            return AwDTContainerView.super.onGenericMotionEvent(event);
        }

        @Override
        public void super_onConfigurationChanged(Configuration newConfig) {
            AwDTContainerView.super.onConfigurationChanged(newConfig);
        }

        @Override
        public void super_scrollTo(int scrollX, int scrollY) {
            // We're intentionally not calling super.scrollTo here to make testing easier.
            AwDTContainerView.this.scrollTo(scrollX, scrollY);
            if (isBackedByHardwareView()) {
                // Undo the scroll that will be applied because of mHardwareView
                // being a child of |this|.
                mHardwareView.setTranslationX(scrollX);
                mHardwareView.setTranslationY(scrollY);
            }
        }

        @Override
        public void overScrollBy(
                int deltaX,
                int deltaY,
                int scrollX,
                int scrollY,
                int scrollRangeX,
                int scrollRangeY,
                int maxOverScrollX,
                int maxOverScrollY,
                boolean isTouchEvent) {
            // We're intentionally not calling super.scrollTo here to make testing easier.
            AwDTContainerView.this.overScrollBy(
                    deltaX,
                    deltaY,
                    scrollX,
                    scrollY,
                    scrollRangeX,
                    scrollRangeY,
                    maxOverScrollX,
                    maxOverScrollY,
                    isTouchEvent);
        }

        @Override
        public void onScrollChanged(int l, int t, int oldl, int oldt) {
            AwDTContainerView.super.onScrollChanged(l, t, oldl, oldt);
        }

        @Override
        public void setMeasuredDimension(int measuredWidth, int measuredHeight) {
            AwDTContainerView.super.setMeasuredDimension(measuredWidth, measuredHeight);
        }

        @Override
        public int super_getScrollBarStyle() {
            return AwDTContainerView.super.getScrollBarStyle();
        }

        @Override
        public void super_startActivityForResult(Intent intent, int requestCode) {}
    }
}
