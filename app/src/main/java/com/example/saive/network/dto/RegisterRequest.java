package com.example.saive.network.dto;

import com.google.gson.annotations.SerializedName;

/** Request body cho POST /users (đăng ký tài khoản mới) */
public class RegisterRequest {

    @SerializedName("Email")
    private String email;

    @SerializedName("Password")
    private String password;

    @SerializedName("DisplayName")
    private String displayName;

    @SerializedName("Phone")
    private String phone;

    @SerializedName("Role")
    private String role;

    public RegisterRequest(String email, String password, String displayName, String phone) {
        this.email       = email;
        this.password    = password;
        this.displayName = displayName;
        this.phone       = phone;
        this.role        = "user"; // Mặc định người dùng thường
    }
}
