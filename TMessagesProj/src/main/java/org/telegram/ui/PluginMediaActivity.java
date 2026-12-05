package org.telegram.ui;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Log;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class PluginMediaActivity extends Activity {

    public static final String ACTION_RECORD_AUDIO = "dev.nextgram.plugin.media.RECORD_AUDIO";
    public static final String ACTION_CAPTURE_PHOTO = "dev.nextgram.plugin.media.CAPTURE_PHOTO";
    public static final String ACTION_PICK_FILE = "dev.nextgram.plugin.media.PICK_FILE";

    private static final String EXTRA_REQUEST_ID = "dev.nextgram.plugin.media.REQUEST_ID";
    private static final String EXTRA_OUTPUT_PATH = "dev.nextgram.plugin.media.OUTPUT_PATH";
    private static final String TAG = "ngp/media";

    private static final int REQUEST_RECORD_AUDIO = 9101;
    private static final int REQUEST_CAPTURE_PHOTO = 9102;
    private static final int REQUEST_PICK_FILE = 9103;
    private static final long REQUEST_TIMEOUT_MS = 60_000;

    private static final Handler TIMEOUTS = new Handler(Looper.getMainLooper());
    private static final ConcurrentHashMap<String, Pending> PENDING = new ConcurrentHashMap<>();

    private String requestId;
    private Pending pending;

    public static CompletableFuture<Boolean> requestRecordAudio(Context context, String pluginId) {
        String id = pluginId + ":" + System.nanoTime();
        Pending pending = new Pending();
        pending.audio = new CompletableFuture<>();
        PENDING.put(id, pending);
        scheduleTimeout(id, pending);
        Intent intent = new Intent(context, PluginMediaActivity.class)
                .setAction(ACTION_RECORD_AUDIO)
                .putExtra(EXTRA_REQUEST_ID, id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        try {
            context.startActivity(intent);
        } catch (RuntimeException error) {
            PENDING.remove(id);
            pending.audio.completeExceptionally(error);
        }
        return pending.audio;
    }

    public static CompletableFuture<CameraResult> capturePhoto(
            Context context,
            String pluginId,
            File output,
            long maxBytes
    ) {
        String id = pluginId + ":" + System.nanoTime();
        Pending pending = new Pending();
        pending.camera = new CompletableFuture<>();
        pending.output = output;
        pending.maxBytes = maxBytes;
        PENDING.put(id, pending);
        scheduleTimeout(id, pending);
        Intent intent = new Intent(context, PluginMediaActivity.class)
                .setAction(ACTION_CAPTURE_PHOTO)
                .putExtra(EXTRA_REQUEST_ID, id)
                .putExtra(EXTRA_OUTPUT_PATH, output.getAbsolutePath())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        try {
            context.startActivity(intent);
        } catch (RuntimeException error) {
            PENDING.remove(id);
            pending.camera.completeExceptionally(error);
        }
        return pending.camera;
    }

    public static CompletableFuture<CameraResult> pickFile(
            Context context,
            String pluginId,
            File output,
            long maxBytes,
            String[] mimeTypes
    ) {
        String id = pluginId + ":" + System.nanoTime();
        Pending pending = new Pending();
        pending.camera = new CompletableFuture<>();
        pending.output = output;
        pending.maxBytes = maxBytes;
        pending.mimeTypes = mimeTypes != null ? mimeTypes.clone() : new String[0];
        PENDING.put(id, pending);
        scheduleTimeout(id, pending);
        Intent intent = new Intent(context, PluginMediaActivity.class)
                .setAction(ACTION_PICK_FILE)
                .putExtra(EXTRA_REQUEST_ID, id)
                .putExtra(EXTRA_OUTPUT_PATH, output.getAbsolutePath())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        try {
            context.startActivity(intent);
        } catch (RuntimeException error) {
            PENDING.remove(id);
            pending.camera.completeExceptionally(error);
        }
        return pending.camera;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestId = getIntent().getStringExtra(EXTRA_REQUEST_ID);
        pending = requestId != null ? PENDING.get(requestId) : null;
        if (pending == null) {
            finish();
            return;
        }
        String action = getIntent().getAction();
        if (ACTION_RECORD_AUDIO.equals(action)) {
            requestRecordAudioPermission();
        } else if (ACTION_CAPTURE_PHOTO.equals(action)) {
            launchCamera();
        } else if (ACTION_PICK_FILE.equals(action)) {
            launchFilePicker();
        } else {
            completeAudio(false);
        }
    }

    private void requestRecordAudioPermission() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            completeAudio(true);
            return;
        }
        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_RECORD_AUDIO);
    }

    private void launchCamera() {
        if (pending.output == null) {
            completeCamera(error("E_INVALID_ARGUMENT", "Camera output is missing"));
            return;
        }
        File parent = pending.output.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            completeCamera(error("E_UNSUPPORTED", "Camera output directory is unavailable"));
            return;
        }
        Uri output;
        try {
            output = FileProvider.getUriForFile(
                    this, getPackageName() + ".provider", pending.output);
        } catch (RuntimeException error) {
            completeCamera(error("E_UNSUPPORTED", "Camera output cannot be shared"));
            return;
        }
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        intent.putExtra(MediaStore.EXTRA_OUTPUT, output);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_CAPTURE_PHOTO);
        } catch (ActivityNotFoundException error) {
            completeCamera(error("E_UNSUPPORTED", "No camera app is available"));
        } catch (RuntimeException error) {
            completeCamera(error("E_UNSUPPORTED", "Camera app cannot be started"));
        }
    }

    private void launchFilePicker() {
        if (pending.output == null) {
            completeCamera(error("E_INVALID_ARGUMENT", "Picker output is missing"));
            return;
        }
        File parent = pending.output.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            completeCamera(error("E_UNSUPPORTED", "Picker output directory is unavailable"));
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        String[] mimeTypes = pending.mimeTypes;
        if (mimeTypes != null && mimeTypes.length == 1) {
            intent.setType(mimeTypes[0]);
        } else {
            intent.setType("*/*");
            if (mimeTypes != null && mimeTypes.length > 1) {
                intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
            }
        }
        try {
            startActivityForResult(intent, REQUEST_PICK_FILE);
        } catch (ActivityNotFoundException error) {
            completeCamera(error("E_UNSUPPORTED", "No document picker is available"));
        } catch (RuntimeException error) {
            completeCamera(error("E_UNSUPPORTED", "Document picker cannot be started"));
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_RECORD_AUDIO) {
            return;
        }
        boolean granted = grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        completeAudio(granted);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PICK_FILE) {
            if (resultCode != RESULT_OK || data == null || data.getData() == null) {
                deleteOutput();
                completeCamera(cancelled());
                return;
            }
            copyPickedFile(data.getData());
            return;
        }
        if (requestCode != REQUEST_CAPTURE_PHOTO) {
            return;
        }
        if (resultCode != RESULT_OK) {
            deleteOutput();
            completeCamera(cancelled());
            return;
        }
        File output = pending != null ? pending.output : null;
        if (output == null || !output.isFile() || output.length() <= 0) {
            deleteOutput();
            completeCamera(error("E_UNSUPPORTED", "Camera returned no photo"));
            return;
        }
        long maxBytes = pending.maxBytes;
        if (maxBytes > 0 && output.length() > maxBytes) {
            deleteOutput();
            completeCamera(error("E_INVALID_ARGUMENT", "Captured photo exceeds the size limit"));
            return;
        }
        CameraResult result = new CameraResult();
        result.size = output.length();
        result.displayName = output.getName();
        result.contentUri = FileProvider.getUriForFile(
                this, getPackageName() + ".provider", output).toString();
        completeCamera(result);
    }

    private void copyPickedFile(Uri source) {
        File output = pending != null ? pending.output : null;
        long maxBytes = pending != null ? pending.maxBytes : 0;
        if (output == null) {
            completeCamera(error("E_UNSUPPORTED", "Picker output is missing"));
            return;
        }
        if (pending.completed) {
            output.delete();
            return;
        }
        new Thread(() -> {
            String displayName = null;
            long declaredSize = -1;
            try (Cursor cursor = getContentResolver().query(
                    source,
                    new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE},
                    null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                    if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                        displayName = cursor.getString(nameIndex);
                    }
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        declaredSize = cursor.getLong(sizeIndex);
                    }
                }
            } catch (RuntimeException ignored) {
            }
            if (maxBytes > 0 && declaredSize > maxBytes) {
                output.delete();
                runOnUiThread(() -> completeCamera(
                        error("E_INVALID_ARGUMENT", "Picked file exceeds the size limit")));
                return;
            }
            long copied = 0;
            byte[] buffer = new byte[8192];
            try (InputStream input = getContentResolver().openInputStream(source);
                 OutputStream result = new FileOutputStream(output)) {
                if (input == null) {
                    throw new IllegalStateException("Picked file is not readable");
                }
                int read;
                while ((read = input.read(buffer)) != -1) {
                    copied += read;
                    if (maxBytes > 0 && copied > maxBytes) {
                        throw new IllegalStateException("Picked file exceeds the size limit");
                    }
                    result.write(buffer, 0, read);
                }
            } catch (Exception failure) {
                output.delete();
                runOnUiThread(() -> completeCamera(
                        error("E_INVALID_ARGUMENT", "Picked file cannot be read")));
                return;
            }
            if (copied <= 0) {
                output.delete();
                runOnUiThread(() -> completeCamera(
                        error("E_INVALID_ARGUMENT", "Picked file is empty")));
                return;
            }
            String mimeType = getContentResolver().getType(source);
            CameraResult result = new CameraResult();
            result.size = copied;
            result.displayName = displayName != null ? displayName : output.getName();
            result.mimeType = mimeType != null ? mimeType : "application/octet-stream";
            try {
                result.contentUri = FileProvider.getUriForFile(
                        this, getPackageName() + ".provider", output).toString();
            } catch (RuntimeException error) {
                output.delete();
                runOnUiThread(() -> completeCamera(
                        error("E_UNSUPPORTED", "Picked file cannot be shared")));
                return;
            }
            runOnUiThread(() -> completeCamera(result));
        }, "nextgram-plugin-pick").start();
    }

    @Override
    protected void onDestroy() {
        if (pending != null && !pending.completed) {
            pending.completed = true;
            if (pending.audio != null) {
                pending.audio.complete(false);
            }
            if (pending.camera != null) {
                deleteOutput();
                pending.camera.complete(cancelled());
            }
            PENDING.remove(requestId);
        }
        super.onDestroy();
    }

    private void completeAudio(boolean granted) {
        if (pending == null || pending.completed) {
            finish();
            return;
        }
        pending.completed = true;
        if (pending.audio != null) {
            pending.audio.complete(granted);
        }
        PENDING.remove(requestId);
        finish();
    }

    private void completeCamera(CameraResult result) {
        if (pending == null || pending.completed) {
            deleteOutput();
            finish();
            return;
        }
        pending.completed = true;
        if (pending.camera != null) {
            pending.camera.complete(result);
        }
        PENDING.remove(requestId);
        finish();
    }

    private void deleteOutput() {
        if (pending != null && pending.output != null) {
            pending.output.delete();
        }
    }

    private static CameraResult cancelled() {
        CameraResult result = new CameraResult();
        result.cancelled = true;
        return result;
    }

    private static void scheduleTimeout(String id, Pending pending) {
        TIMEOUTS.postDelayed(() -> {
            if (!PENDING.remove(id, pending)) {
                return;
            }
            if (pending.completed) {
                delete(pending.output);
                return;
            }
            pending.completed = true;
            delete(pending.output);
            if (pending.audio != null) {
                pending.audio.completeExceptionally(
                        new IllegalStateException("E_UNSUPPORTED: microphone permission timed out"));
            }
            if (pending.camera != null) {
                CameraResult result = cancelled();
                result.errorCode = "E_CANCELLED";
                result.errorMessage = "Timed out waiting for a user action";
                pending.camera.complete(result);
            }
        }, REQUEST_TIMEOUT_MS);
    }

    private static void delete(File file) {
        if (file != null) {
            file.delete();
        }
    }

    private static CameraResult error(String code, String message) {
        CameraResult result = new CameraResult();
        result.errorCode = code;
        result.errorMessage = message;
        Log.w(TAG, message);
        return result;
    }

    private static final class Pending {

        CompletableFuture<Boolean> audio;
        CompletableFuture<CameraResult> camera;
        File output;
        long maxBytes;
        String[] mimeTypes;
        volatile boolean completed;
    }

    public static final class CameraResult {

        public String contentUri;
        public String displayName;
        public String mimeType;
        public long size;
        public boolean cancelled;
        public String errorCode;
        public String errorMessage;
    }
}
