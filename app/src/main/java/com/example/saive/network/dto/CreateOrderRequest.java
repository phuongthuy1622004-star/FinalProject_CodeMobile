package com.example.saive.network.dto;

import com.example.saive.models.OrderItem;
import com.google.gson.annotations.SerializedName;
import java.util.List;

public class CreateOrderRequest {
    @SerializedName("UserId")
    private String userId;
    @SerializedName("FullName")
    private String fullName;
    @SerializedName("Phone")
    private String phone;
    @SerializedName("Email")
    private String email;
    @SerializedName("ShippingAddress")
    private String shippingAddress;
    @SerializedName("PaymentMethod")
    private String paymentMethod;
    @SerializedName("Note")
    private String note;
    @SerializedName("Items")
    private List<OrderItemDto> items;
    @SerializedName("TotalAmount")
    private double totalAmount;
    @SerializedName("SubTotal")
    private double subTotal;
    @SerializedName("ShippingFee")
    private double shippingFee;

    public CreateOrderRequest(String userId, String fullName, String phone, String email, String shippingAddress, String paymentMethod, List<OrderItemDto> items, double totalAmount) {
        this.userId = userId;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.shippingAddress = shippingAddress;
        this.paymentMethod = paymentMethod;
        this.items = items;
        this.totalAmount = totalAmount;
        this.subTotal = totalAmount; // simplify
        this.shippingFee = 0;
        this.note = "";
    }

    public static class OrderItemDto {
        @SerializedName("productName")
        private String productName;
        @SerializedName("quantity")
        private int quantity;
        @SerializedName("price")
        private double price;

        public OrderItemDto(String productName, int quantity, double price) {
            this.productName = productName;
            this.quantity = quantity;
            this.price = price;
        }
    }
}
