package com.example.cameragallery;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_CAMERA_PERMISSION = 101;
    private static final int REQ_STORAGE_PERMISSION = 102;
    private static final int REQ_IMAGE_CAPTURE = 103;
    private static final int REQ_PICK_FOLDER = 104;

    private static final String FILE_PROVIDER_AUTHORITY = "com.example.cameragallery.fileprovider";

    static final String PREFS_NAME = "CameraGalleryPrefs";
    static final String KEY_FOLDER_PATH = "selectedFolderPath";

    private Button btnCapture, btnChooseFolder;
    private TextView tvSelectedFolder;

    private File captureFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnCapture = findViewById(R.id.btnCapture);
        btnChooseFolder = findViewById(R.id.btnChooseFolder);
        tvSelectedFolder = findViewById(R.id.tvSelectedFolder);

        refreshFolderLabel();

        btnCapture.setOnClickListener(v -> checkCameraPermissionAndCapture());
        btnChooseFolder.setOnClickListener(v -> checkStoragePermissionAndPickFolder());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshFolderLabel();
    }

    private void checkCameraPermissionAndCapture() {
        String[] needed = permissionsNeededForCamera();

        boolean allGranted = true;
        for (String perm : needed) {
            if (ContextCompat.checkSelfPermission(this, perm)
                    != PackageManager.PERMISSION_GRANTED) {
                allGranted = false;
                break;
            }
        }

        if (allGranted) {
            launchCamera();
        } else {
            ActivityCompat.requestPermissions(this, needed, REQ_CAMERA_PERMISSION);
        }
    }

    private String[] permissionsNeededForCamera() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return new String[]{Manifest.permission.CAMERA, Manifest.permission.READ_MEDIA_IMAGES};
        } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            return new String[]{Manifest.permission.CAMERA, Manifest.permission.WRITE_EXTERNAL_STORAGE};
        } else {
            return new String[]{Manifest.permission.CAMERA};
        }
    }

    private void launchCamera() {
        File saveDir = getSaveDirectory();
        if (!saveDir.exists()) saveDir.mkdirs();

        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                .format(new Date());
        String fileName = "IMG_" + timeStamp + ".jpg";

        captureFile = new File(saveDir, fileName);

        Uri photoUri = FileProvider.getUriForFile(
                this,
                FILE_PROVIDER_AUTHORITY,
                captureFile
        );

        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        cameraIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
        cameraIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        cameraIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        if (cameraIntent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(cameraIntent, REQ_IMAGE_CAPTURE);
        } else {
            showToast("No camera app found");
        }
    }

    private File getSaveDirectory() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String savedPath = prefs.getString(KEY_FOLDER_PATH, null);

        if (savedPath != null) {
            File dir = new File(savedPath);
            if (dir.exists() && dir.isDirectory()) return dir;
        }

        File fallback = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (fallback == null) fallback = new File(getCacheDir(), "photos");

        return fallback;
    }

    private void checkStoragePermissionAndPickFolder() {
        String permission = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ContextCompat.checkSelfPermission(this, permission)
                == PackageManager.PERMISSION_GRANTED) {
            pickFolder();
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{permission}, REQ_STORAGE_PERMISSION);
        }
    }

    private void pickFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQ_PICK_FOLDER);
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQ_IMAGE_CAPTURE) {
            if (resultCode == RESULT_OK) {
                if (captureFile != null && captureFile.exists()) {
                    scanFile(captureFile);
                    showToast("Saved: " + captureFile.getName());
                } else {
                    showToast("Save failed");
                }
            } else {
                if (captureFile != null && captureFile.exists()) captureFile.delete();
                captureFile = null;
                showToast("Cancelled");
            }
        }

        if (requestCode == REQ_PICK_FOLDER && resultCode == RESULT_OK && data != null) {
            Uri treeUri = data.getData();
            if (treeUri != null) {
                getContentResolver().takePersistableUriPermission(
                        treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);

                String folderPath = uriToPath(treeUri);

                if (folderPath != null) {
                    getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                            .edit()
                            .putString(KEY_FOLDER_PATH, folderPath)
                            .apply();

                    refreshFolderLabel();
                    openGallery(folderPath);
                } else {
                    showToast("Invalid folder");
                }
            }
        }
    }

    private String uriToPath(Uri treeUri) {
        try {
            String docId = android.provider.DocumentsContract.getTreeDocumentId(treeUri);

            if (docId != null && docId.startsWith("primary:")) {
                String relativePath = docId.substring("primary:".length());
                String fullPath = Environment.getExternalStorageDirectory().getAbsolutePath();

                return relativePath.isEmpty()
                        ? fullPath
                        : fullPath + "/" + relativePath;
            }

            return null;

        } catch (Exception e) {
            return null;
        }
    }
    private void openGallery(String folderPath) {
        Intent intent = new Intent(this, GalleryActivity.class);
        intent.putExtra(GalleryActivity.EXTRA_FOLDER_PATH, folderPath);
        startActivity(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        boolean allGranted = grantResults.length > 0;
        for (int r : grantResults) {
            if (r != PackageManager.PERMISSION_GRANTED) allGranted = false;
        }

        if (requestCode == REQ_CAMERA_PERMISSION) {
            if (allGranted) launchCamera();
            else showToast("Camera permission required");
        } else if (requestCode == REQ_STORAGE_PERMISSION) {
            if (allGranted) pickFolder();
            else showToast("Storage permission required");
        }
    }

    private void refreshFolderLabel() {
        String path = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getString(KEY_FOLDER_PATH, null);
        tvSelectedFolder.setText(path != null ? path : "No folder selected");
    }

    private void scanFile(File file) {
        Intent scanIntent = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE);
        scanIntent.setData(Uri.fromFile(file));
        sendBroadcast(scanIntent);
    }

    private void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}