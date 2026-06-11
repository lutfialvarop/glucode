package com.lutfialvarop.glucode

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform