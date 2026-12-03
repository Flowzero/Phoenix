package com.example.scratched.transport.BLE

import com.example.scratched.user.UserProfile

data class BleScanResult(
    val address: String,
    val profile: UserProfile,
    val observedAtMillis: Long
)