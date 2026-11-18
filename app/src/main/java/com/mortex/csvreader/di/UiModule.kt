package com.mortex.csvreader.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import java.util.Locale

@Module
@InstallIn(ViewModelComponent::class)
object UiModule {

    @Provides
    fun provideLocale(): Locale = Locale.getDefault()
}
