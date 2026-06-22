package com.example.saive.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;

import com.example.saive.R;
import com.example.saive.base.BaseActivity;
import com.example.saive.network.RetrofitClient;
import com.example.saive.network.dto.LoginRequest;
import com.example.saive.network.dto.LoginResponse;
import com.example.saive.utils.ImageUtils;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Màn hình đăng nhập Admin — gọi POST /users/login và kiểm tra Role == "admin".
 * Mở ẩn bằng cách bấm logo 5 lần ở màn Login.
 */
public class AdminLoginActivity extends BaseActivity {

    private EditText etEmail, etPassword;
    private View loadingOverlay;
    private View btnLoginAdmin;
    private int logoClickCount = 0;
    private long lastClickTime = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_login);

        if (getWindow() != null) {
            getWindow().setStatusBarColor(getResources().getColor(R.color.colorMaroon));
        }

        etEmail       = findViewById(R.id.etEmail);
        etPassword    = findViewById(R.id.etPassword);
        loadingOverlay = findViewById(R.id.loadingOverlay);
        btnLoginAdmin  = findViewById(R.id.btnLoginAdmin);

        if (btnLoginAdmin != null) {
            btnLoginAdmin.setOnClickListener(v -> {
                String email    = etEmail.getText().toString().trim();
                String password = etPassword.getText().toString().trim();
                if (email.isEmpty() || password.isEmpty()) {
                    Toast.makeText(this, "Vui lòng nhập Email và Mật khẩu", Toast.LENGTH_SHORT).show();
                    return;
                }
                performAdminLogin(email, password);
            });
        }

        View ivLogoView = findViewById(R.id.ivLogo);
        if (ivLogoView instanceof ImageView) {
            ImageUtils.setSafeImage((ImageView) ivLogoView, R.drawable.saive_logo);
        }

        if (ivLogoView != null) {
            ivLogoView.setOnClickListener(v -> {
                long currentTime = System.currentTimeMillis();
                if (currentTime - lastClickTime > 2000) logoClickCount = 0;
                lastClickTime = currentTime;
                logoClickCount++;
                if (logoClickCount == 5) {
                    logoClickCount = 0;
                    Intent intent = new Intent(AdminLoginActivity.this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                    finish();
                }
            });
        }

        ImageView ivFbIcon = findViewById(R.id.ivFbIcon);
        ImageView ivGgIcon = findViewById(R.id.ivGgIcon);
        ImageUtils.setSafeImage(ivFbIcon, R.drawable.fbicon);
        ImageUtils.setSafeImage(ivGgIcon, R.drawable.ggicon);
    }

    private void setLoading(boolean loading) {
        if (loadingOverlay != null)
            loadingOverlay.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (btnLoginAdmin != null)
            btnLoginAdmin.setEnabled(!loading);
    }

    // ──────────────────────────────────────────────────────────────────
    // ĐĂNG NHẬP ADMIN QUA MONGODB SERVER (Retrofit)
    // ──────────────────────────────────────────────────────────────────
    private void performAdminLogin(String email, String password) {
        setLoading(true);

        RetrofitClient.getInstance().getApiService()
                .login(new LoginRequest(email, password))
                .enqueue(new Callback<LoginResponse>() {
                    @Override
                    public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                        setLoading(false);

                        if (response.isSuccessful() && response.body() != null) {
                            LoginResponse body = response.body();
                            if (body.isSuccess() && body.getUser() != null) {
                                LoginResponse.UserData user = body.getUser();

                                // Kiểm tra quyền admin
                                if ("admin".equalsIgnoreCase(user.getRole())) {
                                    // Đăng nhập admin thành công
                                    Toast.makeText(AdminLoginActivity.this,
                                            "Chào mừng Admin: " + user.getDisplayName(), Toast.LENGTH_SHORT).show();
                                    Intent intent = new Intent(AdminLoginActivity.this, AdminActivity.class);
                                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                    finish();
                                } else {
                                    // Tài khoản tồn tại nhưng không phải admin
                                    Toast.makeText(AdminLoginActivity.this,
                                            "Tài khoản này không có quyền Admin", Toast.LENGTH_SHORT).show();
                                }
                            } else {
                                String err = body.getError();
                                Toast.makeText(AdminLoginActivity.this,
                                        err != null ? err : "Email hoặc mật khẩu không đúng", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            int code = response.code();
                            if (code == 401) {
                                Toast.makeText(AdminLoginActivity.this,
                                        "Email hoặc mật khẩu không đúng", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(AdminLoginActivity.this,
                                        "Lỗi server (" + code + ")", Toast.LENGTH_SHORT).show();
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<LoginResponse> call, Throwable t) {
                        setLoading(false);
                        Toast.makeText(AdminLoginActivity.this,
                                "Không kết nối được server. Kiểm tra server tại cổng 3003.", Toast.LENGTH_LONG).show();
                    }
                });
    }
}