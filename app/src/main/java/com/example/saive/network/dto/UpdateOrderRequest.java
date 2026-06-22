package com.example.saive.network.dto;

import com.google.gson.annotations.SerializedName;

public class UpdateOrderRequest {
    @SerializedName("Status")
    private String status;

    public UpdateOrderRequest(String status) {
        this.status = status;
    }
}
