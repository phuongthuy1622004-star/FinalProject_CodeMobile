package com.example.saive.utils;

import android.content.Context;
import android.net.Uri;
import android.widget.ImageView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.saive.R;
import com.example.saive.network.ApiConstants;

public class ImageUtils {

    /**
     * Set image from resource ID using Glide for better memory management.
     */
    public static void setSafeImage(ImageView imageView, int resId) {
        if (imageView == null) return;
        
        Context context = imageView.getContext();
        int safeResId = (resId != 0) ? resId : R.drawable.model1;

        Glide.with(context)
                .load(safeResId)
                .placeholder(R.drawable.model1)
                .error(R.drawable.model1)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(imageView);
    }

    /**
     * Set image from Uri using Glide.
     */
    public static void setSafeImage(ImageView imageView, Uri uri) {
        if (imageView == null) return;
        
        Context context = imageView.getContext();
        Object loadTarget = (uri != null) ? uri : R.drawable.model1;

        Glide.with(context)
                .load(loadTarget)
                .placeholder(R.drawable.model1)
                .error(R.drawable.model1)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(imageView);
    }

    /**
     * Set image from URL or fallback to Resource ID.
     */
    public static void setSafeImage(ImageView imageView, String imageUrl, int fallbackResId) {
        if (imageView == null) return;

        Context context = imageView.getContext();
        int safeFallback = (fallbackResId != 0) ? fallbackResId : R.drawable.model1;

        if (imageUrl == null || imageUrl.isEmpty() || imageUrl.equalsIgnoreCase("null")) {
            setSafeImage(imageView, safeFallback);
            return;
        }

        // Format URL if it's a relative path from server
        String finalUrl = imageUrl;
        if (!imageUrl.startsWith("http") && !imageUrl.startsWith("res://")) {
            String baseUrl = ApiConstants.BASE_URL;
            if (baseUrl.endsWith("/") && imageUrl.startsWith("/")) {
                finalUrl = baseUrl + imageUrl.substring(1);
            } else if (!baseUrl.endsWith("/") && !imageUrl.startsWith("/")) {
                finalUrl = baseUrl + "/" + imageUrl;
            } else {
                finalUrl = baseUrl + imageUrl;
            }
        }

        // Handle res:// scheme
        if (finalUrl.startsWith("res://")) {
            try {
                String resName = finalUrl.replace("res://", "");
                int resId = 0;
                if (resName.contains("mipmap/")) {
                    resId = context.getResources().getIdentifier(
                            resName.replace("mipmap/", ""), "mipmap", context.getPackageName());
                } else if (resName.contains("drawable/")) {
                    resId = context.getResources().getIdentifier(
                            resName.replace("drawable/", ""), "drawable", context.getPackageName());
                }
                if (resId != 0) {
                    setSafeImage(imageView, resId);
                    return;
                }
            } catch (Exception ignored) {}
        }

        Glide.with(context)
                .load(finalUrl)
                .placeholder(R.drawable.model1)
                .error(safeFallback)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .centerInside()
                .into(imageView);
    }
}
