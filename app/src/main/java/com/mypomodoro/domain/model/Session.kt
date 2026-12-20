package com.mypomodoro.domain.model

data class Session(
    val id: String,
    val minutes: Int,
    val startedAt: Long,
    val deadline: Long,
    val boot: Int,
    val completedAt: Long? = null,
    val localDate: String? = null,
    val usesScreenPinning: Boolean = true,
    val meditation: Boolean = false,
)
