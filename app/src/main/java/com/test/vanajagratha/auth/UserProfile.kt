package com.test.vanajagratha.auth

data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "",
    val officeName: String = "",
    val active: Boolean = true
)