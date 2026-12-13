package fr.leboncoin.data.di

import android.content.Context
import androidx.room.Room
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.leboncoin.data.BuildConfig
import fr.leboncoin.data.local.AlbumDatabase
import fr.leboncoin.data.network.api.AlbumApiService
import fr.leboncoin.data.repository.AlbumRepositoryImpl
import fr.leboncoin.domain.repository.AlbumRepository
import fr.leboncoin.domain.usecase.GetAlbum
import fr.leboncoin.domain.usecase.ObserveAlbums
import fr.leboncoin.domain.usecase.RefreshAlbums
import fr.leboncoin.domain.usecase.SetFavorite
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.create
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindAlbumRepository(repository: AlbumRepositoryImpl): AlbumRepository

    companion object {

        @Provides
        @Singleton
        fun provideAlbumDatabase(@ApplicationContext context: Context): AlbumDatabase =
            Room.databaseBuilder(
                context,
                AlbumDatabase::class.java,
                "album-catalog.db",
            ).build()

        @Provides
        @Singleton
        fun provideJson(): Json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        @Provides
        @Singleton
        fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BODY
                        },
                    )
                }
            }
            .build()

        @Provides
        @Singleton
        fun provideRetrofit(json: Json, okHttpClient: OkHttpClient): Retrofit =
            Retrofit.Builder()
                .baseUrl(AlbumApiService.BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()

        @Provides
        @Singleton
        fun provideAlbumApiService(retrofit: Retrofit): AlbumApiService =
            retrofit.create<AlbumApiService>()

        @Provides
        fun provideObserveAlbums(repository: AlbumRepository): ObserveAlbums =
            ObserveAlbums(repository)

        @Provides
        fun provideGetAlbum(repository: AlbumRepository): GetAlbum =
            GetAlbum(repository)

        @Provides
        fun provideRefreshAlbums(repository: AlbumRepository): RefreshAlbums =
            RefreshAlbums(repository)

        @Provides
        fun provideSetFavorite(repository: AlbumRepository): SetFavorite =
            SetFavorite(repository)
    }
}
