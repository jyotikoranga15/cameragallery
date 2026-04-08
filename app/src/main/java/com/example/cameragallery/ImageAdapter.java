package com.example.cameragallery;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.List;

public class ImageAdapter extends RecyclerView.Adapter<ImageAdapter.ImageViewHolder> {

    public interface OnImageClickListener {
        void onImageClick(File imageFile, int position);
    }

    private final Context context;
    private final List<File> imageFiles;
    private final OnImageClickListener listener;

    public ImageAdapter(Context context, List<File> imageFiles, OnImageClickListener listener) {
        this.context = context;
        this.imageFiles = imageFiles;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_image, parent, false);
        return new ImageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
        File file = imageFiles.get(position);

        holder.imgThumbnail.setImageURI(Uri.fromFile(file));

        if (holder.imgThumbnail.getDrawable() == null) {
            holder.imgThumbnail.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onImageClick(file, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return imageFiles.size();
    }

    public void removeItem(int position) {
        imageFiles.remove(position);
        notifyItemRemoved(position);
        notifyItemRangeChanged(position, imageFiles.size());
    }

    static class ImageViewHolder extends RecyclerView.ViewHolder {
        ImageView imgThumbnail;

        ImageViewHolder(@NonNull View itemView) {
            super(itemView);
            imgThumbnail = itemView.findViewById(R.id.imgThumbnail);
        }
    }
}