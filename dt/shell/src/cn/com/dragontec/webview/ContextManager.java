package cn.com.dragontec.webview;

import android.view.Surface;

import org.chromium.base.Log;
import org.jni_zero.JNINamespace;
import org.jni_zero.NativeMethods;

/** draw_fn framework side implementation for tests. */
@JNINamespace("draw_fn")
public class ContextManager {
	private static boolean sUseVulkan;
	private Surface mCurrentSurface;

	public static long getDrawFnFunctionTable(boolean useVulkan) {
		sUseVulkan = useVulkan;
		return ContextManagerJni.get().getDrawFnFunctionTable(useVulkan);
	}

	private long mNativeContextManager;

	public ContextManager() {
		mNativeContextManager = ContextManagerJni.get().init(sUseVulkan);
	}

	public void destroy() {
		Log.d("ContextManager", "destroy");
		if (mNativeContextManager != 0) {
			ContextManagerJni.get().destroy(mNativeContextManager);
			mNativeContextManager = 0;
		}
	}

	public void setSurface(Surface surface, int width, int height) {
		if (mNativeContextManager == 0) {
			Log.w("ContextManager", "already destroyed");
			return;
		}
		Log.d("ContextManager", "setSurface surface = " + surface + ", width = " + width + ", height = " + height);

		if (mCurrentSurface == surface) {
			if (surface != null) {
				ContextManagerJni.get().resizeSurface(mNativeContextManager, width, height);
			}
			return;
		}
		mCurrentSurface = surface;
		ContextManagerJni.get().setSurface(mNativeContextManager, mCurrentSurface, width, height);
	}

	public void setOverlaysSurface(Surface surface) {
		if (mNativeContextManager == 0) {
			Log.w("ContextManager", "already destroyed");
			return;
		}
		Log.d("ContextManager", "setOverlaysSurface surface = " + surface);
		ContextManagerJni.get().setOverlaysSurface(mNativeContextManager, surface);
	}

	public void sync(int functor, boolean applyForceDark) {
		if (mNativeContextManager == 0) {
			Log.w("ContextManager", "already destroyed");
			return;
		}
		Log.d("ContextManager", "sync functor = " + functor + ", applyForceDark = " + applyForceDark);
		ContextManagerJni.get().sync(mNativeContextManager, functor, applyForceDark);
	}

	// Uses functor from last sync.
	public int[] draw(int width, int height, int scrollX, int scrollY, boolean readbackQuadrants) {
		if (mNativeContextManager == 0) {
			Log.w("ContextManager", "already destroyed");
			return readbackQuadrants ? new int[4] : null;
		}
		Log.d("ContextManager", "draw(" + width + ", " + height + ", " + scrollX + ", " + scrollY + ", " + readbackQuadrants+")");
		return ContextManagerJni.get()
				.draw(mNativeContextManager, width, height, scrollX, scrollY, readbackQuadrants);
	}

	@NativeMethods
	interface Natives {
		long getDrawFnFunctionTable(boolean useVulkan);

		long init(boolean useVulkan);

		void setSurface(long nativeContextManager, Surface surface, int width, int height);

		void resizeSurface(long nativeContextManager, int width, int height);

		void setOverlaysSurface(long nativeContextManager, Surface surface);

		void sync(long nativeContextManager, int functor, boolean applyForceDark);

		int[] draw(
				long nativeContextManager,
				int width,
				int height,
				int scrollX,
				int scrollY,
				boolean readbackQuadrants);

        void destroy(long nativeContextManager);
	}
}
