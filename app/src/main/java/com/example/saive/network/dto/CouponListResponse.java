package com.example.saive.network.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class CouponListResponse {
    @SerializedName("success")
    private boolean success;
    
    @SerializedName("data")
    private List<MongoCoupon> data;

    public boolean isSuccess() { return success; }
    public List<MongoCoupon> getData() { return data; }

    public static class MongoCoupon {
        @SerializedName("Title")
        private String title;
        
        @SerializedName("Description")
        private String description;
        
        @SerializedName("Discount")
        private String discount;
        
        @SerializedName("ExpiryDate")
        private String expiryDate;
        
        @SerializedName("Code")
        private String code;
        
        @SerializedName("Status")
        private String status;
        
        @SerializedName("PointsRequired")
        private int pointsRequired;

        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public String getDiscount() { return discount; }
        public String getExpiryDate() { return expiryDate; }
        public String getCode() { return code; }
        public String getStatus() { return status; }
        public int getPointsRequired() { return pointsRequired; }
    }
}
