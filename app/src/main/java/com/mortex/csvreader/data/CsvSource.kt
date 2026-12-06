package com.mortex.csvreader.data

import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class RemoteCsvSource

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class LocalCsvSource
