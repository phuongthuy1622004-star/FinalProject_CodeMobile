package com.example.saive.ui;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AnticipateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.example.saive.adapters.BottomSheetOptionAdapter;
import java.util.Arrays;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.CompositePageTransformer;
import androidx.viewpager2.widget.MarginPageTransformer;
import androidx.viewpager2.widget.ViewPager2;

import com.example.saive.models.Notification;
import com.example.saive.adapters.NotificationAdapter;
import com.example.saive.R;
import com.example.saive.adapters.BannerAdapter;
import com.example.saive.adapters.CategoryAdapter;
import com.example.saive.adapters.EditorialCardAdapter;
import com.example.saive.adapters.FavoriteAdapter;
import com.example.saive.adapters.FlashProductAdapter;
import com.example.saive.adapters.ProductAdapter;
import com.example.saive.adapters.ProductGridAdapter;
import com.example.saive.models.Category;
import com.example.saive.models.EditorialCard;
import com.example.saive.models.Product;
import com.example.saive.base.BaseActivity;
import com.example.saive.utils.CartManager;

import com.example.saive.utils.FavoriteManager;
import com.example.saive.network.RetrofitClient;
import com.example.saive.network.dto.ProductListResponse;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import java.util.ArrayList;
import java.util.List;

import com.example.saive.utils.DataManager;
import com.example.saive.utils.ImageUtils;

@android.annotation.SuppressLint("NotifyDataSetChanged")
public class MainActivity extends BaseActivity {

    private ViewPager2 viewPager, bannerViewPager, vpWardrobeBanner;
    private LinearLayout dotIndicatorWardrobe;
    private RecyclerView rvFlashSale, rvNotifications, rvCategories, rvWardrobe;
    private List<Product> productList, flashProductList, wardrobeProductList, fullWardrobeList;
    private List<Category> categoryList;
    private ProductGridAdapter wardrobeAdapter;
    private CategoryAdapter wardrobeCategoryAdapter;
    private List<Integer> bannerList;
    private Handler bannerHandler = new Handler(Looper.getMainLooper());
    private Runnable bannerRunnable;
    private NotificationAdapter notificationAdapter;
    private List<Notification> notificationList;
    private View notificationBadge;
    private View homeScroll, notificationsContainer, wardrobeContainer, favoritesContainer, flashSaleContainer;
    private View emptyStateWardrobe;
    private RecyclerView rvFavorites;
    private TextView tvFavoritesCount;
    private View emptyStateFavorites;
    private FavoriteAdapter favoriteAdapter;
    private List<Product> favoritesList;
    private TextView tvCartBadge;
    private TextView tvHomeHour, tvHomeMinute, tvHomeSecond;
    private CountDownTimer homeCountDownTimer;
    private static final String PREFS_NAME = "notification_prefs";
    private static final String LANG_PREFS = "language_prefs";
    private static final String LANG_KEY = "selected_language";
    private String currentCategory = "All";
    private String currentSortCriteria = null;
    private String currentNotificationSortCriteria = null;

    @Override
    protected void attachBaseContext(Context newBase) {
        SharedPreferences prefs = newBase.getSharedPreferences(LANG_PREFS, MODE_PRIVATE);
        String lang = prefs.getString(LANG_KEY, "en");
        java.util.Locale locale = new java.util.Locale(lang);
        java.util.Locale.setDefault(locale);
        Configuration config = newBase.getResources().getConfiguration();
        config.setLocale(locale);
        Context context = newBase.createConfigurationContext(config);
        super.attachBaseContext(context);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        checkIntent(intent);
    }

    private void checkIntent(Intent intent) {
        if (intent == null)
            return;

        boolean hasSectionExtra = intent.getBooleanExtra("SHOW_NOTIFICATIONS", false) ||
                intent.getBooleanExtra("SHOW_WARDROBE", false) ||
                intent.getBooleanExtra("SHOW_FAVORITES", false) ||
                intent.getBooleanExtra("SHOW_HOME", false);

        // Add a small delay to ensure UI is ready and transitions are smoother
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (hasSectionExtra) {
                // Đảm bảo BottomNav và Center Button luôn hiển thị khi điều hướng từ Activity
                // khác về
                View bottomNav = findViewById(R.id.bottomNav);
                if (bottomNav != null) {
                    bottomNav.setAlpha(1f);
                    bottomNav.setTranslationY(0f);
                    bottomNav.setVisibility(View.VISIBLE);
                }
                View centerFab = findViewById(R.id.centerActionButton);
                if (centerFab != null) {
                    centerFab.setVisibility(View.VISIBLE);
                    if (centerFab.getScaleX() <= 0.1f) {
                        centerFab.setScaleX(1f);
                        centerFab.setScaleY(1f);
                    }
                }
            }

            if (intent.getBooleanExtra("SHOW_NOTIFICATIONS", false)) {
                if (notificationsContainer != null) {
                    showView(notificationsContainer);
                    View navNotify = findViewById(R.id.navNotify);
                    if (navNotify != null)
                        animateNavIcon(navNotify);
                }
            } else if (intent.getBooleanExtra("SHOW_WARDROBE", false)) {
                if (wardrobeContainer != null) {
                    showView(wardrobeContainer);
                    View navWardrobe = findViewById(R.id.navWardrobe);
                    if (navWardrobe != null)
                        animateNavIcon(navWardrobe);
                }
            } else if (intent.getBooleanExtra("SHOW_FAVORITES", false)) {
                if (favoritesContainer != null) {
                    showView(favoritesContainer);
                    View navFavorite = findViewById(R.id.navFavorite);
                    if (navFavorite != null)
                        animateNavIcon(navFavorite);
                }
            } else if (intent.getBooleanExtra("SHOW_HOME", false)) {
                showView(homeScroll);
                View centerFab = findViewById(R.id.centerActionButton);
                if (centerFab != null)
                    animateNavIcon(centerFab);
            }
        }, 150);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SharedPreferences themePrefs = getSharedPreferences("theme_prefs", MODE_PRIVATE);
        boolean isDark = themePrefs.getBoolean("dark_mode", false);
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                isDark
                        ? androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
                        : androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);

        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);

        // Thêm hiệu ứng mượt mà khi tắt Splash Screen
        splashScreen.setOnExitAnimationListener(splashScreenView -> {
            final ObjectAnimator fadeOut = ObjectAnimator.ofFloat(
                    splashScreenView.getView(),
                    View.ALPHA,
                    1f,
                    0f);
            fadeOut.setInterpolator(new AnticipateInterpolator());
            fadeOut.setDuration(500L);

            fadeOut.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    splashScreenView.remove();
                }
            });

            fadeOut.start();
        });

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View rootLayout = findViewById(R.id.rootLayout);
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            // Push search container down by status bar height
            View searchBar = findViewById(R.id.searchBarWrapper);
            if (searchBar != null) {
                int paddingHorizontal = (int) (24 * getResources().getDisplayMetrics().density);
                int paddingVertical = (int) (12 * getResources().getDisplayMetrics().density);
                searchBar.setPadding(paddingHorizontal,
                        systemBars.top + paddingVertical,
                        paddingHorizontal,
                        paddingVertical);

                // Ensure search bar is visible on top of everything
                searchBar.bringToFront();
            }

            // Push bottom nav up by navigation bar height
            View bottomNav = findViewById(R.id.bottomNav);
            if (bottomNav != null) {
                bottomNav.setPadding(0, 0, 0, systemBars.bottom);
            }

            return insets;
        });

        initViews();
        setupBannerViewPager();
        setupWardrobe(); // Khởi tạo với data local trước
        loadProductsFromServer(); // Sau đó fetch từ MongoDB (async)
        setupFlashSale();
        setupWardrobeCategories();
        setupWardrobeBanners();
        setupViewPager();
        setupNotifications();
        setupFavorites();
        setupNavigation();
        setupCartBadge();
        setupHomeTimer();
        setupEditorialImages();

        checkIntent(getIntent());

        // Bắt đầu hiệu ứng vào cho UI chính
        startEntryAnimations();
        updateStatusBar();
    }

    private void updateStatusBar() {
        if (getWindow() != null) {
            boolean isDarkMode = (getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;

            getWindow().setStatusBarColor(ContextCompat.getColor(this, R.color.colorCotton));

            int flags = getWindow().getDecorView().getSystemUiVisibility();
            if (isDarkMode) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            } else {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }
    }

    private void setupCartBadge() {
        tvCartBadge = findViewById(R.id.tvCartBadge);
        updateCartBadge();
        CartManager.getInstance(this).addListener(this::updateCartBadge);
    }

    private void updateCartBadge() {
        if (tvCartBadge == null)
            return;
        int count = CartManager.getInstance(this).getItemCount();
        if (count > 0) {
            tvCartBadge.setText(String.valueOf(count));
            tvCartBadge.setVisibility(View.VISIBLE);

            // Hiệu ứng nảy nhẹ khi số lượng thay đổi
            tvCartBadge.animate().scaleX(1.2f).scaleY(1.2f).setDuration(100).withEndAction(() -> {
                tvCartBadge.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start();
            }).start();
        } else {
            tvCartBadge.setVisibility(View.GONE);
        }
    }

    private void startEntryAnimations() {
        View searchBar = findViewById(R.id.searchBarWrapper);
        View mainContent = findViewById(R.id.homeScroll);
        View bottomNav = findViewById(R.id.bottomNav);
        View centerFab = findViewById(R.id.centerActionButton);

        // 1. Thiết lập trạng thái ẩn ban đầu
        if (searchBar != null) {
            searchBar.setAlpha(0f);
            searchBar.setTranslationY(-100f);
        }
        if (mainContent != null) {
            mainContent.setAlpha(0f);
            mainContent.setTranslationY(200f);
        }
        if (bottomNav != null) {
            bottomNav.setAlpha(0f);
            bottomNav.setTranslationY(100f);
        }
        if (centerFab != null) {
            centerFab.setScaleX(0f);
            centerFab.setScaleY(0f);
        }

        // 2. Chạy chuỗi hiệu ứng (Staggered Animations)

        // Thanh Search trượt xuống
        if (searchBar != null) {
            searchBar.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(800)
                    .setInterpolator(new DecelerateInterpolator())
                    .setStartDelay(300)
                    .start();
        }

        // Nội dung chính trượt lên chậm rãi
        if (mainContent != null) {
            mainContent.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(1200)
                    .setInterpolator(new DecelerateInterpolator())
                    .setStartDelay(500)
                    .start();
        }

        // Thanh điều hướng và nút trung tâm
        if (bottomNav != null) {
            bottomNav.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(800)
                    .setStartDelay(800)
                    .start();
        }

        if (centerFab != null) {
            centerFab.animate()
                    .scaleX(1.1f)
                    .scaleY(1.1f)
                    .setDuration(600)
                    .setInterpolator(new OvershootInterpolator())
                    .setStartDelay(1100)
                    .withEndAction(() -> {
                        centerFab.animate().scaleX(1f).scaleY(1f).setDuration(200).start();
                    })
                    .start();
        }
    }

    private void setupWardrobeBanners() {
        vpWardrobeBanner = findViewById(R.id.vpWardrobeBanner);
        dotIndicatorWardrobe = findViewById(R.id.dotIndicatorWardrobe);

        if (vpWardrobeBanner == null || dotIndicatorWardrobe == null)
            return;

        List<com.example.saive.models.WardrobeBanner> banners = new ArrayList<>();
        // Sử dụng ảnh thay thế hoặc kiểm tra dung lượng
        banners.add(new com.example.saive.models.WardrobeBanner(
                getString(R.string.label_autumn_winter),
                getString(R.string.label_new_collection),
                getString(R.string.label_shop_now),
                R.drawable.atumncollection1));
        banners.add(new com.example.saive.models.WardrobeBanner(
                "CURATED STYLE",
                "ESSENTIALS",
                "EXPLORE",
                R.drawable.atumncollection2));
        banners.add(new com.example.saive.models.WardrobeBanner(
                "LIMITED DROP",
                "URBAN ARCHIVE",
                "DISCOVER",
                R.drawable.banner2));

        com.example.saive.adapters.WardrobeBannerAdapter adapter = new com.example.saive.adapters.WardrobeBannerAdapter(
                banners, banner -> {
                    // ... giữ nguyên logic
                    Intent intent;
                    if (banner.getTitle().equals("ESSENTIALS")) {
                        intent = new Intent(MainActivity.this, CollectionDetailActivity.class);
                        intent.putExtra("COLLECTION_TITLE", "ESSENTIALS");
                    } else if (banner.getTitle().equals("URBAN ARCHIVE")) {
                        intent = new Intent(MainActivity.this, CollectionDetailActivity.class);
                        intent.putExtra("COLLECTION_TITLE", "URBAN ARCHIVE");
                    } else {
                        intent = new Intent(MainActivity.this, CollectionsListActivity.class);
                    }
                    startActivity(intent);
                });
        vpWardrobeBanner.setAdapter(adapter);
        setupDotIndicator(banners.size());

        vpWardrobeBanner.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                updateDots(position);
            }
        });
    }

    // Thêm hàm nạp ảnh editorial an toàn
    private void setupEditorialImages() {
        ImageView ivEditorialPrimary = findViewById(R.id.ivEditorialPrimary);
        ImageView ivEditorialSecondary = findViewById(R.id.ivEditorialSecondary);
        ImageView ivMaterialStory = findViewById(R.id.ivMaterialStory);
        ImageView ivCapsule1 = findViewById(R.id.ivCapsule1);
        ImageView ivCapsule2 = findViewById(R.id.ivCapsule2);

        if (ivEditorialPrimary != null)
            ImageUtils.setSafeImage(ivEditorialPrimary, R.drawable.model2);
        if (ivEditorialSecondary != null)
            ImageUtils.setSafeImage(ivEditorialSecondary, R.drawable.model1);
        if (ivMaterialStory != null)
            ImageUtils.setSafeImage(ivMaterialStory, R.drawable.banner2);
        if (ivCapsule1 != null)
            ImageUtils.setSafeImage(ivCapsule1, R.drawable.model1);
        if (ivCapsule2 != null)
            ImageUtils.setSafeImage(ivCapsule2, R.drawable.banner3);
    }

    // Thêm hàm helper để load ảnh an toàn
    private void setSafeImage(ImageView imageView, int resId) {
        ImageUtils.setSafeImage(imageView, resId);
    }

    private void setupDotIndicator(int count) {
        dotIndicatorWardrobe.removeAllViews();
        for (int i = 0; i < count; i++) {
            ImageView dot = new ImageView(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    (int) (8 * getResources().getDisplayMetrics().density),
                    (int) (8 * getResources().getDisplayMetrics().density));
            params.setMargins(
                    (int) (4 * getResources().getDisplayMetrics().density),
                    0,
                    (int) (4 * getResources().getDisplayMetrics().density),
                    0);
            dot.setLayoutParams(params);
            dot.setImageResource(R.drawable.dot_indicator);
            dot.setSelected(i == 0);
            dotIndicatorWardrobe.addView(dot);
        }
    }

    private void updateDots(int position) {
        for (int i = 0; i < dotIndicatorWardrobe.getChildCount(); i++) {
            dotIndicatorWardrobe.getChildAt(i).setSelected(i == position);
        }
    }

    private void setupNavigation() {
        View navHome = findViewById(R.id.navHome);
        View navNotify = findViewById(R.id.navNotify);
        View navWardrobe = findViewById(R.id.navWardrobe);
        View navFavorite = findViewById(R.id.navFavorite);
        View navProfile = findViewById(R.id.navProfile);
        View centerActionButton = findViewById(R.id.centerActionButton);
        View searchContainer = findViewById(R.id.searchContainer);
        View btnCart = findViewById(R.id.btnCart);

        // Khởi tạo trạng thái ban đầu (Home đang active)
        updateNavHighlight(centerActionButton);

        if (searchContainer != null) {
            searchContainer.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, SearchActivity.class);
                startActivity(intent);
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            });
        }

        if (btnCart != null) {
            btnCart.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, CartActivity.class);
                startActivity(intent);
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
            });
        }

        if (navHome != null) {
            navHome.setOnClickListener(v -> {
                showView(homeScroll);
            });
        }

        if (navWardrobe != null) {
            navWardrobe.setOnClickListener(v -> {
                showView(wardrobeContainer);
            });
        }

        if (navNotify != null) {
            navNotify.setOnClickListener(v -> {
                showView(notificationsContainer);
            });
        }

        if (navFavorite != null) {
            navFavorite.setOnClickListener(v -> {
                showView(favoritesContainer);
            });
        }

        // The Monochrome Series clicks
        View cardPrimary = findViewById(R.id.cardEditorialPrimary);
        View cardSecondary = findViewById(R.id.cardEditorialSecondary);
        View btnExplore = findViewById(R.id.btnExploreLookbook);

        View.OnClickListener monochromeClickListener = v -> {
            Intent intent = new Intent(MainActivity.this, CollectionsListActivity.class);
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        };

        if (cardPrimary != null)
            cardPrimary.setOnClickListener(monochromeClickListener);
        if (cardSecondary != null)
            cardSecondary.setOnClickListener(monochromeClickListener);
        if (btnExplore != null)
            btnExplore.setOnClickListener(monochromeClickListener);

        View tvMaterialTitle = findViewById(R.id.tvMaterialTitle);
        View ivMaterialStory = findViewById(R.id.ivMaterialStory);
        if (ivMaterialStory != null) {
            ivMaterialStory.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, CollectionDetailActivity.class);
                intent.putExtra("COLLECTION_TITLE", getString(R.string.material_story_title));
                startActivity(intent);
            });
        }

        if (navProfile != null) {
            navProfile.setOnClickListener(v -> {
                updateNavHighlight(v);
                navigateToProfile();
            });
        }

        // Sort button
        View btnSortWardrobe = findViewById(R.id.btnSortWardrobe);
        if (btnSortWardrobe != null) {
            btnSortWardrobe.setOnClickListener(v -> {
                showSortPopup(v);
            });
        }

        // Notification Settings button
        View btnNotificationSettings = findViewById(R.id.btnNotificationSettings);
        if (btnNotificationSettings != null) {
            btnNotificationSettings.setOnClickListener(v -> {
                showNotificationSortPopup(v);
            });
        }

        // Home button (center) also toggles home view
        if (centerActionButton != null) {
            centerActionButton.setOnClickListener(v -> {
                showView(homeScroll);
            });
        }

        View tvViewFullCuration = findViewById(R.id.tvViewFullCuration);
        if (tvViewFullCuration != null) {
            tvViewFullCuration.setOnClickListener(v -> {
                showView(wardrobeContainer);
            });
        }

        // Home Navigation Links
        View tvNavShop = findViewById(R.id.tvNavShop);
        View tvNavArchive = findViewById(R.id.tvNavArchive);
        View tvNavAbout = findViewById(R.id.tvNavAbout);

        if (tvNavShop != null) {
            tvNavShop.setOnClickListener(v -> {
                showView(wardrobeContainer);
                animateNavIcon(navWardrobe);
            });
        }

        if (tvNavArchive != null) {
            tvNavArchive.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, CollectionsListActivity.class);
                startActivity(intent);
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
            });
        }

        if (tvNavAbout != null) {
            tvNavAbout.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, AboutActivity.class);
                startActivity(intent);
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            });
        }

        // New Collection Banner click
        View bannerNewCollection = findViewById(R.id.wardrobeBannerContainer);
        if (bannerNewCollection != null) {
            bannerNewCollection.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, CollectionsListActivity.class);
                startActivity(intent);
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
            });
        }

        // Flash Sale Container Click
        if (flashSaleContainer != null) {
            flashSaleContainer.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, FlashSaleActivity.class);
                startActivity(intent);
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
            });
        }
    }

    private void showView(View toShow) {
        if (toShow == null || toShow.getVisibility() == View.VISIBLE)
            return;

        View[] views = { homeScroll, notificationsContainer, wardrobeContainer, favoritesContainer };
        View searchBar = findViewById(R.id.searchBarWrapper);

        // Xác định tab nào cần highlight
        View activeNav = null;
        if (toShow == homeScroll)
            activeNav = findViewById(R.id.centerActionButton);
        else if (toShow == wardrobeContainer)
            activeNav = findViewById(R.id.navWardrobe);
        else if (toShow == notificationsContainer)
            activeNav = findViewById(R.id.navNotify);
        else if (toShow == favoritesContainer)
            activeNav = findViewById(R.id.navFavorite);

        updateNavHighlight(activeNav);

        for (View v : views) {
            if (v == null)
                continue;
            if (v == toShow) {
                // Reset and prepare toShow
                v.setAlpha(0f);
                v.setTranslationY(40f); // Subtle slide up
                v.setVisibility(View.VISIBLE);

                // Animate toShow: Smooth slide up and fade in
                v.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(600)
                        .setInterpolator(new DecelerateInterpolator(1.5f))
                        .withEndAction(() -> {
                            // Ensure search bar stays on top after container switch
                            if (searchBar != null) {
                                searchBar.bringToFront();
                            }
                        })
                        .start();
            } else if (v.getVisibility() == View.VISIBLE) {
                // Animate toHide: Subtle fade out
                v.animate()
                        .alpha(0f)
                        .setDuration(400)
                        .withEndAction(() -> {
                            v.setVisibility(View.GONE);
                        })
                        .start();
            }
        }
    }

    private void setupFavorites() {
        if (rvFavorites != null) {
            rvFavorites.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(this, 2));

            FavoriteManager favoriteManager = FavoriteManager.getInstance(this);
            favoritesList = favoriteManager.getFavoriteItems();

            favoriteAdapter = new FavoriteAdapter(favoritesList, position -> {
                Product product = favoritesList.get(position);
                favoriteManager.removeFavorite(product);
                // The listener will trigger update if we add it, but for now we can update
                // manually or rely on manager
            });

            favoriteManager.addListener(() -> {
                favoritesList.clear();
                favoritesList.addAll(favoriteManager.getFavoriteItems());
                favoriteAdapter.notifyDataSetChanged();
                updateFavoritesUI();
            });

            rvFavorites.setAdapter(favoriteAdapter);
            updateFavoritesUI();
        }
    }

    private void updateFavoritesUI() {
        if (tvFavoritesCount != null) {
            tvFavoritesCount.setText(getString(R.string.favorites_items_count, favoritesList.size()));
        }

        if (favoritesList.isEmpty()) {
            emptyStateFavorites.setVisibility(View.VISIBLE);
            rvFavorites.setVisibility(View.GONE);
        } else {
            emptyStateFavorites.setVisibility(View.GONE);
            rvFavorites.setVisibility(View.VISIBLE);
        }
    }

    private void updateNavHighlight(View activeView) {
        View[] navItems = {
                findViewById(R.id.navFavorite),
                findViewById(R.id.navWardrobe),
                findViewById(R.id.centerActionButton),
                findViewById(R.id.navNotify),
                findViewById(R.id.navProfile)
        };

        for (View item : navItems) {
            if (item == null)
                continue;
            boolean isActive = (item == activeView);

            float targetAlpha;
            if (item.getId() == R.id.centerActionButton) {
                targetAlpha = isActive ? 1.0f : 0.8f; // Home button less faded
            } else {
                targetAlpha = isActive ? 1.0f : 0.5f;
            }

            item.animate()
                    .alpha(targetAlpha)
                    .setDuration(250)
                    .start();
        }
    }

    private void animateNavIcon(View view) {
        updateNavHighlight(view);
    }

    private void setupWardrobe() {
        rvWardrobe = findViewById(R.id.rvWardrobe);
        fullWardrobeList = new ArrayList<>();
        wardrobeProductList = new ArrayList<>();

        // ── Data mặc định (local) — hiện ngay khi mở app ────────────────
        // Casual
        fullWardrobeList.add(new Product("Classic Cotton T-Shirt", "350.000 ₫", R.drawable.tshirt1, "casual"));
        fullWardrobeList.add(new Product("Oversized Tee", "450.000 ₫", R.drawable.tshirt2, "casual"));
        // Streetwear
        fullWardrobeList.add(new Product("Graphic Art Shirt", "550.000 ₫", R.drawable.tshirt3, "streetwear"));
        fullWardrobeList.add(new Product("Archive Parka", "2.100.000 ₫", R.drawable.jacket2, "streetwear"));
        // Hobo
        fullWardrobeList.add(new Product("Structured Wool Coat", "1.200.000 ₫", R.drawable.jacket1, "hobo"));
        fullWardrobeList.add(new Product("Minimalist Bomber", "1.500.000 ₫", R.drawable.jacket3, "hobo"));
        // Minimal
        fullWardrobeList.add(new Product("Straight Fit Jeans", "850.000 ₫", R.drawable.pant1, "minimal"));
        fullWardrobeList.add(new Product("Raw Denim Trousers", "1.100.000 ₫", R.drawable.pant2, "minimal"));
        fullWardrobeList.add(new Product("Slim Tailored Pants", "950.000 ₫", R.drawable.pant3, "minimal"));
        // Phụ kiện
        fullWardrobeList.add(new Product("Signature Aviators", "450.000 ₫", R.drawable.sunglass1, "accessories"));
        fullWardrobeList.add(new Product("Modern Square Frames", "400.000 ₫", R.drawable.sunglass2, "accessories"));
        // Giày
        fullWardrobeList.add(new Product("Vintage Round Glasses", "500.000 ₫", R.drawable.sunglass3, "shoes"));

        wardrobeProductList.addAll(fullWardrobeList);
        wardrobeAdapter = new ProductGridAdapter(wardrobeProductList);
        rvWardrobe.setLayoutManager(new GridLayoutManager(this, 2));
        rvWardrobe.setAdapter(wardrobeAdapter);
    }

    /**
     * Fetch sản phẩm từ MongoDB server (GET /products).
     * Nếu thành công → override danh sách local bằng data từ server.
     * Nếu thất bại → giữ nguyên data local (graceful fallback).
     */
    @android.annotation.SuppressLint("NotifyDataSetChanged")
    private void loadProductsFromServer() {
        try {
            // Bước 1: Fetch categories để build map categoryId → categoryName
            RetrofitClient.getInstance().getApiService()
                    .getCategories()
                    .enqueue(new Callback<com.example.saive.network.dto.CategoryListResponse>() {
                        @Override
                        public void onResponse(Call<com.example.saive.network.dto.CategoryListResponse> call,
                                Response<com.example.saive.network.dto.CategoryListResponse> response) {
                            try {
                                java.util.Map<String, String> categoryMap = new java.util.HashMap<>();
                                if (response.isSuccessful() && response.body() != null
                                        && response.body().getData() != null) {
                                    for (com.example.saive.network.dto.CategoryListResponse.MongoCategory cat : response.body()
                                            .getData()) {
                                        if (cat.getCategoryId() != null && cat.getCategoryName() != null) {
                                            categoryMap.put(cat.getCategoryId(), cat.getNormalizedName());
                                        }
                                    }
                                }
                                // Bước 2: Fetch products với categoryMap đã có
                                fetchProductsWithCategoryMap(categoryMap);
                            } catch (Exception e) {
                                android.util.Log.e("MainActivity", "Error in categories onResponse", e);
                                fetchProductsWithCategoryMap(new java.util.HashMap<>());
                            }
                        }

                        @Override
                        public void onFailure(Call<com.example.saive.network.dto.CategoryListResponse> call, Throwable t) {
                            android.util.Log.w("MainActivity",
                                    "getCategories failed, fetching products without map: " + t.getMessage());
                            // Fallback: fetch products mà không có category map
                            fetchProductsWithCategoryMap(new java.util.HashMap<>());
                        }
                    });
        } catch (Exception e) {
            android.util.Log.e("MainActivity", "Error starting loadProductsFromServer", e);
        }
    }

    /**
     * Fetch sản phẩm từ server, dùng categoryMap để resolve CategoryId → tên hiển
     * thị.
     * Nếu server đã trả về CategoryName trong product, dùng luôn
     * (getCategoryKey()).
     */
    @android.annotation.SuppressLint("NotifyDataSetChanged")
    private void fetchProductsWithCategoryMap(java.util.Map<String, String> categoryMap) {
        try {
            RetrofitClient.getInstance().getApiService()
                    .getProducts()
                    .enqueue(new Callback<ProductListResponse>() {
                        @Override
                        public void onResponse(Call<ProductListResponse> call,
                                Response<ProductListResponse> response) {
                            try {
                                if (!response.isSuccessful() || response.body() == null)
                                    return;

                                java.util.List<ProductListResponse.MongoProduct> serverList = response.body().getData();
                                if (serverList == null || serverList.isEmpty())
                                    return;

                                // Map MongoProduct → Product
                                java.util.List<Product> mapped = new ArrayList<>();
                                for (ProductListResponse.MongoProduct mp : serverList) {
                                    if (!mp.isActive())
                                        continue; // Bỏ qua sản phẩm không kích hoạt

                                    // Resolve category: ưu tiên CategoryName từ product,
                                    // fallback map categoryId→name từ /categories, fallback getCategoryKey()
                                    String catKey = mp.getCategoryKey(); // dùng CategoryName nếu có
                                    if (mp.getCategoryName() == null || mp.getCategoryName().isEmpty()) {
                                        // CategoryName chưa có → thử lookup từ map
                                        String mappedName = categoryMap.get(mp.getCategoryId());
                                        if (mappedName != null && !mappedName.isEmpty()) {
                                            catKey = mappedName;
                                        } else {
                                            String cid = mp.getCategoryId();
                                            if ("C001".equals(cid) || "C002".equals(cid))
                                                catKey = "Hobo";
                                            else if ("C003".equals(cid) || "C004".equals(cid))
                                                catKey = "Streetwear";
                                            else if ("C005".equals(cid) || "C006".equals(cid))
                                                catKey = "Casual";
                                            else if ("C007".equals(cid) || "C008".equals(cid))
                                                catKey = "Minimal";
                                            else if ("C009".equals(cid))
                                                catKey = "Shoes";
                                            else if ("C010".equals(cid) || "C011".equals(cid) || "C012".equals(cid)
                                                    || "C013".equals(cid))
                                                catKey = "Accessories";
                                        }
                                    }

                                    Product p = new Product(
                                            mp.getProductName(),
                                            mp.getFormattedPrice(),
                                            mp.getFormattedOriginalPrice(),
                                            0, // imageResId = 0 (sẽ dùng imageUrl)
                                            catKey,
                                            mp.getDescription() != null ? mp.getDescription() : "");
                                    p.setImageUrl(mp.getFirstImageUrl()); // URL ảnh từ server
                                    p.setProductId(mp.getProductId());
                                    p.setFeatured(mp.isFeatured()); // Nhận trạng thái Nổi bật từ Admin
                                    mapped.add(p);
                                }

                                if (mapped.isEmpty())
                                    return;

                                // Cập nhật danh sách trên UI thread
                                runOnUiThread(() -> {
                                    try {
                                        fullWardrobeList.clear();
                                        fullWardrobeList.addAll(mapped);
                                        wardrobeProductList.clear();
                                        wardrobeProductList.addAll(mapped);
                                        if (wardrobeAdapter != null) {
                                            wardrobeAdapter.notifyDataSetChanged();
                                        }
                                        // Áp dụng lại filter hiện tại nếu đang lọc theo category
                                        if (!currentCategory.equals(getString(R.string.cat_all))) {
                                            filterWardrobe(currentCategory);
                                        }
                                        // Lưu vào local cache
                                        DataManager.getInstance(MainActivity.this).saveProducts(mapped);
                                        
                                        // CẬP NHẬT: Regenerate Flash Sale sau khi có data từ server để đồng bộ isFeatured
                                        generateFlashSaleFromWardrobe();
                                        if (rvFlashSale != null && rvFlashSale.getAdapter() != null) {
                                            flashProductList.clear();
                                            flashProductList.addAll(DataManager.getInstance(MainActivity.this).getFlashSaleProducts());
                                            rvFlashSale.getAdapter().notifyDataSetChanged();
                                        }
                                    } catch (Exception e) {
                                        android.util.Log.e("MainActivity", "Error updating UI with products", e);
                                    }
                                });
                            } catch (Exception e) {
                                android.util.Log.e("MainActivity", "Error in products onResponse", e);
                            }
                        }

                        @Override
                        public void onFailure(Call<ProductListResponse> call, Throwable t) {
                            // Không làm gì — giữ nguyên data local
                            android.util.Log.w("MainActivity",
                                    "loadProductsFromServer failed (using local data): " + t.getMessage());
                        }
                    });
        } catch (Exception e) {
            android.util.Log.e("MainActivity", "Error starting fetchProductsWithCategoryMap", e);
        }
    }

    private void setupNotifications() {
        rvNotifications = findViewById(R.id.rvNotifications);
        View emptyState = findViewById(R.id.emptyStateNotify);

        notificationList = new ArrayList<>();

        // Mock Data based on the prompt
        notificationList.add(new Notification(
                "drop_1",
                getString(R.string.notify_drop_title),
                getString(R.string.notify_drop_desc),
                getString(R.string.notify_drop_action),
                "2h",
                R.drawable.atumncollection1,
                Color.parseColor("#F0EDE3"),
                false,
                androidx.core.content.ContextCompat.getColor(this, R.color.colorAccentBrand),
                Notification.Type.DROP,
                System.currentTimeMillis() - 2 * 3600 * 1000 // 2h ago
        ));

        notificationList.add(new Notification(
                "order_1",
                getString(R.string.notify_order_title),
                getString(R.string.notify_order_desc),
                getString(R.string.notify_order_action),
                "1d",
                R.drawable.atumncollection2,
                Color.parseColor("#FAF8F3"),
                false,
                androidx.core.content.ContextCompat.getColor(this, R.color.colorAccentBrand),
                Notification.Type.ORDER,
                System.currentTimeMillis() - 24 * 3600 * 1000 // 1d ago
        ));

        notificationList.add(new Notification(
                "capsule_1",
                getString(R.string.notify_capsule_title),
                getString(R.string.notify_capsule_desc),
                getString(R.string.notify_capsule_action),
                "2d",
                R.drawable.saive_logo,
                Color.parseColor("#F5EFE6"),
                true,
                ContextCompat.getColor(this, R.color.colorSand),
                Notification.Type.CAPSULE,
                System.currentTimeMillis() - 2 * 24 * 3600 * 1000 // 2d ago
        ));

        notificationList.add(new Notification(
                "reminder_1",
                getString(R.string.notify_reminder_title),
                getString(R.string.notify_reminder_desc),
                getString(R.string.notify_reminder_action),
                "1w",
                R.drawable.saive_logo,
                Color.parseColor("#EDEBDD"),
                true,
                ContextCompat.getColor(this, R.color.colorSand),
                Notification.Type.REMINDER,
                System.currentTimeMillis() - 7 * 24 * 3600 * 1000 // 1w ago
        ));

        if (notificationList.isEmpty()) {
            rvNotifications.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
        } else {
            rvNotifications.setVisibility(View.VISIBLE);
            emptyState.setVisibility(View.GONE);

            notificationAdapter = new NotificationAdapter(notificationList, this::updateNotificationBadge);
            rvNotifications.setLayoutManager(new LinearLayoutManager(this));
            rvNotifications.setAdapter(notificationAdapter);
        }
    }

    private void setupWardrobeCategories() {
        rvCategories = findViewById(R.id.rvCategories);
        if (rvCategories == null)
            return;

        currentCategory = getString(R.string.cat_all);
        categoryList = new ArrayList<>();
        categoryList.add(new Category(getString(R.string.cat_all), R.drawable.ic_all));
        categoryList.add(new Category(getString(R.string.cat_casual), R.drawable.ic_jacket));
        categoryList.add(new Category(getString(R.string.cat_streetwear), R.drawable.ic_hanger));
        categoryList.add(new Category(getString(R.string.cat_hobo), R.drawable.ic_wardrobe));
        categoryList.add(new Category(getString(R.string.cat_minimal), R.drawable.ic_wardrobe_thin));
        categoryList.add(new Category(getString(R.string.cat_accessories), R.drawable.ic_coupon));
        categoryList.add(new Category(getString(R.string.cat_shoes), R.drawable.ic_check_circle));

        wardrobeCategoryAdapter = new CategoryAdapter(categoryList, category -> {
            filterWardrobe(category.getName());
        });
        rvCategories.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvCategories.setAdapter(wardrobeCategoryAdapter);
    }

    private String getCategoryIdFromName(String categoryName) {
        if (categoryName.equals(getString(R.string.cat_casual)))
            return "casual";
        if (categoryName.equals(getString(R.string.cat_streetwear)))
            return "streetwear";
        if (categoryName.equals(getString(R.string.cat_hobo)))
            return "hobo";
        if (categoryName.equals(getString(R.string.cat_minimal)))
            return "minimal";
        if (categoryName.equals(getString(R.string.cat_accessories)))
            return "accessories";
        if (categoryName.equals(getString(R.string.cat_shoes)))
            return "shoes";
        return categoryName.toLowerCase();
    }

    private boolean matchesCategory(Product p, String uiCategoryName) {
        if (p.getCategory() == null)
            return false;
        String cat = p.getCategory().toLowerCase();

        if (uiCategoryName.equals(getString(R.string.cat_casual))) {
            return cat.contains("casual") || cat.equals("c005") || cat.equals("c006");
        } else if (uiCategoryName.equals(getString(R.string.cat_streetwear))) {
            return cat.contains("streetwear") || cat.equals("c003") || cat.equals("c004");
        } else if (uiCategoryName.equals(getString(R.string.cat_hobo))) {
            return cat.contains("hobo") || cat.equals("c001") || cat.equals("c002");
        } else if (uiCategoryName.equals(getString(R.string.cat_minimal))) {
            return cat.contains("minimal") || cat.equals("c007") || cat.equals("c008");
        } else if (uiCategoryName.equals(getString(R.string.cat_accessories))) {
            return cat.contains("phụ kiện") || cat.contains("accessories") || cat.equals("c010") || cat.equals("c011")
                    || cat.equals("c012") || cat.equals("c013");
        } else if (uiCategoryName.equals(getString(R.string.cat_shoes))) {
            return cat.contains("giày") || cat.contains("shoes") || cat.equals("c009");
        }
        return cat.contains(uiCategoryName.toLowerCase());
    }

    private void filterWardrobe(String categoryName) {
        currentCategory = categoryName;
        if (categoryName.equals(getString(R.string.cat_all))) {
            wardrobeProductList.clear();
            wardrobeProductList.addAll(fullWardrobeList);
        } else {
            List<Product> filtered = new ArrayList<>();
            for (Product p : fullWardrobeList) {
                if (matchesCategory(p, categoryName)) {
                    filtered.add(p);
                }
            }
            wardrobeProductList.clear();
            wardrobeProductList.addAll(filtered);
        }

        if (emptyStateWardrobe != null) {
            if (wardrobeProductList.isEmpty()) {
                emptyStateWardrobe.setVisibility(View.VISIBLE);
                rvWardrobe.setVisibility(View.GONE);
            } else {
                emptyStateWardrobe.setVisibility(View.GONE);
                rvWardrobe.setVisibility(View.VISIBLE);
            }
        }

        if (wardrobeAdapter != null) {
            wardrobeAdapter.notifyDataSetChanged();
        }
    }

    private void setupFlashSale() {
        rvFlashSale = findViewById(R.id.rvFlashSale);

        // Luôn làm mới dữ liệu Flash Sale từ Wardrobe để đảm bảo tính nhất quán (Sửa
        // lỗi deploy)
        generateFlashSaleFromWardrobe();
        flashProductList = DataManager.getInstance(this).getFlashSaleProducts();

        // Cập nhật danh sách wardrobe gốc với thông tin sale
        updateWardrobeWithFlashSale();

        FlashProductAdapter adapter = new FlashProductAdapter(flashProductList);
        // Do not set color here, use default dark text for light item background

        // Thiết lập LinearLayoutManager nằm ngang
        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        rvFlashSale.setLayoutManager(layoutManager);
        rvFlashSale.setAdapter(adapter);

        // Thêm hiệu ứng mượt mà khi cuộn

        rvFlashSale.setNestedScrollingEnabled(false);

        // Nút View All Flash Sale
        View btnViewAll = findViewById(R.id.btnViewAllFlash);
        if (btnViewAll != null) {
            btnViewAll.setOnClickListener(v -> {
                Intent intent = new Intent(this, FlashSaleActivity.class);
                startActivity(intent);
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
            });
        }
    }

    private void generateFlashSaleFromWardrobe() {
        if (fullWardrobeList == null || fullWardrobeList.isEmpty())
            return;

        // Ưu tiên lấy sản phẩm được Admin đánh dấu là "Nổi bật" (isFeatured) cho Flash Sale
        List<Product> tempFlash = new ArrayList<>();
        
        for (Product p : fullWardrobeList) {
            if (p.isFeatured()) {
                try {
                    double priceVal = com.example.saive.utils.PriceFormatter.parsePrice(p.getPrice());
                    double discount = 0.3; // Giảm cố định 30% cho hàng nổi bật
                    double salePriceVal = priceVal * (1 - discount);

                    String salePrice = String.format(java.util.Locale.US, "%.0f", salePriceVal);
                    String originalPrice = String.format(java.util.Locale.US, "%.0f", priceVal);

                    Product flashProduct = new Product(p.getName(), salePrice, originalPrice,
                            p.getImageResId(), p.getCategory(), p.getDescription());
                    flashProduct.setProductId(p.getProductId());
                    flashProduct.setImageUrl(p.getImageUrl());
                    flashProduct.setImageUrls(p.getImageUrls());
                    flashProduct.setFeatured(true);
                    
                    tempFlash.add(flashProduct);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            if (tempFlash.size() >= 10) break; // Lấy tối đa 10 sản phẩm nổi bật
        }

        // Nếu Admin chưa chọn sản phẩm nổi bật nào, lấy ngẫu nhiên để không bị trống màn hình
        if (tempFlash.isEmpty()) {
            List<Product> shuffleList = new ArrayList<>(fullWardrobeList);
            java.util.Collections.shuffle(shuffleList);
            int count = Math.min(5, shuffleList.size());
            for (int i = 0; i < count; i++) {
                Product original = shuffleList.get(i);
                // ... logic cũ để tạo sản phẩm giả định ...
                try {
                    double priceVal = com.example.saive.utils.PriceFormatter.parsePrice(original.getPrice());
                    double discount = 0.2;
                    double salePriceVal = priceVal * (1 - discount);
                    String salePrice = String.format(java.util.Locale.US, "%.0f", salePriceVal);
                    Product flashProduct = new Product(original.getName(), salePrice, original.getPrice(),
                            original.getImageResId(), original.getCategory());
                    flashProduct.setImageUrl(original.getImageUrl());
                    tempFlash.add(flashProduct);
                } catch (Exception e) {}
            }
        }

        if (flashProductList == null) flashProductList = new ArrayList<>();
        flashProductList.clear();
        flashProductList.addAll(tempFlash);
        DataManager.getInstance(this).saveFlashSaleProducts(flashProductList);
    }

    private void updateWardrobeWithFlashSale() {
        if (fullWardrobeList == null || fullWardrobeList.isEmpty())
            return;

        List<Product> currentFlash = DataManager.getInstance(this).getFlashSaleProducts();
        if (currentFlash.isEmpty())
            return;

        for (Product wardrobeProduct : fullWardrobeList) {
            for (Product flashProduct : currentFlash) {
                if (wardrobeProduct.getName().equals(flashProduct.getName())) {
                    // Cập nhật giá sale cho sản phẩm trong wardrobe nếu trùng tên
                    wardrobeProduct.setPrice(flashProduct.getPrice());
                    wardrobeProduct.setOriginalPrice(flashProduct.getOriginalPrice());
                }
            }
        }
    }

    private void setupBannerViewPager() {
        bannerViewPager = findViewById(R.id.viewPagerBanner);
        bannerList = new ArrayList<>();
        bannerList.add(R.drawable.banner1);
        bannerList.add(R.drawable.banner2);
        bannerList.add(R.drawable.banner3);
        bannerList.add(R.drawable.model1);
        bannerList.add(R.drawable.model2);

        BannerAdapter bannerAdapter = new BannerAdapter(bannerList);
        bannerViewPager.setAdapter(bannerAdapter);

        bannerRunnable = new Runnable() {
            @Override
            public void run() {
                int currentItem = bannerViewPager.getCurrentItem();
                int nextItem = (currentItem + 1) % bannerList.size();
                bannerViewPager.setCurrentItem(nextItem, true);
                bannerHandler.postDelayed(this, 5000);
            }
        };
        bannerHandler.postDelayed(bannerRunnable, 5000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (bannerRunnable != null) {
            bannerHandler.removeCallbacks(bannerRunnable);
        }
        if (homeCountDownTimer != null) {
            homeCountDownTimer.cancel();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Block check
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        String userEmail = prefs.getString("saved_email", "");
        if (!userEmail.isEmpty() && DataManager.getInstance(this).isUserBlocked(userEmail)) {
            prefs.edit().putBoolean("is_logged_in", false).apply();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            Toast.makeText(this, getString(R.string.main_error_acc_blocked), Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (bannerRunnable != null) {
            bannerHandler.postDelayed(bannerRunnable, 5000);
        }
        updateNotificationBadge();
        updateCartBadge(); // Cập nhật badge khi quay lại từ màn hình khác
        setupHomeTimer(); // Restart timer to sync or ensure it's running

        // Refresh flash sale and sync with wardrobe
        flashProductList.clear();
        flashProductList.addAll(DataManager.getInstance(this).getFlashSaleProducts());
        updateWardrobeWithFlashSale();

        // Refresh wardrobe adapter when returning to MainActivity
        if (wardrobeAdapter != null) {
            wardrobeAdapter.notifyDataSetChanged();
        }

        RecyclerView rvFlashSale = findViewById(R.id.rvFlashSale);
        if (rvFlashSale != null && rvFlashSale.getAdapter() != null) {
            rvFlashSale.getAdapter().notifyDataSetChanged();
        }
    }

    private void updateNotificationBadge() {
        if (notificationBadge == null)
            return;

        boolean hasUnread = false;
        if (notificationList != null) {
            android.content.SharedPreferences prefs = getSharedPreferences(PREFS_NAME, 0);
            for (Notification n : notificationList) {
                if (!prefs.getBoolean("read_" + n.getId(), n.isRead())) {
                    hasUnread = true;
                    break;
                }
            }
        }
        notificationBadge.setVisibility(hasUnread ? View.VISIBLE : View.GONE);
    }

    private void initViews() {
        viewPager = findViewById(R.id.viewPagerProducts);
        notificationBadge = findViewById(R.id.notificationBadge);
        homeScroll = findViewById(R.id.homeScroll);
        notificationsContainer = findViewById(R.id.notificationsContainer);
        wardrobeContainer = findViewById(R.id.wardrobeContainer);
        favoritesContainer = findViewById(R.id.favoritesContainer);
        flashSaleContainer = findViewById(R.id.flashSaleContainer);
        emptyStateWardrobe = findViewById(R.id.emptyStateWardrobe);
        rvFavorites = findViewById(R.id.rvFavorites);
        tvFavoritesCount = findViewById(R.id.tvFavoritesCount);
        emptyStateFavorites = findViewById(R.id.emptyStateFavorites);

        tvHomeHour = findViewById(R.id.tvHomeHour);
        tvHomeMinute = findViewById(R.id.tvHomeMinute);
        tvHomeSecond = findViewById(R.id.tvHomeSecond);

        productList = new ArrayList<>();
        // Organized Home Products
        productList
                .add(new Product("Structured Wool Coat", "$450.00", R.drawable.jacket1, getString(R.string.cat_jacket)));
        productList.add(new Product("Linen Overshirt", "$180.00", R.drawable.tshirt1, getString(R.string.cat_tshirt)));
        productList.add(new Product("Tailored Trousers", "$220.00", R.drawable.pant1, getString(R.string.cat_jeans)));
        productList
                .add(new Product("Modern Aviators", "$210.00", R.drawable.sunglass1, getString(R.string.cat_sunglasses)));
        productList.add(new Product("Archive Jacket", "$520.00", R.drawable.jacket2, getString(R.string.cat_jacket)));
    }

    private void setupViewPager() {
        ProductAdapter adapter = new ProductAdapter(productList);
        viewPager.setAdapter(adapter);

        // Circular/Carousel Effect
        viewPager.setOffscreenPageLimit(3);
        viewPager.setClipToPadding(false);
        viewPager.setClipChildren(false);

        // Standard horizontal carousel padding
        View recyclerView = viewPager.getChildAt(0);
        if (recyclerView instanceof RecyclerView) {
            recyclerView.setPadding(100, 0, 100, 0);
            ((RecyclerView) recyclerView).setClipToPadding(false);
        }

        CompositePageTransformer compositePageTransformer = new CompositePageTransformer();
        compositePageTransformer.addTransformer(new MarginPageTransformer(24));
        compositePageTransformer.addTransformer(new ViewPager2.PageTransformer() {
            @Override
            public void transformPage(@NonNull View page, float position) {
                float absPos = Math.abs(position);

                // Scale effect
                page.setScaleY(0.85f + (1 - absPos) * 0.15f);
                page.setScaleX(0.85f + (1 - absPos) * 0.15f);

                // Circular/Curve translation
                // As position goes from -1 to 1, we want the Y to dip in the middle or rise?
                // For a "circular" drag, we can offset Y based on position
                page.setTranslationY(absPos * 100);

                // Rotation for circular feel
                page.setRotation(position * -10f);

                page.setAlpha(0.5f + (1 - absPos) * 0.5f);
            }
        });

        viewPager.setPageTransformer(compositePageTransformer);

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
            }
        });

        setupEditorialStack();
    }

    private void setupEditorialStack() {
        RecyclerView rvEditorial = findViewById(R.id.rvEditorialStack);
        List<EditorialCard> editorialCards = new ArrayList<>();

        editorialCards.add(new EditorialCard(
                getString(R.string.editorial_title_3),
                getString(R.string.editorial_story_3),
                getString(R.string.editorial_material_3),
                R.drawable.banner3,
                getString(R.string.explore_piece)));
        editorialCards.add(new EditorialCard(
                getString(R.string.editorial_title_2),
                getString(R.string.editorial_story_2),
                getString(R.string.editorial_material_2),
                R.drawable.model2,
                getString(R.string.explore_piece)));
        editorialCards.add(new EditorialCard(
                getString(R.string.editorial_title_1),
                getString(R.string.editorial_story_1),
                getString(R.string.editorial_material_1),
                R.drawable.model1,
                getString(R.string.explore_piece)));

        EditorialCardAdapter editorialAdapter = new EditorialCardAdapter(editorialCards, card -> {
            Intent intent;
            if (card.getTitle().equals(getString(R.string.editorial_title_3))) {
                // SAIVE STORY -> About
                intent = new Intent(this, AboutActivity.class);
            } else if (card.getTitle().equals(getString(R.string.editorial_title_2))) {
                // EVERYDAY BEAUTY -> Silk Story
                intent = new Intent(this, CollectionDetailActivity.class);
                intent.putExtra("COLLECTION_TITLE", "THE SILK STORY");
            } else {
                // TIMELESS CRAFT -> Monochrome
                intent = new Intent(this, CollectionDetailActivity.class);
                intent.putExtra("COLLECTION_TITLE", "THE MONOCHROME SERIES");
            }
            startActivity(intent);
            return null;
        });
        rvEditorial.setLayoutManager(new LinearLayoutManager(this));
        rvEditorial.setAdapter(editorialAdapter);
    }

    @android.annotation.SuppressLint("InflateParams")
    private void showNotificationSortPopup(View v) {
        List<String> sortOptions = Arrays.asList(
                getString(R.string.sort_latest),
                getString(R.string.sort_oldest));

        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        View sheetView = getLayoutInflater().inflate(R.layout.layout_bottom_sheet_menu, null);
        bottomSheetDialog.setContentView(sheetView);

        TextView tvSheetTitle = sheetView.findViewById(R.id.tvSheetTitle);
        if (tvSheetTitle != null) {
            tvSheetTitle.setText(getString(R.string.notify_title)); // Or a specific sort string if you have one
        }

        RecyclerView rvOptions = sheetView.findViewById(R.id.rvSheetOptions);
        rvOptions.setLayoutManager(new LinearLayoutManager(this));

        BottomSheetOptionAdapter adapter = new BottomSheetOptionAdapter(sortOptions, currentNotificationSortCriteria,
                option -> {
                    currentNotificationSortCriteria = option;
                    sortNotifications(option);
                    bottomSheetDialog.dismiss();
                });
        rvOptions.setAdapter(adapter);

        bottomSheetDialog.show();
    }

    private void sortNotifications(String criteria) {
        if (notificationList == null || notificationList.isEmpty())
            return;

        java.util.Collections.sort(notificationList, (n1, n2) -> {
            if (criteria.equals(getString(R.string.sort_latest))) {
                return Long.compare(n2.getTimestamp(), n1.getTimestamp());
            } else if (criteria.equals(getString(R.string.sort_oldest))) {
                return Long.compare(n1.getTimestamp(), n2.getTimestamp());
            }
            return 0;
        });

        if (notificationAdapter != null) {
            notificationAdapter.notifyDataSetChanged();
        }
    }

    @android.annotation.SuppressLint("InflateParams")
    private void showSortPopup(View v) {
        List<String> sortOptions = Arrays.asList(
                getString(R.string.sort_price_low_high),
                getString(R.string.sort_price_high_low),
                getString(R.string.sort_alphabetical_az),
                getString(R.string.sort_alphabetical_za),
                getString(R.string.sort_latest),
                getString(R.string.sort_oldest));

        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        View sheetView = getLayoutInflater().inflate(R.layout.layout_bottom_sheet_menu, null);
        bottomSheetDialog.setContentView(sheetView);

        RecyclerView rvOptions = sheetView.findViewById(R.id.rvSheetOptions);
        rvOptions.setLayoutManager(new LinearLayoutManager(this));

        BottomSheetOptionAdapter adapter = new BottomSheetOptionAdapter(sortOptions, currentSortCriteria, option -> {
            currentSortCriteria = option;
            sortWardrobe(option);
            bottomSheetDialog.dismiss();
        });
        rvOptions.setAdapter(adapter);

        bottomSheetDialog.show();
    }

    private void sortWardrobe(String criteria) {
        java.util.Collections.sort(wardrobeProductList, (p1, p2) -> {
            if (criteria.equals(getString(R.string.sort_price_low_high))) {
                return Double.compare(parsePrice(p1.getPrice()), parsePrice(p2.getPrice()));
            } else if (criteria.equals(getString(R.string.sort_price_high_low))) {
                return Double.compare(parsePrice(p2.getPrice()), parsePrice(p1.getPrice()));
            } else if (criteria.equals(getString(R.string.sort_alphabetical_az))) {
                return p1.getName().compareToIgnoreCase(p2.getName());
            } else if (criteria.equals(getString(R.string.sort_alphabetical_za))) {
                return p2.getName().compareToIgnoreCase(p1.getName());
            } else if (criteria.equals(getString(R.string.sort_latest))) {
                return Long.compare(p2.getTimestamp(), p1.getTimestamp());
            } else if (criteria.equals(getString(R.string.sort_oldest))) {
                return Long.compare(p1.getTimestamp(), p2.getTimestamp());
            }
            return 0;
        });
        if (wardrobeAdapter != null) {
            wardrobeAdapter.notifyDataSetChanged();
        }
    }

    private void setupHomeTimer() {
        if (homeCountDownTimer != null) {
            homeCountDownTimer.cancel();
        }

        // Mocking endsAt for 24 hours from now to match FlashSaleActivity
        long diff = java.util.concurrent.TimeUnit.HOURS.toMillis(24);

        homeCountDownTimer = new CountDownTimer(diff, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                updateHomeTimerUI(millisUntilFinished);
            }

            @Override
            public void onFinish() {
                if (tvHomeHour != null)
                    tvHomeHour.setText("00");
                if (tvHomeMinute != null)
                    tvHomeMinute.setText("00");
                if (tvHomeSecond != null)
                    tvHomeSecond.setText("00");
            }
        }.start();
    }

    private void updateHomeTimerUI(long millis) {
        long hours = java.util.concurrent.TimeUnit.MILLISECONDS.toHours(millis);
        long minutes = java.util.concurrent.TimeUnit.MILLISECONDS.toMinutes(millis) % 60;
        long seconds = java.util.concurrent.TimeUnit.MILLISECONDS.toSeconds(millis) % 60;

        if (tvHomeHour != null)
            tvHomeHour.setText(String.format(java.util.Locale.getDefault(), "%02d", hours));
        if (tvHomeMinute != null)
            tvHomeMinute.setText(String.format(java.util.Locale.getDefault(), "%02d", minutes));
        if (tvHomeSecond != null)
            tvHomeSecond.setText(String.format(java.util.Locale.getDefault(), "%02d", seconds));
    }

    private double parsePrice(String price) {
        if (price == null || price.isEmpty())
            return 0;
        try {
            // Remove currency symbols and whitespace
            String cleanPrice = price.replaceAll("[^0-9.,]", "").trim();

            // Check if it's the 1.200.000 format (VN)
            if (cleanPrice.contains(".") && cleanPrice.indexOf(".") != cleanPrice.lastIndexOf(".")) {
                cleanPrice = cleanPrice.replace(".", "");
            }
            // Check if it's 1.200.000,00 format
            else if (cleanPrice.contains(".") && cleanPrice.contains(",")) {
                cleanPrice = cleanPrice.replace(".", "").replace(",", ".");
            }
            // Check if it's 1200000,00 format
            else if (cleanPrice.contains(",") && cleanPrice.length() - cleanPrice.lastIndexOf(",") <= 3) {
                cleanPrice = cleanPrice.replace(",", ".");
            }
            // Check if it's 1,200,000 format
            else if (cleanPrice.contains(",") && cleanPrice.indexOf(",") != cleanPrice.lastIndexOf(",")) {
                cleanPrice = cleanPrice.replace(",", "");
            }

            if (cleanPrice.isEmpty())
                return 0;
            return Double.parseDouble(cleanPrice);
        } catch (Exception e) {
            return 0;
        }
    }
}
