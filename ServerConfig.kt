package com.mypocketai.app

object ServerConfig {
    // Replace with your deployed HTTPS backend URL.
    const val BASE_URL = "https://YOUR-BACKEND-DOMAIN"
    // Must match APP_API_KEY in backend/.env. This is an app-to-server key,
    // NOT the Telegram Bot Token. For public distribution, use per-device auth.
    const val APP_API_KEY = "REPLACE_WITH_THE_SAME_LONG_RANDOM_APP_API_KEY"
}
