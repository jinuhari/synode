package com.synode.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.synode.app.domain.model.Task
import com.synode.app.ui.components.SynodeCanvas
import com.synode.app.ui.viewmodel.SynodeTab
import com.synode.app.ui.viewmodel.SynodeViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: SynodeViewModel) {
    val selectedNode by viewModel.selectedNode
    val selectedTab by viewModel.selectedTab.collectAsState()
    val nodes by viewModel.nodes.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showBottomSheet by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    val pickerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(selectedNode) {
        if (selectedNode != null) {
            showBottomSheet = true
        }
    }

    Scaffold(
        topBar = {
            TopHeader(viewModel = viewModel)
        },
        contentWindowInsets = WindowInsets.statusBars
    ) { padding ->
        // Only apply top padding to avoid pushing the canvas down when keyboard opens
        Box(modifier = Modifier
            .padding(top = padding.calculateTopPadding())
            .fillMaxSize()
        ) {
            when (selectedTab) {
                SynodeTab.HOME -> CanvasContent(viewModel, nodes)
                SynodeTab.PROFILE -> ProfileContent(viewModel)
                else -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("${selectedTab.name} Screen Coming Soon", fontWeight = FontWeight(300))
                    }
                }
            }
        }

        if (showBottomSheet && selectedNode != null) {
            ModalBottomSheet(
                onDismissRequest = {
                    showBottomSheet = false
                    viewModel.selectNode(null)
                },
                sheetState = sheetState,
                containerColor = Color.White,
                windowInsets = WindowInsets(0),
                dragHandle = { 
                    Box(
                        modifier = Modifier
                            .padding(vertical = 14.dp)
                            .width(36.dp)
                            .height(1.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.1f))
                    )
                }
            ) {
                TaskBottomSheetContent(
                    nodeTitle = selectedNode?.title ?: "",
                    nodeIcon = selectedNode?.icon,
                    tasks = tasks.filter { it.nodeId == selectedNode?.id },
                    onToggleTask = { viewModel.toggleTaskCompletion(it) },
                    onAddTask = { viewModel.addTask(selectedNode?.id ?: "", it) },
                    onDeleteTask = { viewModel.deleteTask(it) },
                    onDeleteNode = {
                        viewModel.deleteNode(selectedNode?.id ?: "")
                        showBottomSheet = false
                    },
                    onUpdateNodeTitle = { viewModel.updateNodeTitle(selectedNode?.id ?: "", it) },
                    onEmojiIconClick = { showEmojiPicker = true },
                    onUpdateTaskDate = { taskId, date -> viewModel.updateTaskDueDate(taskId, date) }
                )
            }
        }

        if (showEmojiPicker && selectedNode != null) {
            ModalBottomSheet(
                onDismissRequest = { showEmojiPicker = false },
                sheetState = pickerSheetState,
                containerColor = Color.White,
                windowInsets = WindowInsets(0),
                dragHandle = { 
                    Box(
                        modifier = Modifier
                            .padding(vertical = 14.dp)
                            .width(36.dp)
                            .height(1.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.1f))
                    )
                }
            ) {
                IconPickerContent(
                    selectedIcon = selectedNode?.icon,
                    onUpdateIcon = { 
                        viewModel.updateNodeIcon(selectedNode?.id ?: "", it)
                        showEmojiPicker = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconPickerContent(
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector?,
    onUpdateIcon: (androidx.compose.ui.graphics.vector.ImageVector) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    
    // Requirement 3: Strictly only stroke icons
    val allIcons = listOf(
        Icons.Outlined.Category, Icons.Outlined.LightMode, Icons.Outlined.FavoriteBorder,
        Icons.Outlined.WorkOutline, Icons.Outlined.FitnessCenter, Icons.Outlined.School,
        Icons.Outlined.ShoppingCart, Icons.Outlined.MusicNote, Icons.Outlined.SelfImprovement,
        Icons.Outlined.Home, Icons.Outlined.Flight, Icons.Outlined.Brush,
        Icons.Outlined.Restaurant, Icons.Outlined.Coffee, Icons.Outlined.DirectionsRun,
        Icons.Outlined.LocalHospital, Icons.Outlined.AccountBalance, Icons.Outlined.AutoAwesome,
        Icons.Outlined.Build, Icons.Outlined.CameraAlt, Icons.Outlined.DirectionsCar,
        Icons.Outlined.Event, Icons.Outlined.Flag, Icons.Outlined.Label, Icons.Outlined.StarBorder,
        Icons.Outlined.Notifications, Icons.Outlined.PushPin, Icons.Outlined.CheckCircleOutline,
        Icons.Outlined.Bolt, Icons.Outlined.CloudQueue, Icons.Outlined.WbSunny, Icons.Outlined.Nightlight,
        Icons.Outlined.WaterDrop, Icons.Outlined.Eco, Icons.Outlined.LocalFlorist,
        Icons.Outlined.Timer, Icons.Outlined.Lock, Icons.Outlined.Key, Icons.Outlined.Mail,
        Icons.Outlined.Smartphone, Icons.Outlined.Laptop, Icons.Outlined.Tv, Icons.Outlined.Headset
    )

    val filteredIcons = if (searchQuery.isEmpty()) allIcons else allIcons.filter { it.name.contains(searchQuery, ignoreCase = true) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 500.dp)
            .padding(horizontal = 24.dp)
            .imePadding()
    ) {
        Text("Select Icon", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight(300))
        Spacer(modifier = Modifier.height(16.dp))
        
        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search icons", fontWeight = FontWeight(300)) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Black.copy(alpha = 0.1f),
                unfocusedBorderColor = Color.Black.copy(alpha = 0.05f)
            ),
            leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(20.dp)) }
        )

        Spacer(modifier = Modifier.height(24.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (filteredIcons.isNotEmpty()) {
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        filteredIcons.forEach { icon ->
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selectedIcon == icon) Color.Black.copy(alpha = 0.05f) else Color.Transparent)
                                    .clickable { onUpdateIcon(icon) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                    tint = if (selectedIcon == icon) Color.Black else Color.Black.copy(alpha = 0.3f)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
fun TopHeader(viewModel: SynodeViewModel) {
    Surface(
        color = Color.White,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column { // Removed statusBarsPadding here
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundedSquareButton(icon = Icons.Outlined.Menu)
                Spacer(modifier = Modifier.width(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { viewModel.selectTab(SynodeTab.HOME) }
                ) {
                    SynodeLogo()
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Synode", 
                        fontWeight = FontWeight(300), 
                        fontSize = 20.sp, 
                        letterSpacing = (-0.5).sp,
                        color = Color.Black
                    )
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    RoundedSquareButton(icon = Icons.Outlined.MoreHoriz, onClick = { viewModel.selectTab(SynodeTab.PROFILE) })
                }
            }
            Divider(color = Color.Black.copy(alpha = 0.05f), thickness = 0.5.dp)
        }
    }
}

@Composable
fun CanvasContent(viewModel: SynodeViewModel, nodes: List<com.synode.app.domain.model.Node>) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        SynodeCanvas(viewModel = viewModel, nodes = nodes)
    }
}

@Composable
fun ProfileContent(viewModel: SynodeViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Profile", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight(300))
        Spacer(modifier = Modifier.height(32.dp))
        Box(modifier = Modifier.size(100.dp).background(Color.Black, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Person, null, tint = Color.White, modifier = Modifier.size(48.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text("Synode User", fontWeight = FontWeight(300), fontSize = 20.sp)
        Spacer(modifier = Modifier.height(48.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ProfileItem("Settings", Icons.Outlined.Settings)
            ProfileItem("Account", Icons.Outlined.AccountCircle)
            ProfileItem("Help & Support", Icons.Outlined.HelpOutline)
            ProfileItem("Logout", Icons.Outlined.Logout) { viewModel.signOut() }
        }
    }
}

@Composable
fun ProfileItem(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, modifier = Modifier.size(24.dp), tint = Color.Black)
        Spacer(modifier = Modifier.width(16.dp))
        Text(text, fontWeight = FontWeight(300), fontSize = 18.sp)
    }
}

@Composable
fun SynodeLogo() {
    Canvas(modifier = Modifier.size(24.dp)) {
        val strokeWidth = 0.8.dp.toPx()
        val radius = 1.5.dp.toPx()
        val p1 = Offset(size.width / 2, size.height * 0.2f)
        val p2 = Offset(size.width * 0.2f, size.height * 0.8f)
        val p3 = Offset(size.width * 0.8f, size.height * 0.8f)
        drawLine(Color.Black, p1, p2, strokeWidth)
        drawLine(Color.Black, p2, p3, strokeWidth)
        drawLine(Color.Black, p3, p1, strokeWidth)
        drawCircle(Color.White, radius, p1)
        drawCircle(Color.Black, radius, p1, style = Stroke(strokeWidth))
        drawCircle(Color.White, radius, p2)
        drawCircle(Color.Black, radius, p2, style = Stroke(strokeWidth))
        drawCircle(Color.White, radius, p3)
        drawCircle(Color.Black, radius, p3, style = Stroke(strokeWidth))
    }
}

@Composable
fun RoundedSquareButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .background(Color.White, RoundedCornerShape(10.dp))
            .border(0.5.dp, Color.Black.copy(alpha = 0.05f), RoundedCornerShape(10.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.Black)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskBottomSheetContent(
    nodeTitle: String,
    nodeIcon: androidx.compose.ui.graphics.vector.ImageVector?,
    tasks: List<Task>,
    onToggleTask: (String) -> Unit,
    onAddTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onDeleteNode: () -> Unit,
    onUpdateNodeTitle: (String) -> Unit,
    onEmojiIconClick: () -> Unit,
    onUpdateTaskDate: (String, Long?) -> Unit
) {
    var newTaskTitle by remember { mutableStateOf("") }
    var editingTitle by remember { mutableStateOf(nodeTitle) }
    var showDatePickerForTask by remember { mutableStateOf<String?>(null) }

    if (showDatePickerForTask != null) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePickerForTask = null },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateTaskDate(showDatePickerForTask!!, datePickerState.selectedDateMillis)
                    showDatePickerForTask = null
                }) { Text("OK", color = Color.Black) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerForTask = null }) { Text("Cancel", color = Color.Black) }
            },
            colors = DatePickerDefaults.colors(
                containerColor = Color.White
            )
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    selectedDayContainerColor = Color.Black,
                    selectedDayContentColor = Color.White,
                    todayContentColor = Color.Black,
                    todayDateBorderColor = Color.Black
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .imePadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Node Icon (Black Stroke)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .border(0.5.dp, Color.Black.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                        .clickable { onEmojiIconClick() },
                    contentAlignment = Alignment.Center
                ) {
                    if (nodeIcon != null) {
                        Icon(nodeIcon, null, modifier = Modifier.size(20.dp), tint = Color.Black)
                    } else {
                        Icon(Icons.Outlined.Category, null, modifier = Modifier.size(20.dp), tint = Color.Black)
                    }
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                BasicTextField(
                    value = editingTitle,
                    onValueChange = { 
                        editingTitle = it
                        onUpdateNodeTitle(it)
                    },
                    textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight(300), color = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { onDeleteNode() }) { Icon(Icons.Outlined.Delete, null, tint = Color.Black) }
                Box(
                    modifier = Modifier.size(36.dp).background(Color(0xFFF5F5F5), RoundedCornerShape(10.dp)).clickable { } ,
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Close, null, modifier = Modifier.size(18.dp), tint = Color.Black)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            items(tasks) { task ->
                TaskItem(
                    task = task, 
                    onToggle = { onToggleTask(task.id) }, 
                    onDelete = { onDeleteTask(task.id) },
                    onDateClick = { showDatePickerForTask = task.id }
                )
            }
        }
        
        // Moved Add Task row outside LazyColumn to keep it closer to keyboard
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Add, null, tint = Color.Black.copy(alpha = 0.2f), modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(16.dp))
            BasicTextField(
                value = newTaskTitle,
                onValueChange = { newTaskTitle = it },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight(300), color = Color.Black),
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (newTaskTitle.isNotBlank()) {
                        onAddTask(newTaskTitle)
                        newTaskTitle = ""
                    }
                }),
                decorationBox = { innerTextField ->
                    if (newTaskTitle.isEmpty()) Text("Add task", color = Color.Black.copy(alpha = 0.2f), fontWeight = FontWeight(300))
                    innerTextField()
                }
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun TaskItem(task: Task, onToggle: () -> Unit, onDelete: () -> Unit, onDateClick: () -> Unit) {
    val dateFormat = SimpleDateFormat("MMM dd", Locale.getDefault())
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(28.dp).clip(CircleShape).border(0.5.dp, if (task.isCompleted) Color.Black else Color.Black.copy(alpha = 0.1f), CircleShape).background(if (task.isCompleted) Color.Black else Color.Transparent).clickable { onToggle() },
            contentAlignment = Alignment.Center
        ) {
            if (task.isCompleted) Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(task.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.copy(textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null, color = if (task.isCompleted) Color.Black.copy(alpha = 0.2f) else Color.Black, fontWeight = FontWeight(300)))
        
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { onDateClick() }
        ) {
            Icon(Icons.Outlined.CalendarToday, null, modifier = Modifier.size(14.dp), tint = Color.Black.copy(alpha = 0.3f))
            if (task.dueDate != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(dateFormat.format(Date(task.dueDate)), fontSize = 13.sp, fontWeight = FontWeight(300), color = Color.Black.copy(alpha = 0.3f))
            }
        }

        IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(20.dp), tint = Color.Black.copy(alpha = 0.1f)) }
    }
}



@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    MaterialTheme {
        HomeScreen(viewModel = SynodeViewModel(com.synode.app.data.repository.SynodeRepository(
            com.google.firebase.auth.FirebaseAuth.getInstance(),
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
        )))
    }
}
