package com.example.saive.network.dto;

import com.google.gson.annotations.SerializedName;

/**
 * Request body cho PUT /users/{userId}
 * Cập nhật thông tin hồ sơ người dùng (ngày sinh, giới tính, tên hiển thị, số điện thoại)
 */
public class UpdateProfileRequest {

    @SerializedName("DateOfBirth")
    private String dateOfBirth;

    @SerializedName("Gender")
    private String gender;

    @SerializedName("DisplayName")
    private String displayName;

    @SerializedName("Phone")
    private String phone;

    public UpdateProfileRequest(String dateOfBirth, String gender, String displayName, String phone) {
        this.dateOfBirth = dateOfBirth;
        this.gender      = gender;
        this.displayName = displayName;
        this.phone       = phone;
    }

    // Getters (for Gson serialization)
    public String getDateOfBirth() { return dateOfBirth; }
    public String getGender()      { return gender; }
    public String getDisplayName() { return displayName; }
    public String getPhone()       { return phone; }
}
