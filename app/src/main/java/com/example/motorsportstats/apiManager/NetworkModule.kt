package com.example.motorsportstats.apiManager

import android.content.Context
import com.example.motorsportstats.R
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.create
import javax.inject.Singleton

fun createApiService(client: OkHttpClient, f1BaseUrl: String): ApiService = Retrofit.Builder()
    .baseUrl(f1BaseUrl)
    .client(client)
    .addConverterFactory(GsonConverterFactory.create())
    .build()
    .create()

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    // One instance: two clients cannot share the same cache folder
    @Provides
    @Singleton
    fun apiService(@ApplicationContext context: Context): ApiService =
        createApiService(createHttpClient(context.cacheDir), context.getString(R.string.base_f1_url))
}
