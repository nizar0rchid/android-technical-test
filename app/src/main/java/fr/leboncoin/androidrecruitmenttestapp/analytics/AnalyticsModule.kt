package fr.leboncoin.androidrecruitmenttestapp.analytics

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.leboncoin.core.analytics.AnalyticsTracker
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AnalyticsModule {

    companion object {

        @Provides
        @Singleton
        fun provideAnalyticsTracker(): AnalyticsTracker = DebugAnalyticsTracker()
    }
}
