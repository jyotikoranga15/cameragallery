package com.example.cameragallery;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class GalleryActivity extends AppCompatActivity
        implements ImageAdapter.OnImageClickListener {

    public static final String EXTRA_FOLDER_PATH = "folderPath";
    private static final int REQ_IMAGE_DETAIL = 201;
    public static final String EXTRA_DELETED_POSITION = "deletedPosition";

    private RecyclerView recyclerView;
    private TextView tvEmpty;

    private ImageAdapter adapter;
    private List<File> imageFiles = new ArrayList<>();
    private String folderPath;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gallery);

        recyclerView = findViewById(R.id.recyclerViewGallery);
        tvEmpty = findViewById(R.id.tvEmpty);

        folderPath = getIntent().getStringExtra(EXTRA_FOLDER_PATH);

        if (folderPath == null) {
            folderPath = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE)
                    .getString(MainActivity.KEY_FOLDER_PATH, null);
        }

        if (folderPath != null) {
            setTitle("Gallery — " + new File(folderPath).getName());
        }

        recyclerView.setLayoutManager(new GridLayoutManager(this, 3));

        adapter = new ImageAdapter(this, imageFiles, this);
        recyclerView.setAdapter(adapter);

        loadImagesFromFolder();
    }

    private void loadImagesFromFolder() {
        imageFiles.clear();

        if (folderPath == null) {
            showEmpty("No folder selected");
            return;
        }

        File folder = new File(folderPath);

        if (!folder.exists() || !folder.isDirectory()) {
            showEmpty("Folder not found");
            return;
        }

        File[] files = folder.listFiles(file ->
                file.isFile() && isImageFile(file.getName()));

        if (files == null) {
            showEmpty("Access denied or unsupported folder");
            return;
        }

        if (files.length == 0) {
            showEmpty("No images found");
            return;
        }

        Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));

        imageFiles.addAll(Arrays.asList(files));

        adapter.notifyDataSetChanged();

        tvEmpty.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);
    }

    private boolean isImageFile(String name) {
        String lower = name.toLowerCase();
        return lower.endsWith(".jpg")
                || lower.endsWith(".jpeg")
                || lower.endsWith(".png")
                || lower.endsWith(".gif")
                || lower.endsWith(".bmp")
                || lower.endsWith(".webp");
    }

    private void showEmpty(String message) {
        tvEmpty.setText(message);
        tvEmpty.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
    }


    @Override
    public void onImageClick(File imageFile, int position) {
        android.widget.Toast.makeText(this, "Clicked", android.widget.Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, ImageDetailActivity.class);
        intent.putExtra(ImageDetailActivity.EXTRA_IMAGE_PATH, imageFile.getAbsolutePath());
        intent.putExtra(ImageDetailActivity.EXTRA_IMAGE_POSITION, position);
        startActivityForResult(intent, REQ_IMAGE_DETAIL);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQ_IMAGE_DETAIL && resultCode == RESULT_OK && data != null) {
            int deletedPosition = data.getIntExtra(EXTRA_DELETED_POSITION, -1);

            if (deletedPosition >= 0 && deletedPosition < imageFiles.size()) {
                adapter.removeItem(deletedPosition);

                if (imageFiles.isEmpty()) {
                    showEmpty("No images found");
                }
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadImagesFromFolder();
    }
}
