package com.gamingfynn.qrbarcodescanner.di

import com.gamingfynn.qrbarcodescanner.util.QrBitmapGenerator
import com.gamingfynn.qrbarcodescanner.util.QrCodeGenerator
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class GeneratorModule {
    @Binds
    abstract fun bindQrCodeGenerator(implementation: QrBitmapGenerator): QrCodeGenerator
}
