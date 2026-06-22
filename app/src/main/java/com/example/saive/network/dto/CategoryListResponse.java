package com.example.saive.network.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Response từ GET /categories
 * Server trả về: { "data": [ { "CategoryId": "...", "CategoryName": "..." } ] }
 */
public class CategoryListResponse {

    @SerializedName("data")
    private List<MongoCategory> data;

    public List<MongoCategory> getData() { return data; }

    public static class MongoCategory {
        @SerializedName(value="CategoryId", alternate={"_id", "id"})
        private String categoryId;

        @SerializedName("CategoryName")
        private String categoryName;

        @SerializedName("Description")
        private String description;

        public String getCategoryId()   { return categoryId; }
        public String getCategoryName() { return categoryName; }
        public String getDescription()  { return description; }

        /** Trả về tên chuẩn hoá (lowercase) để so sánh với category local */
        public String getNormalizedName() {
            return categoryName != null ? categoryName.toLowerCase() : "";
        }
    }
}
