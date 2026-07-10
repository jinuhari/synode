package com.synode.app.domain.model

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.UUID

data class Node(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val icon: ImageVector? = null,
    val emoji: String? = null,
    val position: Offset = Offset.Zero,
    val parentId: String? = null,
    val colorType: String = "BLACK" // "BLACK", "WHITE"
)

data class Task(
    val id: String = UUID.randomUUID().toString(),
    val nodeId: String,
    val title: String,
    val isCompleted: Boolean = false,
    val dueDate: Long? = null,
    val priority: Int = 0, // 0: Low, 1: Medium, 2: High
    val notes: String? = null
)
