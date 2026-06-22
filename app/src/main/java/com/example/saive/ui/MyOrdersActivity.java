package com.example.saive.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import com.example.saive.R;
import com.example.saive.base.BaseActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.saive.adapters.UserOrderAdapter;
import com.example.saive.models.AdminOrder;
import com.example.saive.models.OrderItem;
import com.example.saive.utils.DataManager;
import com.google.android.material.tabs.TabLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class MyOrdersActivity extends BaseActivity {

    private RecyclerView rvOrders;
    private View emptyState;
    private View progressBar;
    private TabLayout tabLayout;
    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeRefresh;
    private List<AdminOrder> allOrders = new ArrayList<>();
    private UserOrderAdapter adapter;
    private final android.os.Handler tabHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable filterRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_orders);

        if (getWindow() != null) {
            getWindow().setStatusBarColor(getResources().getColor(R.color.colorMaroon));
            getWindow().getDecorView().setSystemUiVisibility(0);
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        rvOrders = findViewById(R.id.rvMyOrders);
        rvOrders.setLayoutManager(new LinearLayoutManager(this));
        
        // Khởi tạo adapter một lần duy nhất
        adapter = new UserOrderAdapter(new ArrayList<>(), new UserOrderAdapter.OnOrderClickListener() {
            @Override
            public void onOrderClick(AdminOrder order) {
                Intent intent = new Intent(MyOrdersActivity.this, OrderTrackingActivity.class);
                intent.putExtra("orderId", order.getOrderId());
                startActivity(intent);
            }

            @Override
            public void onActionClick(AdminOrder order) {
                String s = order.getStatus() != null ? order.getStatus().toUpperCase(java.util.Locale.ROOT) : "PENDING";
                if (s.equals("COMPLETED") || s.equals("DELIVERED")) {
                    Intent intent = new Intent(MyOrdersActivity.this, LeaveReviewActivity.class);
                    intent.putExtra("productName", order.getItemsSummary());
                    intent.putExtra("orderPrice", order.getTotalAmount());
                    startActivity(intent);
                } else {
                    Intent intent = new Intent(MyOrdersActivity.this, OrderTrackingActivity.class);
                    intent.putExtra("orderId", order.getOrderId());
                    startActivity(intent);
                }
            }
        });
        rvOrders.setAdapter(adapter);

        emptyState = findViewById(R.id.emptyState);
        progressBar = findViewById(R.id.progressBar);
        tabLayout = findViewById(R.id.tabLayout);
        swipeRefresh = findViewById(R.id.swipeRefresh);

        if (swipeRefresh != null) {
            swipeRefresh.setColorSchemeResources(R.color.colorMaroon);
            swipeRefresh.setOnRefreshListener(this::loadOrders);
        }

        setupTabs();
        // loadOrders() will be called in onResume() for initial and fresh data
    }

    private void setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_active));
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_completed));
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_cancelled));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                // Debounce tab selection to optimize performance and UI transitions
                if (filterRunnable != null) tabHandler.removeCallbacks(filterRunnable);
                filterRunnable = () -> filterOrders(tab.getPosition());
                tabHandler.postDelayed(filterRunnable, 100);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                filterOrders(tab.getPosition());
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadOrders();
    }

    private void loadOrders() {
        if (swipeRefresh != null && !swipeRefresh.isRefreshing()) {
            progressBar.setVisibility(View.VISIBLE);
        }
        try {
            SharedPreferences userPrefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
            String userId = userPrefs.getString("user_id", "");

            // 1. Load from cache (RAM/Disk)
            allOrders = DataManager.getInstance(this).getOrders(userId);
            
            if (!allOrders.isEmpty()) {
                progressBar.setVisibility(View.GONE);
                filterOrders(tabLayout.getSelectedTabPosition());
            }

            retrofit2.Call<com.example.saive.network.dto.OrderListResponse> apiCall;
            if (!userId.isEmpty()) {
                // Gọi API filter theo userId
                apiCall = com.example.saive.network.RetrofitClient.getInstance()
                        .getApiService().getOrdersByUser(userId);
            } else {
                // Fallback: lấy tất cả nếu không có userId
                apiCall = com.example.saive.network.RetrofitClient.getInstance()
                        .getApiService().getOrders();
            }

            apiCall.enqueue(new retrofit2.Callback<com.example.saive.network.dto.OrderListResponse>() {
                @Override
                public void onResponse(retrofit2.Call<com.example.saive.network.dto.OrderListResponse> call,
                                       retrofit2.Response<com.example.saive.network.dto.OrderListResponse> response) {
                    progressBar.setVisibility(View.GONE);
                    if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                    try {
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getData() != null) {
                            
                            // Merge API results with existing local orders
                            List<com.example.saive.network.dto.OrderListResponse.MongoOrder> data = response.body().getData();
                            List<AdminOrder> remoteOrders = new ArrayList<>();
                            
                            for (com.example.saive.network.dto.OrderListResponse.MongoOrder mo : data) {
                                AdminOrder order = new AdminOrder(
                                        mo.getOrderId(), mo.getFullName(), "",
                                        String.valueOf(mo.getTotalAmount()),
                                        AdminOrder.normalizeStatus(mo.getStatus()),
                                        mo.getCreatedAt()
                                );
                                StringBuilder summary = new StringBuilder();
                                List<OrderItem> items = new ArrayList<>();
                                if (mo.getItems() != null) {
                                    for (int i = 0; i < mo.getItems().size(); i++) {
                                        com.example.saive.network.dto.OrderListResponse.MongoOrderItem mItem
                                                = mo.getItems().get(i);
                                        summary.append(mItem.getQuantity()).append("x ")
                                               .append(mItem.getProductName());
                                        if (i < mo.getItems().size() - 1) summary.append(", ");
                                        items.add(new OrderItem(mItem.getProductName(), "M", "Default",
                                                mItem.getQuantity(),
                                                String.valueOf(mItem.getPrice()),
                                                R.drawable.tshirt1,
                                                mItem.getImageUrl()));
                                    }
                                }
                                order.setItemsSummary(summary.toString());
                                order.setItems(items);
                                if (!items.isEmpty()) {
                                    order.setImageUrl(items.get(0).getImageUrl());
                                }
                                order.setShippingAddress(mo.getShippingAddress());
                                order.setPaymentMethod(mo.getPaymentMethod());
                                remoteOrders.add(order);
                            }

                            // Logic đồng bộ triệt để: Lấy dữ liệu từ server làm gốc để giải quyết lỗi Empty State khi cache còn dư.
                            // Giữ lại các đơn hàng chưa được đồng bộ (ID tạm thời bắt đầu bằng #SA-)
                            List<AdminOrder> localOnlyOrders = allOrders.stream()
                                    .filter(o -> o.getOrderId() != null && o.getOrderId().startsWith("#SA-"))
                                    .collect(Collectors.toList());

                            allOrders.clear();
                            allOrders.addAll(remoteOrders);
                            
                            // Thêm lại các đơn hàng local chưa sync nếu chúng chưa xuất hiện trong danh sách từ server
                            for (AdminOrder local : localOnlyOrders) {
                                boolean isNowRemote = remoteOrders.stream()
                                        .anyMatch(r -> r.getItemsSummary().equals(local.getItemsSummary()) 
                                                && Math.abs(Double.parseDouble(r.getTotalAmount().replaceAll("[^\\d.]", "")) 
                                                   - Double.parseDouble(local.getTotalAmount().replaceAll("[^\\d.]", ""))) < 0.01);
                                if (!isNowRemote) {
                                    allOrders.add(local);
                                }
                            }

                            // Sắp xếp lại danh sách: Local orders lên đầu, sau đó theo ID server (giảm dần)
                            allOrders.sort((o1, o2) -> {
                                if (o1.getOrderId().startsWith("#SA-") && !o2.getOrderId().startsWith("#SA-")) return -1;
                                if (!o1.getOrderId().startsWith("#SA-") && o2.getOrderId().startsWith("#SA-")) return 1;
                                return o2.getOrderId().compareTo(o1.getOrderId());
                            });

                            DataManager.getInstance(MyOrdersActivity.this).saveOrders(allOrders, userId);
                            filterOrders(tabLayout.getSelectedTabPosition());
                        } else {
                            android.util.Log.w("MyOrdersActivity", "API unsuccessful: " + response.code());
                            loadLocalOrdersFallback(userId);
                        }
                    } catch (Exception e) {
                        android.util.Log.e("MyOrdersActivity", "Error parsing response", e);
                        loadLocalOrdersFallback(userId);
                    }
                }

                @Override
                public void onFailure(retrofit2.Call<com.example.saive.network.dto.OrderListResponse> call,
                                      Throwable t) {
                    progressBar.setVisibility(View.GONE);
                    if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                    android.util.Log.e("MyOrdersActivity", "Network failure", t);
                    loadLocalOrdersFallback(userId);
                }
            });
        } catch (Exception e) {
            android.util.Log.e("MyOrdersActivity", "Error in loadOrders", e);
            android.widget.Toast.makeText(this, "Load Error: " + e.getMessage(), android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void loadLocalOrdersFallback(String userId) {
        progressBar.setVisibility(View.GONE);
        allOrders = DataManager.getInstance(this).getOrders(userId);
        if (allOrders == null) allOrders = new ArrayList<>();
        filterOrders(tabLayout.getSelectedTabPosition());
    }

    private void filterOrders(int tabPosition) {
        if (allOrders == null) return;

        List<AdminOrder> filteredList = allOrders.stream()
                .filter(o -> {
                    String s = o.getStatus() != null ? o.getStatus().toUpperCase(java.util.Locale.ROOT) : "PENDING";
                    if (tabPosition == 0) {
                        // Trạng thái đang xử lý/giao hàng
                        return s.equals("PENDING") || s.equals("SHIPPED") || s.equals("IN PROGRESS");
                    }
                    if (tabPosition == 1) {
                        // Trạng thái đã hoàn thành
                        return s.equals("COMPLETED") || s.equals("DELIVERED");
                    }
                    // Trạng thái đã hủy
                    return s.equals("CANCELLED");
                })
                .collect(Collectors.toList());

        updateUI(filteredList);
    }

    private void updateUI(List<AdminOrder> orders) {
        if (orders == null || orders.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            rvOrders.setVisibility(View.GONE);
        } else {
            emptyState.setVisibility(View.GONE);
            rvOrders.setVisibility(View.VISIBLE);
            
            if (adapter != null) {
                adapter.updateData(orders);
            }
        }
    }
}