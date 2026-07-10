package com.synode.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.synode.app.domain.model.Node
import com.synode.app.ui.viewmodel.SynodeViewModel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SynodeCanvas(viewModel: SynodeViewModel, nodes: List<Node>) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    
    val state = rememberTransformableState { zoomChange, offsetChange, _ ->
        scale = (scale * zoomChange).coerceIn(0.2f, 3f)
        offset += offsetChange
    }

    val lineColor = Color.Black

    Box(
        modifier = Modifier
            .fillMaxSize()
            .transformable(state = state)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        offset += dragAmount
                    }
                )
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitFirstDown()
                        
                        // Look for second tap
                        val secondDown = withTimeoutOrNull(300) {
                            waitForUpOrCancellation()
                            awaitFirstDown()
                        }
                        
                        if (secondDown != null) {
                            // Double tap detected, now check for drag
                            drag(secondDown.id) { change ->
                                val dragAmount = change.positionChange()
                                scale = (scale * (1f + dragAmount.y / 500f)).coerceIn(0.2f, 3f)
                                change.consume()
                            }
                        }
                    }
                }
            }
            .graphicsLayer(
                scaleX = scale,
                scaleY = scale,
                translationX = offset.x,
                translationY = offset.y
            )
            .drawBehind {
                // Dot metrics background
                val dotColor = Color.Black.copy(alpha = 0.05f)
                val dotRadius = 1.dp.toPx()
                val spacing = 20.dp.toPx()
                
                // Draw a large enough grid
                val gridStart = -2000f
                val gridEnd = 4000f
                
                var x = gridStart
                while (x < gridEnd) {
                    var y = gridStart
                    while (y < gridEnd) {
                        drawCircle(dotColor, dotRadius, Offset(x, y))
                        y += spacing
                    }
                    x += spacing
                }

                nodes.forEach { node ->
                    if (node.parentId != null) {
                        val parent = nodes.find { it.id == node.parentId }
                        if (parent != null) {
                            val nodeWidthPx = 140.dp.toPx()
                            val nodeHeightPx = 56.dp.toPx()
                            
                            val startX = parent.position.x + nodeWidthPx / 2
                            val startY = parent.position.y + nodeHeightPx + 12.dp.toPx()
                            val endX = node.position.x + nodeWidthPx / 2
                            val endY = node.position.y - 12.dp.toPx()

                            val path = Path().apply {
                                moveTo(startX, startY)
                                cubicTo(
                                    startX, startY + 40.dp.toPx(),
                                    endX, endY - 40.dp.toPx(),
                                    endX, endY
                                )
                            }
                            drawPath(
                                path = path,
                                color = lineColor,
                                style = Stroke(width = 2.dp.toPx())
                            )
                            
                            drawCircle(color = Color.Black, radius = 2.dp.toPx(), center = Offset(startX, startY))
                            drawCircle(color = Color.Black, radius = 2.dp.toPx(), center = Offset(endX, endY))
                        }
                    }
                }
            }
    ) {
        nodes.forEach { node ->
            key(node.id) {
                NodeItem(
                    node = node,
                    onPositionChange = { newPos -> viewModel.updateNodePosition(node.id, newPos) },
                    onClick = { viewModel.selectNode(node) },
                    onAddChild = { viewModel.addNode(node.id) },
                    onDelete = { viewModel.deleteNode(node.id) },
                    onDuplicate = { viewModel.duplicateNode(node.id) }
                )
            }
        }
    }
}

enum class NodeDragAction {
    NONE, DELETE, DUPLICATE, ADD
}

@Composable
fun NodeItem(
    node: Node,
    onPositionChange: (Offset) -> Unit,
    onClick: () -> Unit,
    onAddChild: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit
) {
    // Requirement 4: The node container should follow the state accurately
    val isBlack = node.colorType == "BLACK"
    val haptic = LocalHapticFeedback.current
    var dragAction by remember { mutableStateOf(NodeDragAction.NONE) }
    var isLongPressActive by remember { mutableStateOf(false) }

    val containerColor by animateColorAsState(
        when (dragAction) {
            NodeDragAction.DELETE -> Color(0xFFE53935)
            NodeDragAction.DUPLICATE -> Color(0xFF1E88E5)
            NodeDragAction.ADD -> Color(0xFF43A047)
            else -> if (isBlack) Color.Black else Color.White
        }
    )
    
    val scaleFactor by animateFloatAsState(if (isLongPressActive) 1.1f else 1f)

    Box(
        modifier = Modifier
            .offset { IntOffset(node.position.x.roundToInt(), node.position.y.roundToInt()) }
            .graphicsLayer(scaleX = scaleFactor, scaleY = scaleFactor)
            .pointerInput(node.id) { // Key by node.id to reset if node changes
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        dragAction = NodeDragAction.NONE
                        isLongPressActive = false
                        var totalDragAfterHold = Offset.Zero
                        var currentLocalPos = node.position
                        
                        val timer = launch {
                            delay(1000)
                            isLongPressActive = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }

                        drag(down.id) { change ->
                            val dragAmount = change.positionChange()
                            totalDragAfterHold += dragAmount
                            
                            currentLocalPos += dragAmount
                            onPositionChange(currentLocalPos)
                            
                            if (isLongPressActive) {
                                val threshold = 50.dp.toPx()
                                dragAction = when {
                                    totalDragAfterHold.x < -threshold -> NodeDragAction.DELETE
                                    totalDragAfterHold.x > threshold -> NodeDragAction.DUPLICATE
                                    totalDragAfterHold.y > threshold -> NodeDragAction.ADD
                                    else -> NodeDragAction.NONE
                                }
                            } else {
                                if (totalDragAfterHold.getDistance() > 8.dp.toPx()) {
                                    timer.cancel()
                                }
                            }
                            change.consume()
                        }
                        
                        timer.cancel()
                        
                        if (isLongPressActive) {
                            when (dragAction) {
                                NodeDragAction.DELETE -> onDelete()
                                NodeDragAction.DUPLICATE -> onDuplicate()
                                NodeDragAction.ADD -> onAddChild()
                                else -> {}
                            }
                        } else {
                            if (totalDragAfterHold.getDistance() < 5.dp.toPx()) {
                                onClick()
                            }
                        }
                        isLongPressActive = false
                        dragAction = NodeDragAction.NONE
                    }
                }
            }
    ) {
        // Main Node Card
        Box(
            modifier = Modifier
                .shadow(if (isLongPressActive) 24.dp else (if (isBlack) 16.dp else 4.dp), RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(containerColor)
                .border(
                    if (isLongPressActive) 2.dp else 1.dp, 
                    if (dragAction != NodeDragAction.NONE) Color.Transparent else (if (isBlack) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.1f)), 
                    RoundedCornerShape(18.dp)
                )
                .width(140.dp)
                .height(56.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (dragAction == NodeDragAction.DELETE) {
                    Icon(Icons.Outlined.Delete, null, tint = Color.White)
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                } else {
                    if (node.icon != null && dragAction == NodeDragAction.NONE) {
                        Icon(
                            imageVector = node.icon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (isBlack) Color.White else Color.Black
                        )
                    }
                    Text(
                        text = when (dragAction) {
                            NodeDragAction.DUPLICATE -> "Duplicate"
                            NodeDragAction.ADD -> "Add Child"
                            else -> node.title
                        },
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight(300),
                            color = if (isBlack || dragAction != NodeDragAction.NONE) Color.White else Color.Black
                        )
                    )
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun SynodeCanvasPreview() {
    MaterialTheme {
        SynodeCanvas(viewModel = SynodeViewModel(com.synode.app.data.repository.SynodeRepository(
            com.google.firebase.auth.FirebaseAuth.getInstance(),
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
        )), nodes = emptyList())
    }
}
