package com.example.saive.network.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Response từ GET /products
 * Server trả về: { "data": [ { ProductId, ProductName, Price, ... } ] }
 */
public class ProductListResponse {

    @SerializedName("data")
    private List<MongoProduct> data;

    public List<MongoProduct> getData() { return data; }

    public static class MongoProduct {
        @SerializedName(value="ProductId", alternate={"_id", "id"})
        private String productId;

        @SerializedName("ProductName")
        private String productName;

        @SerializedName("Price")
        private double price;

        @SerializedName("OriginalPrice")
        private double originalPrice;

        @SerializedName("Images")
        private List<String> images;

        @SerializedName("CategoryId")
        private String categoryId;

        @SerializedName("CategoryName")
        private String categoryName;

        @SerializedName("Description")
        private String description;

        @SerializedName("StockQuantity")
        private int stockQuantity;

        @SerializedName("IsActive")
        private Boolean isActive;

        @SerializedName("IsFeatured")
        private Boolean isFeatured;

        @SerializedName("CreatedAt")
        private String createdAt;

        public String getProductId()    { return productId; }
        public String getProductName()  { return productName; }
        public double getPrice()        { return price; }
        public double getOriginalPrice(){ return originalPrice; }
        public List<String> getImages() { return images; }
        public String getCategoryId()   { return categoryId; }
        public String getCategoryName() { return categoryName; }
        public String getDescription()  { return description; }
        public int getStockQuantity()   { return stockQuantity; }
        public boolean isActive()       { return isActive == null ? true : isActive; }
        public boolean isFeatured()     { return isFeatured == null ? false : isFeatured; }
        public String getCreatedAt()    { return createdAt; }

        /**
         * Trả về tên category để dùng cho filter:
         * Ưu tiên CategoryName (nếu server trả về), fallback về CategoryId.
         */
        public String getCategoryKey() {
            if (categoryName != null && !categoryName.isEmpty()) return categoryName.toLowerCase();
            return categoryId != null ? categoryId : "other";
        }

        /** Lấy URL ảnh đầu tiên, hoặc null nếu không có */
        public String getFirstImageUrl() {
            if (images != null && !images.isEmpty()) {
                return images.get(0);
            }
            return null;
        }

        /** Format giá thành chuỗi tiếng Việt */
        public String getFormattedPrice() {
            return String.format("%,.0f ₫", price).replace(",", ".");
        }

        public String getFormattedOriginalPrice() {
            if (originalPrice > 0 && originalPrice != price) {
                return String.format("%,.0f ₫", originalPrice).replace(",", ".");
            }
            return null;
        }
    }
}
