package com.example.habitlock.data.api;

import android.content.Context;
import com.example.habitlock.utils.SessionManager;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {
    public static final String DEFAULT_BASE_URL = "https://habitlock-api.duckdns.org/";
    private static Retrofit retrofit = null;
    private static String activeBaseUrl = DEFAULT_BASE_URL;
    private static Context appContext;

    public static void init(Context context) {
        if (context != null) {
            appContext = context.getApplicationContext();
            SessionManager sm = new SessionManager(appContext);
            String savedUrl = sm.getServerBaseUrl();
            if (savedUrl != null && !savedUrl.equals(activeBaseUrl)) {
                activeBaseUrl = normalizeUrl(savedUrl);
                retrofit = null;
            }
        }
    }

    public static void resetClient() {
        retrofit = null;
        if (appContext != null) {
            SessionManager sm = new SessionManager(appContext);
            activeBaseUrl = normalizeUrl(sm.getServerBaseUrl());
        }
    }

    public static String getActiveBaseUrl() {
        return activeBaseUrl;
    }

    private static String normalizeUrl(String url) {
        if (url == null || url.trim().isEmpty()) return DEFAULT_BASE_URL;
        String trimmed = url.trim();
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            trimmed = "https://" + trimmed;
        }
        if (!trimmed.endsWith("/")) {
            trimmed = trimmed + "/";
        }
        return trimmed;
    }

    public static ApiService getApiService() {
        if (retrofit == null) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

            OkHttpClient.Builder clientBuilder = new OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(25, TimeUnit.SECONDS)
                    .writeTimeout(25, TimeUnit.SECONDS)
                    .addInterceptor(logging);

            clientBuilder.addInterceptor(new Interceptor() {
                @Override
                public Response intercept(Chain chain) throws IOException {
                    Request original = chain.request();
                    if (appContext != null) {
                        SessionManager sessionManager = new SessionManager(appContext);
                        String token = sessionManager.getToken();
                        if (token != null && !token.isEmpty()) {
                            Request request = original.newBuilder()
                                    .header("Authorization", "Bearer " + token)
                                    .build();
                            return chain.proceed(request);
                        }
                    }
                    return chain.proceed(original);
                }
            });

            retrofit = new Retrofit.Builder()
                    .baseUrl(activeBaseUrl)
                    .addConverterFactory(GsonConverterFactory.create())
                    .client(clientBuilder.build())
                    .build();
        }
        return retrofit.create(ApiService.class);
    }
}
