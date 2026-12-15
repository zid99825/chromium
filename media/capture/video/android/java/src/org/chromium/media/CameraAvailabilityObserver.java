// Copyright 2024 The Chromium Authors
// Use of this source code is governed by a BSD-style license that can be
// found in the LICENSE file.

package org.chromium.media;

import android.content.Context;
import android.hardware.camera2.CameraManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;

import java.lang.reflect.Method;

import org.jni_zero.CalledByNative;
import org.jni_zero.JNINamespace;
import org.jni_zero.NativeMethods;

import org.chromium.base.Log;
import org.chromium.base.ContextUtils;
import org.chromium.build.annotations.NullMarked;

/**
 * This class listens to camera availability changes and notifies the native
 * CameraAvailabilityObserver of such changes. Only one observer is expected to be created at a
 * time.
 */
@JNINamespace("media")
@NullMarked
class CameraAvailabilityObserver extends CameraManager.AvailabilityCallback {
    private static final String TAG = "CameraAvailabilityObserver";

    private static Boolean sHasCameraService = null;
    private static boolean isCameraServiceAvailable() {
        if (sHasCameraService != null) {
            return sHasCameraService;
        }
        try {
            Class<?> smClass = Class.forName("android.os.ServiceManager");
            Method checkServiceMethod = smClass.getMethod("checkService", String.class);
            IBinder binder = (IBinder) checkServiceMethod.invoke(null, "media.camera");
            sHasCameraService = (binder != null);
        } catch (Exception e) {
            // 反射失败（如受限于非 SDK 接口限制）时降级放行，保持原有行为
            Log.w(TAG, "Failed to check media.camera service", e);
            sHasCameraService = true;
        }
        return sHasCameraService;
    }


    /**
     * Creates a new CameraAvailabilityObserver object.
     *
     * @param nativeCameraAvailabilityObserver The native observer to be notified of camera
     *     availability changes.
     * @return A new CameraAvailabilityObserver instance.
     */
    @CalledByNative
    static CameraAvailabilityObserver createCameraAvailabilityObserver(
            long nativeCameraAvailabilityObserver) {
        return new CameraAvailabilityObserver(nativeCameraAvailabilityObserver);
    }

    public CameraAvailabilityObserver(long nativeCameraAvailabilityObserver) {
        synchronized (mNativeCameraAvailabilityObserverLock) {
            mNativeCameraAvailabilityObserver = nativeCameraAvailabilityObserver;
        }

        mCameraManager =
                (CameraManager)
                        ContextUtils.getApplicationContext()
                                .getSystemService(Context.CAMERA_SERVICE);
        HandlerThread thread = new HandlerThread("CameraAvailabilityObserver_ObservationThread");
        thread.start();
        mObservationThreadHandler = new Handler(thread.getLooper());
    }

    /** Starts observing camera availability changes. */
    @CalledByNative
    public void startObservation() {
        if (!isCameraServiceAvailable()) {
            Log.i(TAG, "startObservation: no camera service");
            return;
        }
        mCameraManager.registerAvailabilityCallback(this, mObservationThreadHandler);
    }

    /** Stops observing camera availability changes. */
    @CalledByNative
    public void stopObservation() {
        synchronized (mNativeCameraAvailabilityObserverLock) {
            mNativeCameraAvailabilityObserver = 0;
        }
        mCameraManager.unregisterAvailabilityCallback(this);
    }

    @Override
    public void onCameraAvailable(String cameraId) {
        synchronized (mNativeCameraAvailabilityObserverLock) {
            if (mNativeCameraAvailabilityObserver == 0) {
                return;
            }
            CameraAvailabilityObserverJni.get()
                    .onCameraAvailabilityChanged(mNativeCameraAvailabilityObserver);
        }
    }

    @Override
    public void onCameraUnavailable(String cameraId) {
        synchronized (mNativeCameraAvailabilityObserverLock) {
            if (mNativeCameraAvailabilityObserver == 0) {
                return;
            }
            CameraAvailabilityObserverJni.get()
                    .onCameraAvailabilityChanged(mNativeCameraAvailabilityObserver);
        }
    }

    // Lock for guarding |mNativeCameraAvailabilityObserver|.
    private final Object mNativeCameraAvailabilityObserverLock = new Object();
    private long mNativeCameraAvailabilityObserver;
    private final CameraManager mCameraManager;
    private final Handler mObservationThreadHandler;

    @NativeMethods
    interface Natives {
        void onCameraAvailabilityChanged(long nativeCameraAvailabilityObserver);
    }
}
