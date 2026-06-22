package com.example.saive.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.example.saive.base.BaseActivity;
import com.example.saive.R;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.saive.adapters.BottomSheetOptionAdapter;
import android.widget.TextView;
import java.util.Arrays;
import java.util.List;
import android.content.SharedPreferences;
import android.widget.ImageView;

public class AdminActivity extends BaseActivity implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawerLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        updateStatusBar();
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin);

        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    Toast.makeText(AdminActivity.this, R.string.admin_logout_confirm, Toast.LENGTH_SHORT).show();
                }
            }
        });

        setupWindowInsets();
        
        ImageView ivAdmin = findViewById(R.id.ivAdminAvatar);
        if (ivAdmin != null) {
            com.example.saive.utils.ImageUtils.setSafeImage(ivAdmin, R.drawable.model1);
        }

        View headerView = navigationView.getHeaderView(0);
        if (headerView != null) {
            ImageView ivNavHeaderAvatar = headerView.findViewById(R.id.ivNavHeaderAvatar);
            if (ivNavHeaderAvatar != null) {
                com.example.saive.utils.ImageUtils.setSafeImage(ivNavHeaderAvatar, R.drawable.model1);
            }
        }

        findViewById(R.id.btnMenu).setOnClickListener(v -> {
            drawerLayout.openDrawer(GravityCompat.START);
        });
    }

    private void setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.adminHeader), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), systemBars.top, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
    }

    private void updateStatusBar() {
        boolean isDarkMode = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) 
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        
        getWindow().setStatusBarColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorHeaderBg));
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
        
        if (isDarkMode) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.nav_dashboard) {
            // Đã ở dashboard
        } else if (id == R.id.nav_inventory) {
            startActivity(new Intent(this, InventoryManagementActivity.class));
        } else if (id == R.id.nav_orders) {
            startActivity(new Intent(this, OrderManagementActivity.class));
        } else if (id == R.id.nav_notifications) {
            startActivity(new Intent(this, NotificationManagementActivity.class));
        } else if (id == R.id.nav_flash_sale) {
            startActivity(new Intent(this, FlashSaleManagementActivity.class));
        } else if (id == R.id.nav_users) {
            startActivity(new Intent(this, UserManagementActivity.class));
        } else if (id == R.id.nav_marketing) {
            startActivity(new Intent(this, MarketingManagementActivity.class));
        } else if (id == R.id.nav_reviews) {
            startActivity(new Intent(this, ReviewManagementActivity.class));
        } else if (id == R.id.nav_language) {
            showLanguageDialog();
        } else if (id == R.id.nav_logout) {
            logoutAdmin();
        } else {
            Toast.makeText(this, "Tính năng " + item.getTitle() + " đang phát triển", Toast.LENGTH_SHORT).show();
        }

        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    @android.annotation.SuppressLint("InflateParams")
    private void showLanguageDialog() {
        List<String> languages = Arrays.asList(getString(R.string.lang_en), getString(R.string.lang_vi), getString(R.string.lang_zh));
        List<String> codes = Arrays.asList("en", "vi", "zh");

        String currentLang = getSharedPreferences(LANG_PREFS, MODE_PRIVATE).getString(LANG_KEY, "en");
        String currentLangName = languages.get(codes.indexOf(currentLang));

        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        View sheetView = getLayoutInflater().inflate(R.layout.layout_bottom_sheet_menu, null);
        bottomSheetDialog.setContentView(sheetView);

        TextView tvTitle = sheetView.findViewById(R.id.tvSheetTitle);
        tvTitle.setText(R.string.menu_language);

        RecyclerView rvOptions = sheetView.findViewById(R.id.rvSheetOptions);
        rvOptions.setLayoutManager(new LinearLayoutManager(this));

        BottomSheetOptionAdapter adapter = new BottomSheetOptionAdapter(languages, currentLangName, option -> {
            int index = languages.indexOf(option);
            String selectedLang = codes.get(index);
            if (!selectedLang.equals(currentLang)) {
                updateLanguage(selectedLang);
            }
            bottomSheetDialog.dismiss();
        });
        rvOptions.setAdapter(adapter);

        bottomSheetDialog.show();
    }

    private void updateLanguage(String langCode) {
        SharedPreferences.Editor editor = getSharedPreferences(LANG_PREFS, MODE_PRIVATE).edit();
        editor.putString(LANG_KEY, langCode);
        editor.apply();

        // Show loading screen while switching language
        Intent intent = new Intent(this, LanguageLoadingActivity.class);
        intent.putExtra("is_admin", true); // Đánh dấu là Admin đang yêu cầu
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    private void logoutAdmin() {
        // Quay về LoginActivity và xóa task cũ
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}