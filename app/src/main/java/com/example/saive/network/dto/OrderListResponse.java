package com.example.saive.network.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class OrderListResponse {
    @SerializedName("data")
    private List<MongoOrder> data;

    public List<MongoOrder> getData() {
        return data;
    }

    public static class MongoOrder {
        @SerializedName(value = "OrderId", alternate = { "_id", "id" })
        private String orderId;
        @SerializedName("FullName")
        private String fullName;
        @SerializedName("Phone")
        private String phone;
        @SerializedName("Email")
        private String email;
        @SerializedName("ShippingAddress")
        private String shippingAddress;
        @SerializedName("Status")
        private String status;
        @SerializedName("TotalAmount")
        private double totalAmount;
        @SerializedName("PaymentMethod")
        private String paymentMethod;
        @SerializedName("CreatedAt")
        private String createdAt;
        @SerializedName("Items")
        private List<MongoOrderItem> items;

        public String getOrderId() {
            return orderId;
        }

        public String getFullName() {
            return fullName;
        }

        public String getPhone() {
            return phone;
        }

        public String getEmail() {
            return email;
        }

        public String getShippingAddress() {
            return shippingAddress;
        }

        public String getStatus() {
            return status;
        }

        public double getTotalAmount() {
            return totalAmount;
        }

        public String getPaymentMethod() {
            return paymentMethod;
        }

        public String getCreatedAt() {
            return createdAt;
        }

        public List<MongoOrderItem> getItems() {
            return items;
        }
    }

    public static class MongoOrderItem {
        @SerializedName("productName")
        private String productName;
        @SerializedName("quantity")
        private int quantity;
        @SerializedName("price")
        private double price;
        @SerializedName("imageUrl")
        private String imageUrl;

        public String getProductName() {
            return productName;
        }

        public int getQuantity() {
            return quantity;
        }

        public double getPrice() {
            return price;
        }

        public String getImageUrl() {
            return imageUrl;
        }
    }
}
