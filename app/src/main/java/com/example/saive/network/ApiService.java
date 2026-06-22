package com.example.saive.network;

import com.example.saive.network.dto.LoginRequest;
import com.example.saive.network.dto.LoginResponse;
import com.example.saive.network.dto.ProductListResponse;
import com.example.saive.network.dto.CategoryListResponse;
import com.example.saive.network.dto.RegisterRequest;
import com.example.saive.network.dto.RegisterResponse;
import com.example.saive.network.dto.UpdateProfileRequest;
import com.example.saive.network.dto.CreateOrderRequest;
import com.example.saive.network.dto.CreateOrderResponse;
import com.example.saive.network.dto.OrderListResponse;
import com.example.saive.network.dto.UpdateOrderRequest;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Interface Retrofit định nghĩa tất cả endpoints của ROOFI MongoDB server.
 */
public interface ApiService {

    /**
     * Đăng nhập user.
     * POST /users/login
     * Body: { email, password }
     */
    @POST("users/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    /**
     * Đăng ký tài khoản mới.
     * POST /users
     * Body: { Email, Password, DisplayName, Phone }
     */
    @POST("users")
    Call<RegisterResponse> register(@Body RegisterRequest request);

    /**
     * Cập nhật thông tin hồ sơ người dùng (DOB, Gender, DisplayName, Phone).
     * PUT /users/{userId}
     */
    @PUT("users/{userId}")
    Call<Void> updateProfile(@Path("userId") String userId, @Body UpdateProfileRequest request);

    /**
     * Lấy danh sách tất cả sản phẩm.
     * GET /products
     */
    @GET("products")
    Call<ProductListResponse> getProducts();

    /**
     * Lấy danh sách categories từ server.
     * GET /categories
     */
    @GET("categories")
    Call<CategoryListResponse> getCategories();

    /**
     * Lấy sản phẩm theo danh mục (dùng cho trang Collection Detail).
     * GET /products?categoryId={categoryId}
     */
    @GET("products")
    Call<ProductListResponse> getProductsByCategory(@Query("categoryId") String categoryId);

    /**
     * Lấy danh sách coupons từ server.
     * GET /coupons
     */
    @GET("coupons")
    Call<com.example.saive.network.dto.CouponListResponse> getCoupons();

    /** GET /orders — Lấy tất cả đơn hàng */
    @GET("orders")
    Call<OrderListResponse> getOrders();

    /** GET /orders?UserId={userId} — Lấy đơn hàng theo user */
    @GET("orders")
    Call<OrderListResponse> getOrdersByUser(@Query("UserId") String userId);

    /** POST /orders — Tạo đơn hàng mới */
    @POST("orders")
    Call<CreateOrderResponse> createOrder(@Body CreateOrderRequest request);

    /** PUT /orders/{orderId} — Cập nhật trạng thái đơn hàng */
    @PUT("orders/{orderId}")
    Call<Void> updateOrderStatus(@Path("orderId") String orderId, @Body UpdateOrderRequest request);
}
