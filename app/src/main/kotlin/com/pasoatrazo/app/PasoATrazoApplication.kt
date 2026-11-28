package com.pasoatrazo.app

import android.app.Application

class PasoATrazoApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}