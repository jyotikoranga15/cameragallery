package com.example.cameragallery;

import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.Intent;
import androidx.exifinterface.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ImageDetailActivity extends AppCompatActivity {

    public static final String EXTRA_IMAGE_PATH = "imagePath";
    public static final String EXTRA_IMAGE_POSITION = "imagePosition";

    private ImageView imgDetail;
    private TextView tvImageName, tvFilePath, tvFileSize, tvDate;

    private File imageFile;
    private int imagePosition;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_detail);

        imgDetail = findViewById(R.id.imgDetail);
        tvImageName = findViewById(R.id.tvImageName);
        tvFilePath = findViewById(R.id.tvFilePath);
        tvFileSize = findViewById(R.id.tvFileSize);
        tvDate = findViewById(R.id.tvDate);
        Button btnDelete = findViewById(R.id.btnDelete);

        String imagePath = getIntent().getStringExtra(EXTRA_IMAGE_PATH);
        imagePosition = getIntent().getIntExtra(EXTRA_IMAGE_POSITION, -1);

        if (imagePath == null) {
            finish();
            return;
        }

        imageFile = new File(imagePath);

        if (!imageFile.exists()) {
            finish();
            return;
        }

        displayImage();
        displayMetadata();

        btnDelete.setOnClickListener(v -> showDeleteDialog());
    }

    private void displayImage() {
        imgDetail.setImageURI(Uri.fromFile(imageFile));
    }

    private void displayMetadata() {
        tvImageName.setText(imageFile.getName());
        tvFilePath.setText(imageFile.getAbsolutePath());
        tvFileSize.setText(formatSize(imageFile.length()));
        tvDate.setText(getDateString());
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        else if (bytes < 1024 * 1024)
            return String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0);
        else
            return String.format(Locale.getDefault(), "%.2f MB", bytes / (1024.0 * 1024.0));
    }

    private String getDateString() {
        if (imageFile.getName().toLowerCase().matches(".*\\.(jpg|jpeg|webp)")) {
            try {
                ExifInterface exif = new ExifInterface(imageFile.getAbsolutePath());
                String exifDate = exif.getAttribute(ExifInterface.TAG_DATETIME);

                if (exifDate != null) {
                    SimpleDateFormat exifFormat =
                            new SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.getDefault());
                    Date date = exifFormat.parse(exifDate);

                    if (date != null) {
                        return new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                                .format(date) + " (EXIF)";
                    }
                }
            } catch (Exception ignored) {}
        }

        return new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                .format(new Date(imageFile.lastModified())) + " (file)";
    }

    private void showDeleteDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Image")
                .setMessage("Delete " + imageFile.getName() + "?")
                .setPositiveButton("Delete", (d, w) -> deleteImage())
                .setNegativeButton("Cancel", (d, w) -> d.dismiss())
                .show();
    }

    private void deleteImage() {
        if (imageFile.delete()) {
            notifyMediaStore();
            Intent result = new Intent();
            result.putExtra(GalleryActivity.EXTRA_DELETED_POSITION, imagePosition);
            setResult(RESULT_OK, result);
            finish();
        } else {
            Toast.makeText(this, "Delete failed", Toast.LENGTH_SHORT).show();
        }
    }

    private void notifyMediaStore() {
        try {
            ContentResolver cr = getContentResolver();
            cr.delete(
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    android.provider.MediaStore.Images.Media.DATA + "=?",
                    new String[]{imageFile.getAbsolutePath()}
            );
        } catch (Exception ignored) {}
    }
}
