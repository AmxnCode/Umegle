package com.allinone.newone.utils;

import android.Manifest;
import android.content.pm.PackageManager;

import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

/** Shows the user's own front camera full screen (home and searching screens). */
public final class SelfPreview {
    private SelfPreview() {}

    /** Returns false if there is no camera permission yet. */
    public static boolean start(AppCompatActivity activity, PreviewView view) {
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED)
            return false;
        ProcessCameraProvider.getInstance(activity).addListener(() -> {
            try {
                ProcessCameraProvider provider = ProcessCameraProvider.getInstance(activity).get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(view.getSurfaceProvider());
                provider.unbindAll();
                provider.bindToLifecycle(activity, CameraSelector.DEFAULT_FRONT_CAMERA, preview);
            } catch (Exception e) {
                // No front camera or camera busy: the screen still works without the preview.
            }
        }, ContextCompat.getMainExecutor(activity));
        return true;
    }

    /** Free the camera so the call can use it. */
    public static void stop(AppCompatActivity activity) {
        try {
            ProcessCameraProvider.getInstance(activity).get().unbindAll();
        } catch (Exception ignored) {
        }
    }
}
