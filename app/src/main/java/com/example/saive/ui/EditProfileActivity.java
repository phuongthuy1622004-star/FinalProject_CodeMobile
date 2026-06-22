package com.example.saive.ui;

import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.saive.R;
import com.example.saive.adapters.BottomSheetOptionAdapter;
import com.example.saive.base.BaseActivity;
import com.example.saive.network.RetrofitClient;
import com.example.saive.network.dto.UpdateProfileRequest;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EditProfileActivity extends BaseActivity {

    private static final String USER_PREFS = "user_prefs";

    private ShapeableImageView ivAvatar;
    private TextView tvDob, tvGender;
    private android.widget.EditText etName;
    private Uri selectedImageUri = null;

    private final ActivityResultLauncher<String> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (Exception ignored) {
                    }

                    selectedImageUri = uri;

                    try {
                        com.example.saive.utils.ImageUtils.setSafeImage(ivAvatar, uri);
                    } catch (Exception ignored) {
                    }

                    getSharedPreferences(USER_PREFS, MODE_PRIVATE)
                            .edit()
                            .putString("avatar_uri", uri.toString())
                            .apply();
                }
            });

    @android.annotation.SuppressLint("InflateParams")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_profile);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.headerContainer), (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(),
                    sys.top + (int) (14 * getResources().getDisplayMetrics().density),
                    v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });

        ivAvatar = findViewById(R.id.ivAvatar);
        tvDob = findViewById(R.id.tvDob);
        tvGender = findViewById(R.id.tvGender);
        etName = findViewById(R.id.etName);

        try {
            com.example.saive.utils.ImageUtils.setSafeImage(ivAvatar, R.drawable.model1);
        } catch (Exception ignored) {
        }
        loadSavedData();

        // Back
        findViewById(R.id.btnBack).setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            finish();
        });

        // Save bottom — đồng bộ DOB/Gender lên server, sau đó finish
        findViewById(R.id.btnSaveProfile).setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            syncProfileToServer();
        });

        // Avatar
        android.view.View.OnClickListener openGallery = v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            pickImageLauncher.launch("image/*");
        };
        findViewById(R.id.btnEditAvatar).setOnClickListener(openGallery);
        findViewById(R.id.tvChangePhoto).setOnClickListener(openGallery);

        // ── MaterialDatePicker thay DatePickerDialog ──────
        findViewById(R.id.btnPickDob).setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);

            // Tính selection mặc định
            long selectedMs = System.currentTimeMillis();
            String saved = getSharedPreferences(USER_PREFS, MODE_PRIVATE).getString("dob", "");
            if (!saved.isEmpty()) {
                try {
                    String[] p = saved.split("/");
                    Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
                    cal.set(Integer.parseInt(p[2]),
                            Integer.parseInt(p[1]) - 1,
                            Integer.parseInt(p[0]), 0, 0, 0);
                    cal.set(Calendar.MILLISECOND, 0);
                    selectedMs = cal.getTimeInMillis();
                } catch (Exception ignored) {
                }
            }

            MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                    .setTitleText("Select Birthday")
                    .setSelection(selectedMs)
                    .build();

            picker.addOnPositiveButtonClickListener(selection -> {
                Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
                cal.setTimeInMillis(selection);
                String dob = String.format(java.util.Locale.ROOT, "%02d/%02d/%d",
                        cal.get(Calendar.DAY_OF_MONTH),
                        cal.get(Calendar.MONTH) + 1,
                        cal.get(Calendar.YEAR));

                // Cập nhật UI
                tvDob.setText(dob);
                tvDob.setTextColor(getColor(R.color.colorNoirBlack));

                // Lưu ngay
                getSharedPreferences(USER_PREFS, MODE_PRIVATE)
                        .edit()
                        .putString("dob", dob)
                        .apply();

                Toast.makeText(this, "Birthday saved: " + dob, Toast.LENGTH_SHORT).show();
            });

            picker.show(getSupportFragmentManager(), "DOB_PICKER");
        });

        // Gender Picker
        findViewById(R.id.btnPickGender).setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);

            List<String> options = Arrays.asList("Male", "Female", "Other", "Prefer not to say");
            String current = tvGender.getText().toString();

            BottomSheetDialog dialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
            android.view.View sheet = getLayoutInflater().inflate(R.layout.layout_bottom_sheet_menu, null);
            dialog.setContentView(sheet);

            ((TextView) sheet.findViewById(R.id.tvSheetTitle)).setText(getString(R.string.profile_gender));

            RecyclerView rv = sheet.findViewById(R.id.rvSheetOptions);
            rv.setLayoutManager(new LinearLayoutManager(this));
            rv.setAdapter(new BottomSheetOptionAdapter(options, current, option -> {
                tvGender.setText(option);
                tvGender.setTextColor(getColor(R.color.colorNoirBlack));

                getSharedPreferences(USER_PREFS, MODE_PRIVATE)
                        .edit()
                        .putString("gender", option)
                        .apply();

                dialog.dismiss();
            }));

            dialog.show();
        });
    }

    private void loadSavedData() {
        SharedPreferences prefs = getSharedPreferences(USER_PREFS, MODE_PRIVATE);

        String name = prefs.getString("user_name", "");
        if (!name.isEmpty()) {
            etName.setText(name);
        }

        String dob = prefs.getString("dob", "");
        if (!dob.isEmpty()) {
            tvDob.setText(dob);
            tvDob.setTextColor(getColor(R.color.colorNoirBlack));
        }

        String gender = prefs.getString("gender", "");
        if (!gender.isEmpty()) {
            tvGender.setText(gender);
            tvGender.setTextColor(getColor(R.color.colorNoirBlack));
        }

        String avatarUri = prefs.getString("avatar_uri", "");
        if (!avatarUri.isEmpty()) {
            try {
                Uri uri = Uri.parse(avatarUri);
                com.example.saive.utils.ImageUtils.setSafeImage(ivAvatar, uri);
            } catch (Exception ignored) {
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // Đồng bộ DOB & Gender lên server qua PUT /users/{userId}
    // ─────────────────────────────────────────────────────────
    private void syncProfileToServer() {
        SharedPreferences prefs = getSharedPreferences(USER_PREFS, MODE_PRIVATE);
        String userId = prefs.getString("user_id", "");

        if (userId.isEmpty()) {
            // Người dùng chưa đăng nhập → chỉ lưu local
            Toast.makeText(this, "Đã lưu thông tin!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String dob = prefs.getString("dob", "");
        String gender = prefs.getString("gender", "");
        String name = etName.getText().toString().trim();
        String phone = prefs.getString("user_phone", "");

        // Save name to prefs so ProfileActivity sees it
        prefs.edit().putString("user_name", name).apply();

        UpdateProfileRequest request = new UpdateProfileRequest(dob, gender, name, phone);

        // Disable nút để tránh double-tap
        findViewById(R.id.btnSaveProfile).setEnabled(false);

        RetrofitClient.getInstance().getApiService()
                .updateProfile(userId, request)
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        findViewById(R.id.btnSaveProfile).setEnabled(true);
                        if (response.isSuccessful()) {
                            Toast.makeText(EditProfileActivity.this,
                                    "Cập nhật hồ sơ thành công!", Toast.LENGTH_SHORT).show();
                        } else {
                            // Server trả lỗi nhưng dữ liệu đã lưu local
                            Toast.makeText(EditProfileActivity.this,
                                    "Đã lưu cục bộ (server: " + response.code() + ")", Toast.LENGTH_SHORT).show();
                        }
                        finish();
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        findViewById(R.id.btnSaveProfile).setEnabled(true);
                        // Không có mạng → vẫn lưu local, thông báo người dùng
                        Toast.makeText(EditProfileActivity.this,
                                "Đã lưu cục bộ (không có kết nối mạng)", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }

    protected void navigateToMain(String sectionExtra) {
    }
}