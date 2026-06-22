package com.example.saive.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.core.splashscreen.SplashScreen;

import com.example.saive.R;
import com.example.saive.base.BaseActivity;
import com.example.saive.databinding.ActivityLoginBinding;
import com.example.saive.network.ApiService;
import com.example.saive.network.RetrofitClient;
import com.example.saive.network.dto.LoginRequest;
import com.example.saive.network.dto.LoginResponse;
import com.example.saive.utils.DataManager;
import com.example.saive.utils.ImageUtils;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends BaseActivity {

    private ActivityLoginBinding binding;
    private int logoClickCount = 0;
    private long lastClickTime = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check login status early
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        boolean isLoggedIn = prefs.getBoolean("is_logged_in", false);
        boolean returnResult = getIntent().getBooleanExtra("return_result", false);

        if (isLoggedIn && !returnResult) {
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
            finish();
            return;
        }

        EdgeToEdge.enable(this);

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ImageUtils.setSafeImage(binding.ivLogo, R.drawable.saive_logo);

        binding.ivLogo.setOnClickListener(v -> {
            long currentTime = System.currentTimeMillis();
            if (currentTime - lastClickTime < 500) {
                logoClickCount++;
            } else {
                logoClickCount = 1;
            }
            lastClickTime = currentTime;

            if (logoClickCount >= 5) {
                logoClickCount = 0;
                Intent intent = new Intent(LoginActivity.this, AdminLoginActivity.class);
                startActivity(intent);
                Toast.makeText(this, getString(R.string.login_admin_unlocked), Toast.LENGTH_SHORT).show();
            }
        });

        ImageUtils.setSafeImage(binding.ivFbIcon, R.drawable.fbicon);
        ImageUtils.setSafeImage(binding.ivGgIcon, R.drawable.ggicon);

        if (getWindow() != null) {
            getWindow().setStatusBarColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorAuthBg));
            boolean isDarkMode = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                    == android.content.res.Configuration.UI_MODE_NIGHT_YES;
            if (isDarkMode) {
                getWindow().getDecorView().setSystemUiVisibility(
                        getWindow().getDecorView().getSystemUiVisibility() | android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                );
            } else {
                getWindow().getDecorView().setSystemUiVisibility(
                        getWindow().getDecorView().getSystemUiVisibility() & ~android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                );
            }
        }

        loadSavedCredentials();

        binding.btnLogin.setOnClickListener(v -> {
            if (validateInput()) {
                performLogin();
            }
        });

        binding.tvSignUpLink.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, SignupActivity.class)));

        binding.tvForgotPassword.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class));
            showCustomToast(getString(R.string.login_forgot_pwd_clicked));
        });
    }

    private boolean validateInput() {
        String email    = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            binding.etEmail.setError(getString(R.string.login_error_email_req));
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.setError(getString(R.string.login_error_email_invalid));
            return false;
        }
        if (TextUtils.isEmpty(password)) {
            binding.etPassword.setError(getString(R.string.login_error_pwd_req));
            return false;
        }
        return true;
    }

    private void loadSavedCredentials() {
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        if (prefs.getBoolean("remember_me", false)) {
            binding.etEmail.setText(prefs.getString("saved_email", ""));
            binding.etPassword.setText(prefs.getString("saved_password", ""));
            binding.cbRememberMe.setChecked(true);
        }
    }

    private void setLoading(boolean loading) {
        binding.btnLogin.setEnabled(!loading);
        binding.btnLogin.setAlpha(loading ? 0.6f : 1f);
    }

    // ──────────────────────────────────────────────────────────────────
    // ĐĂNG NHẬP QUA MONGODB SERVER (Retrofit)
    // ──────────────────────────────────────────────────────────────────
    private void performLogin() {
        String email    = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        // Kiểm tra tài khoản bị khóa (cache local)
        if (DataManager.getInstance(this).isUserBlocked(email)) {
            showCustomToast(getString(R.string.login_error_acc_blocked));
            return;
        }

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

                                if (!user.isActive()) {
                                    showCustomToast(getString(R.string.login_error_acc_blocked));
                                    return;
                                }

                                // Lưu thông tin user từ server
                                SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
                                SharedPreferences.Editor editor = prefs.edit();
                                editor.putBoolean("is_logged_in", true);
                                editor.putString("user_id",     user.getUserId()      != null ? user.getUserId()      : "");
                                editor.putString("user_email",  user.getEmail()       != null ? user.getEmail()       : email);
                                editor.putString("user_name",   user.getDisplayName() != null ? user.getDisplayName() : "");
                                editor.putString("user_role",   user.getRole()        != null ? user.getRole()        : "user");
                                editor.putString("user_avatar", user.getAvatarUrl()   != null ? user.getAvatarUrl()   : "");
                                editor.putString("user_phone",  user.getPhone()       != null ? user.getPhone()       : "");
                                // Đồng bộ DOB & Gender từ server (nếu đã cập nhật trước đó)
                                if (user.getDateOfBirth() != null && !user.getDateOfBirth().isEmpty()) {
                                    editor.putString("dob", user.getDateOfBirth());
                                }
                                if (user.getGender() != null && !user.getGender().isEmpty()) {
                                    editor.putString("gender", user.getGender());
                                }

                                if (binding.cbRememberMe.isChecked()) {
                                    editor.putBoolean("remember_me", true);
                                    editor.putString("saved_email",    email);
                                    editor.putString("saved_password", password);
                                } else {
                                    editor.putBoolean("remember_me", false);
                                    editor.remove("saved_email");
                                    editor.remove("saved_password");
                                }
                                editor.apply();

                                showCustomToast(getString(R.string.login_toast_success));

                                boolean returnResult = getIntent().getBooleanExtra("return_result", false);
                                if (returnResult) {
                                    setResult(RESULT_OK);
                                    finish();
                                } else {
                                    startActivity(new Intent(LoginActivity.this, MainActivity.class)
                                            .setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
                                    finish();
                                }

                            } else {
                                String err = body.getError();
                                showCustomToast(err != null ? err : "Email hoặc mật khẩu không đúng");
                            }

                        } else {
                            int code = response.code();
                            if (code == 401)      showCustomToast("Email hoặc mật khẩu không đúng");
                            else if (code == 403) showCustomToast(getString(R.string.login_error_acc_blocked));
                            else                  showCustomToast("Lỗi server (" + code + "). Vui lòng thử lại.");
                        }
                    }

                    @Override
                    public void onFailure(Call<LoginResponse> call, Throwable t) {
                        setLoading(false);
                        showCustomToast("Không kết nối được server. Đảm bảo server đang chạy tại cổng 3003.");
                    }
                });
    }
}