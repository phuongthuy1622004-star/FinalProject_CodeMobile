package com.example.saive.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.saive.R;
import com.example.saive.adapters.AdminOrderAdapter;
import com.example.saive.models.AdminOrder;
import com.example.saive.models.OrderItem;
import java.util.ArrayList;
import java.util.List;

import com.example.saive.base.BaseActivity;
import com.example.saive.utils.DataManager;

@android.annotation.SuppressLint("NotifyDataSetChanged")
public class OrderManagementActivity extends BaseActivity {

    private RecyclerView rvOrders;
    private AdminOrderAdapter adapter;
    private List<AdminOrder> orderList;
    private DataManager dataManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_management);
        dataManager = DataManager.getInstance(this);

        rvOrders = findViewById(R.id.rvOrders);
        rvOrders.setLayoutManager(new LinearLayoutManager(this));
        
        setupHeader();
        setupOrderList();
    }

    private void setupHeader() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnFilter).setOnClickListener(v -> 
            Toast.makeText(this, "Tính năng lọc đơn hàng đang được phát triển", Toast.LENGTH_SHORT).show()
        );
    }

    private void setupOrderList() {
        orderList = new ArrayList<>();
        com.example.saive.network.RetrofitClient.getInstance().getApiService().getOrders()
                .enqueue(new retrofit2.Callback<com.example.saive.network.dto.OrderListResponse>() {
                    @Override
                    public void onResponse(retrofit2.Call<com.example.saive.network.dto.OrderListResponse> call, retrofit2.Response<com.example.saive.network.dto.OrderListResponse> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                            for (com.example.saive.network.dto.OrderListResponse.MongoOrder mo : response.body().getData()) {
                                // Lấy thông tin ảnh từ item đầu tiên nếu có
                                String firstItemImageUrl = null;
                                int firstItemResId = R.drawable.model1;
                                
                                List<OrderItem> items = new ArrayList<>();
                                StringBuilder summary = new StringBuilder();
                                
                                if (mo.getItems() != null && !mo.getItems().isEmpty()) {
                                    for (int i = 0; i < mo.getItems().size(); i++) {
                                        com.example.saive.network.dto.OrderListResponse.MongoOrderItem mItem = mo.getItems().get(i);
                                        summary.append(mItem.getQuantity()).append("x ").append(mItem.getProductName());
                                        if (i < mo.getItems().size() - 1) summary.append(", ");
                                        
                                        // Giả định API trả về imageUrl cho từng item (cần đồng bộ mapping)
                                        // Tạm thời dùng resource mặc định nếu mItem chưa có imageUrl
                                        items.add(new OrderItem(mItem.getProductName(), "M", "Default", mItem.getQuantity(), 
                                                String.valueOf(mItem.getPrice()), R.drawable.tshirt1, mItem.getImageUrl()));
                                    }
                                    firstItemImageUrl = items.get(0).getImageUrl();
                                }

                                AdminOrder order = new AdminOrder(
                                        mo.getOrderId(), 
                                        mo.getFullName(), 
                                        summary.toString(), 
                                        String.valueOf(mo.getTotalAmount()),
                                        AdminOrder.normalizeStatus(mo.getStatus()), 
                                        mo.getCreatedAt(),
                                        firstItemResId,
                                        firstItemImageUrl,
                                        "M", // size mặc định
                                        "Default", // color mặc định
                                        mo.getItems() != null ? mo.getItems().size() : 0,
                                        mo.getPaymentMethod(),
                                        mo.getShippingAddress()
                                );
                                
                                order.setItems(items);
                                orderList.add(order);
                            }
                            dataManager.saveOrders(orderList, "");
                            adapter = new AdminOrderAdapter(orderList, OrderManagementActivity.this::showOrderDetails);
                            rvOrders.setAdapter(adapter);
                        } else {
                            loadLocalOrdersFallback();
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<com.example.saive.network.dto.OrderListResponse> call, Throwable t) {
                        loadLocalOrdersFallback();
                    }
                });
    }

    private void loadLocalOrdersFallback() {
        orderList = dataManager.getOrders("");
        adapter = new AdminOrderAdapter(orderList, this::showOrderDetails);
        rvOrders.setAdapter(adapter);
    }

    private void showOrderDetails(AdminOrder order) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_order_details, null);
        builder.setView(dialogView);

        android.app.AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvId = dialogView.findViewById(R.id.tvOrderDetailsId);
        TextView tvCustomer = dialogView.findViewById(R.id.tvOrderDetailsCustomer);
        TextView tvStatus = dialogView.findViewById(R.id.tvOrderDetailsStatus);
        
        tvId.setText(order.getOrderId());
        tvCustomer.setText(order.getCustomerName());
        tvStatus.setText(order.getStatus());

        TextView tvShippingAddress = dialogView.findViewById(R.id.tvOrderDetailsAddress);
        if (tvShippingAddress != null) {
            tvShippingAddress.setText(order.getShippingAddress());
        }
        
        TextView tvPaymentMethod = dialogView.findViewById(R.id.tvOrderDetailsPayment);
        if (tvPaymentMethod != null) {
            tvPaymentMethod.setText(order.getPaymentMethod());
        }

        android.widget.LinearLayout itemsContainer = dialogView.findViewById(R.id.itemsContainer);
        TextView tvSeeMore = dialogView.findViewById(R.id.tvSeeMore);

        if (itemsContainer != null && order.getItems() != null && !order.getItems().isEmpty()) {
            itemsContainer.removeAllViews();
            List<OrderItem> items = order.getItems();
            for (int i = 0; i < items.size(); i++) {
                OrderItem item = items.get(i);
                View itemView = getLayoutInflater().inflate(R.layout.item_order_detail, itemsContainer, false);
                
                android.widget.ImageView ivItem = itemView.findViewById(R.id.ivItemImage);
                TextView tvName = itemView.findViewById(R.id.tvItemName);
                TextView tvAttributes = itemView.findViewById(R.id.tvItemAttributes);
                TextView tvPrice = itemView.findViewById(R.id.tvItemPrice);

                tvName.setText(item.getName());
                tvPrice.setText(item.getPrice());
                tvAttributes.setText(getString(R.string.format_order_attributes, item.getSize(), item.getQuantity()));
                com.example.saive.utils.ImageUtils.setSafeImage(ivItem, item.getImageUrl(), item.getImageResId());

                if (i > 0) {
                    itemView.setVisibility(View.GONE);
                }
                itemsContainer.addView(itemView);
            }

            if (items.size() > 1) {
                tvSeeMore.setVisibility(View.VISIBLE);
                tvSeeMore.setText(getString(R.string.format_order_see_more, items.size() - 1));
                tvSeeMore.setOnClickListener(v -> {
                    tvSeeMore.setVisibility(View.GONE);
                    for (int i = 1; i < itemsContainer.getChildCount(); i++) {
                        itemsContainer.getChildAt(i).setVisibility(View.VISIBLE);
                    }
                });
            } else {
                tvSeeMore.setVisibility(View.GONE);
            }
        } else {
            // Fallback for legacy orders
            tvSeeMore.setVisibility(View.GONE);
            if (itemsContainer != null) {
                itemsContainer.removeAllViews();
                View itemView = getLayoutInflater().inflate(R.layout.item_order_detail, itemsContainer, false);
                android.widget.ImageView ivItem = itemView.findViewById(R.id.ivItemImage);
                TextView tvName = itemView.findViewById(R.id.tvItemName);
                TextView tvAttributes = itemView.findViewById(R.id.tvItemAttributes);
                TextView tvPrice = itemView.findViewById(R.id.tvItemPrice);

                tvName.setText(order.getItemsSummary());
                tvPrice.setText(order.getTotalAmount());
                tvAttributes.setText(getString(R.string.format_order_attributes, order.getSize(), order.getQuantity()));
                com.example.saive.utils.ImageUtils.setSafeImage(ivItem, order.getImageUrl(), order.getProductImageResId());
                itemsContainer.addView(itemView);
            }
        }

        dialogView.findViewById(R.id.btnMarkShipped).setOnClickListener(v -> {
            // Hiển thị dialog chọn trạng thái
            String[] statusLabels = {
                    "⏳ Pending (Chờ xác nhận)",
                    "✅ Confirmed (Đã xác nhận)",
                    "🚚 Shipping (Đang giao)",
                    "📦 Delivered (Đã giao)",
                    "❌ Cancelled (Huỷ đơn)"
            };
            // Giá trị API tương ứng (theo server convention)
            String[] apiValues = {"pending", "confirmed", "shipping", "delivered", "cancelled"};
            // Label hiển thị trong app
            String[] displayValues = {"PENDING", "IN PROGRESS", "SHIPPED", "COMPLETED", "CANCELLED"};

            new android.app.AlertDialog.Builder(OrderManagementActivity.this)
                    .setTitle("Cập nhật trạng thái đơn hàng")
                    .setItems(statusLabels, (d, which) -> {
                        String selectedApiValue = apiValues[which];
                        String selectedDisplayValue = displayValues[which];

                        // Cập nhật local
                        order.setStatus(selectedDisplayValue);
                        dataManager.updateOrderStatus(order.getOrderId(), selectedDisplayValue, "");
                        adapter.notifyDataSetChanged();

                        // Gọi API cập nhật server
                        com.example.saive.network.dto.UpdateOrderRequest req =
                                new com.example.saive.network.dto.UpdateOrderRequest(selectedApiValue);
                        com.example.saive.network.RetrofitClient.getInstance().getApiService()
                                .updateOrderStatus(order.getOrderId(), req)
                                .enqueue(new retrofit2.Callback<Void>() {
                                    @Override
                                    public void onResponse(retrofit2.Call<Void> call,
                                                          retrofit2.Response<Void> response) {
                                        if (response.isSuccessful()) {
                                            android.widget.Toast.makeText(OrderManagementActivity.this,
                                                    "Đã cập nhật: " + selectedDisplayValue,
                                                    android.widget.Toast.LENGTH_SHORT).show();
                                        } else {
                                            android.widget.Toast.makeText(OrderManagementActivity.this,
                                                    "Lỗi server: " + response.code(),
                                                    android.widget.Toast.LENGTH_SHORT).show();
                                        }
                                    }

                                    @Override
                                    public void onFailure(retrofit2.Call<Void> call, Throwable t) {
                                        android.widget.Toast.makeText(OrderManagementActivity.this,
                                                "Đã lưu local (mất kết nối server)",
                                                android.widget.Toast.LENGTH_SHORT).show();
                                    }
                                });

                        dialog.dismiss();
                    })
                    .setNegativeButton("Huỷ", null)
                    .show();
        });

        dialogView.findViewById(R.id.btnExportInvoice).setOnClickListener(v -> {
            Toast.makeText(this, "Generating PDF Invoice...", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
    }
}