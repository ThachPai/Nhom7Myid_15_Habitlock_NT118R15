package com.example.habitlock.data.api;

import com.example.habitlock.data.model.AnalyticsResponse;
import com.example.habitlock.data.model.AuthResponse;
import com.example.habitlock.data.model.BlueprintResponse;
import com.example.habitlock.data.model.ForgotPasswordResponse;
import com.example.habitlock.data.model.HabitActionResponse;
import com.example.habitlock.data.model.HabitsResponse;
import com.example.habitlock.data.model.LoginRequest;
import com.example.habitlock.data.model.ProofVerifyResponse;
import com.example.habitlock.data.model.RecoveryResponse;
import com.example.habitlock.data.model.RegisterRequest;
import com.example.habitlock.data.model.User;
import com.example.habitlock.data.model.VacationResponse;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    // 1. Authentication & Gmail Password Reset
    @POST("api/auth/register")
    Call<AuthResponse> register(@Body RegisterRequest request);

    @POST("api/auth/login")
    Call<AuthResponse> login(@Body LoginRequest request);

    @POST("api/auth/forgot-password")
    Call<ForgotPasswordResponse> forgotPassword(@Body Map<String, Object> body);

    @POST("api/auth/reset-password")
    Call<Map<String, Object>> resetPassword(@Body Map<String, Object> body);

    // 2. Profile
    @GET("api/profile")
    Call<User> getProfile();

    @PUT("api/profile")
    Call<Map<String, Object>> updateProfile(@Body User user);

    // 3. Home & Habits CRUD
    @GET("api/home")
    Call<Map<String, Object>> getHomeData();

    @GET("api/habits")
    Call<HabitsResponse> getHabits();

    @POST("api/habits")
    Call<HabitActionResponse> createHabit(@Body Map<String, Object> habit);

    @PUT("api/habits/{id}")
    Call<HabitActionResponse> updateHabit(@Path("id") String id, @Body Map<String, Object> habit);

    @DELETE("api/habits/{id}")
    Call<Void> deleteHabit(@Path("id") String id);

    @POST("api/habits/{id}/complete")
    Call<HabitActionResponse> completeHabit(@Path("id") String id, @Body Map<String, Object> body);

    @DELETE("api/habits/{id}/complete")
    Call<HabitActionResponse> undoCompleteHabit(@Path("id") String id, @Query("date") String date);

    // 4. Proof Verification (QR & AI Camera)
    @POST("api/proof/verify")
    Call<ProofVerifyResponse> verifyProof(@Body Map<String, Object> body);

    // 5. Habit Recovery
    @GET("api/recovery")
    Call<RecoveryResponse> getRecoveryItems();

    @POST("api/habits/{id}/recovery/accept")
    Call<HabitActionResponse> acceptRecovery(@Path("id") String id, @Body Map<String, Object> body);

    @POST("api/habits/{id}/recovery/dismiss")
    Call<HabitActionResponse> dismissRecovery(@Path("id") String id);

    // 6. Habit Blueprints
    @GET("api/blueprints")
    Call<BlueprintResponse> getBlueprints();

    @POST("api/blueprints/{blueprintId}/apply")
    Call<HabitActionResponse> applyBlueprint(@Path("blueprintId") String blueprintId, @Body Map<String, Object> body);

    // 7. Analytics & Vacations
    @GET("api/analytics")
    Call<AnalyticsResponse> getAnalytics(@Query("range") String range);

    @GET("api/vacations")
    Call<VacationResponse> getVacations();

    @POST("api/vacations")
    Call<Map<String, Object>> addVacation(@Body Map<String, Object> body);

    @DELETE("api/vacations/{id}")
    Call<Void> deleteVacation(@Path("id") int id);
}
