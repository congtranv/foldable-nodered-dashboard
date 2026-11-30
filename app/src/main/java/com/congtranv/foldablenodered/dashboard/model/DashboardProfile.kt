package com.congtranv.foldablenodered.dashboard.model

import java.util.UUID

data class DashboardProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val url: String,
    val zoomPercent: Int = 100
)
