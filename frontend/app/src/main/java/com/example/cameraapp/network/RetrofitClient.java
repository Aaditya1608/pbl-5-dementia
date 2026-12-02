package com.example.cameraapp.network;

import android.content.Context;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {
    private static final String BASE_URL = "https://backend-blond-gamma-63.vercel.app/";

    private static Retrofit retrofit;

    public static ApiService getApiService(Context context) {
        if(retrofit==null){
            Context appContext = context.getApplicationContext();

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(chain -> {

                        Request originalRequest = chain.request();

                        String token = TokenManager.getToken(appContext);

                        Request.Builder requestBuilder =
                                originalRequest.newBuilder();

                        if (token != null && !token.isEmpty()) {

                            requestBuilder.addHeader(
                                    "Authorization",
                                    "Bearer " + token
                            );
                        }

                        return chain.proceed(
                                requestBuilder.build()
                        );
                    })
                    .build();
            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit.create(ApiService.class);
    }
}
