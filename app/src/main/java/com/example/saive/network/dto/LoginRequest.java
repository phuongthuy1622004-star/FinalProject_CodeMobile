package com.example.saive.network.dto;

import com.google.gson.annotations.SerializedName;

/** Request body cho POST /users/login */
public class LoginRequest {

    @SerializedName("email")
    private String email;

    @SerializedName("password")
    private String password;

    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }
}
