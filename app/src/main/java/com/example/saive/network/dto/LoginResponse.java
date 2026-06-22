package com.example.saive.network.dto;

import com.google.gson.annotations.SerializedName;

/**
 * Response từ POST /users/login
 * Server trả về:
 * { "success": true, "user": { "UserId": "...", "Email": "...", ... } }
 */
public class LoginResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("error")
    private String error;

    @SerializedName("user")
    private UserData user;

    public boolean isSuccess() { return success; }
    public String getError()   { return error; }
    public UserData getUser()  { return user; }

    public static class UserData {
        @SerializedName(value="UserId", alternate={"_id", "id"})
        private String userId;

        @SerializedName("Email")
        private String email;

        @SerializedName("DisplayName")
        private String displayName;

        @SerializedName("Role")
        private String role;

        @SerializedName("AvatarUrl")
        private String avatarUrl;

        @SerializedName("Phone")
        private String phone;

        @SerializedName("IsActive")
        private boolean isActive;

        @SerializedName("DateOfBirth")
        private String dateOfBirth;

        @SerializedName("Gender")
        private String gender;

        public String getUserId()      { return userId; }
        public String getEmail()       { return email; }
        public String getDisplayName() { return displayName; }
        public String getRole()        { return role; }
        public String getAvatarUrl()   { return avatarUrl; }
        public String getPhone()       { return phone; }
        public boolean isActive()      { return isActive; }
        public String getDateOfBirth() { return dateOfBirth; }
        public String getGender()      { return gender; }
    }
}
