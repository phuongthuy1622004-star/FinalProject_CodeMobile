package com.example.saive.network.dto;

import com.google.gson.annotations.SerializedName;

/** Response từ POST /users (đăng ký thành công) */
public class RegisterResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("error")
    private String error;

    @SerializedName("user")
    private LoginResponse.UserData user;

    public boolean isSuccess() { return success; }
    public String getError()   { return error; }
    public LoginResponse.UserData getUser() { return user; }
}
