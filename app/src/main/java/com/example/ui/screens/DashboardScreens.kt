package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.FocusSession
import com.example.data.model.Habit
import com.example.data.model.Task
import com.example.data.model.UserStats
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DashboardMainScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Home, 1: Tasks, 2: Habits, 3: Focus, 4: VIP
    val userProfile by viewModel.userState.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkBg,
        bottomBar = {
            NavigationBar(
                containerColor = GlassBg,
                modifier = Modifier
                    .border(1.dp, GlassBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home Hub", tint = if (selectedTab == 0) NeonCyan else TextSecondary) },
                    label = { Text("Home", color = if (selectedTab == 0) NeonCyan else TextSecondary) },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = NeonCyan.copy(alpha = 0.15f))
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = "Tasks & Calendar", tint = if (selectedTab == 1) NeonCyan else TextSecondary) },
                    label = { Text("Targets", color = if (selectedTab == 1) NeonCyan else TextSecondary) },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = NeonCyan.copy(alpha = 0.15f))
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.CheckCircle, contentDescription = "Routines & Habits", tint = if (selectedTab == 2) NeonCyan else TextSecondary) },
                    label = { Text("Habits", color = if (selectedTab == 2) NeonCyan else TextSecondary) },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = NeonCyan.copy(alpha = 0.15f))
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Timer, contentDescription = "Pomodoro focus", tint = if (selectedTab == 3) NeonCyan else TextSecondary) },
                    label = { Text("Focus", color = if (selectedTab == 3) NeonCyan else TextSecondary) },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = NeonCyan.copy(alpha = 0.15f))
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.Star, contentDescription = "VIP analytics reports", tint = if (selectedTab == 4) NeonCyan else TextSecondary) },
                    label = { Text("VIP Pro", color = if (selectedTab == 4) NeonCyan else TextSecondary) },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = NeonCyan.copy(alpha = 0.15f))
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // High fidelity screens transition slide
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    slideInVertically { height -> height } + fadeIn() with
                    slideOutVertically { height -> -height } + fadeOut()
                },
                label = "dashboard_tabs"
            ) { tab ->
                when (tab) {
                    0 -> HomeTabScreen(viewModel)
                    1 -> TasksTabScreen(viewModel)
                    2 -> HabitsTabScreen(viewModel)
                    3 -> FocusTabScreen(viewModel)
                    4 -> VipTabScreen(viewModel)
                }
            }
        }
    }
}

// ==================== TAB 0: HOME HUB ====================
@Composable
fun HomeTabScreen(viewModel: MainViewModel) {
    val stats by viewModel.userStats.collectAsState()
    val tasks by viewModel.allTasks.collectAsState()
    val habits by viewModel.allHabits.collectAsState()
    val aiTips by viewModel.aiTipsState.collectAsState()
    val isAiLoading by viewModel.isAiLoading.collectAsState()
    val userProfile by viewModel.userState.collectAsState()

    val completedTasksToday = tasks.count { it.status == "Done" }
    val totalTasksToday = tasks.size
    val completionPercent = if (totalTasksToday > 0) (completedTasksToday.toFloat() / totalTasksToday) else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Status Bar / Header Area
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "LEVEL ${stats?.level ?: 1} • PRO ELITE",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Hello, ${userProfile?.displayName?.split(" ")?.firstOrNull() ?: "Alex"}",
                            fontSize = 25.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "⚡",
                            fontSize = 22.sp,
                            color = NeonCyan
                        )
                    }
                }
                
                // Avatar box with premium gradient border
                val initials = remember(userProfile?.displayName) {
                    val nameStr = userProfile?.displayName ?: "Alex"
                    val parts = nameStr.trim().split("\\s+".toRegex())
                    if (parts.size >= 2) {
                        "${parts[0].firstOrNull() ?: ""}${parts[1].firstOrNull() ?: ""}".uppercase()
                    } else {
                        nameStr.take(2).uppercase()
                    }
                }
                
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(NeonCyan, Color(0xFF4F46E5))
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(1.dp) // border simulated
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(DarkSurface, RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = Color.White,
                            style = TextStyle(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        )
                    }
                }
            }
        }

        // 2. Productivity Score Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(32.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassBorder, RoundedCornerShape(32.dp))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Corner glow effect matching HTML
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .align(Alignment.TopEnd)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(NeonCyan.copy(alpha = 0.12f), Color.Transparent)
                                )
                            )
                    )
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Productivity Score",
                                fontSize = 13.sp,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${(completionPercent * 100).toInt()}",
                                    fontSize = 40.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "%",
                                    fontSize = 18.sp,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            val rateText = if (completedTasksToday > 0) "+12% TODAY" else "DAILY PLANNED"
                            Box(
                                modifier = Modifier
                                    .background(NeonCyan.copy(alpha = 0.12f), RoundedCornerShape(100.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = rateText,
                                    fontSize = 10.sp,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        
                        // Circle logic
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(80.dp)
                        ) {
                            CircularProgressIndicator(
                                progress = { completionPercent },
                                modifier = Modifier.size(80.dp),
                                color = NeonCyan,
                                strokeWidth = 8.dp,
                                trackColor = Color(0x0F22D3EE)
                            )
                            Text(
                                text = "${(completionPercent * 100).toInt()}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // 3. Quick Stats Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Streak Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, Color(0x0DFFFFFF), RoundedCornerShape(24.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.Start)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(NeonAmber.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🔥", fontSize = 18.sp)
                        }
                        Column {
                            Text(
                                text = "STREAK",
                                fontSize = 9.sp,
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "${stats?.consecutiveDaysActive ?: 0} Days",
                                fontSize = 15.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Points / XP Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, Color(0x0DFFFFFF), RoundedCornerShape(24.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.Start)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0xFF818CF8).copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "💎", fontSize = 18.sp)
                        }
                        Column {
                            Text(
                                text = "POINTS",
                                fontSize = 9.sp,
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "${stats?.xp ?: 0} XP",
                                fontSize = 15.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // INTEGRATED COGNITIVE AI ADVICE (GEMINI PORTAL)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GlassBg),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonCyan.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "COGNITIVE AI COACH SUGGESTIONS",
                                color = NeonCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        if (isAiLoading) {
                            CircularProgressIndicator(color = NeonCyan, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Tips",
                                tint = TextSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { viewModel.generateAiProductivityTips() }
                            )
                        }
                    }

                    Text(
                        text = aiTips,
                        color = Color.White,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Normal
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "• Click refresh button to trigger Gemini API insights based on active tasks.",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }

        // PREMIUM WATER & DEEP HYDRATION FAST LOG
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GlassBg),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "OCEAN WATER INDEX", fontSize = 11.sp, color = NeonCyan, fontWeight = FontWeight.Bold)
                        Text(text = "Logged: ${stats?.waterIntakeMl ?: 0}/2000 ml", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Button(
                        onClick = { viewModel.drinkWater(250) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.WaterDrop, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "+250ml", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // WEEKLY FOCUS GRAPH (Interactive Canvas Drawing)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GlassBg),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "WEEKLY DISCIPLINE CHART (Focus min/day)",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    // Canvas chart builder block
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    ) {
                        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                        val focusMinutes = listOf(25f, 50f, 15f, 75f, 40f, 110f, 60f)
                        val maxVal = 120f
                        val graphWidth = size.width
                        val graphHeight = size.height - 30f
                        val barSpacing = graphWidth / days.size

                        for (i in days.indices) {
                            val barHeight = (focusMinutes[i] / maxVal) * graphHeight
                            val xPos = i * barSpacing + 20f
                            val yPos = size.height - 30f - barHeight

                            // Gradient Neon Fill
                            drawRoundRect(
                                color = if (i == 5) NeonPink else NeonCyan,
                                topLeft = Offset(xPos, yPos),
                                size = Size(24.dp.toPx(), barHeight),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach {
                            Text(text = it, fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}


// ==================== TAB 1: TARGETS & CALENDAR ====================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksTabScreen(viewModel: MainViewModel) {
    val tasks by viewModel.allTasks.collectAsState()
    val rawSelectedDate by viewModel.selectedCalendarDate.collectAsState()
    val activeCategory by viewModel.selectedCategoryFilter.collectAsState()
    val activePriority by viewModel.selectedPriorityFilter.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }

    val simpleDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    val selectedDateStr = simpleDateFormat.format(Date(rawSelectedDate))

    // Filter Tasks based on rules
    val filteredTasks = tasks.filter {
        val catMatches = activeCategory == "All" || it.category == activeCategory
        val priMatches = activePriority == "All" || it.priority == activePriority
        catMatches && priMatches
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = NeonCyan,
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Productive Target", tint = Color.Black)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Day selection agenda horizontal dock
            Card(
                colors = CardDefaults.cardColors(containerColor = GlassBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "SELECTED ACTIVE PREVIEW",
                        fontSize = 11.sp,
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedDateStr,
                            fontSize = 22.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Switch targets calendar picker",
                            tint = NeonCyan,
                            modifier = Modifier
                                .size(28.dp)
                                .clickable { /* Calendar date picking fallback */ }
                        )
                    }
                }
            }

            // Categories list chips
            Text(text = "FILTER CATEGORY", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(listOf("All", "Work", "Personal", "Health", "Learn")) { category ->
                    val isSelected = activeCategory == category
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (isSelected) NeonCyan else GlassBg,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) Color.Transparent else GlassBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { viewModel.selectedCategoryFilter.value = category }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = category,
                            color = if (isSelected) Color.Black else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Priorities selector chips
            Text(text = "FILTER PRIORITY", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("All", "High", "Medium", "Low").forEach { priority ->
                    val isSelected = activePriority == priority
                    val colorAccent = when (priority) {
                        "High" -> GlowRed
                        "Medium" -> GlowOrange
                        "Low" -> GlowGreen
                        else -> NeonCyan
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                color = if (isSelected) colorAccent.copy(alpha = 0.2f) else GlassBg,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) colorAccent else GlassBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { viewModel.selectedPriorityFilter.value = priority }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = priority,
                            color = if (isSelected) colorAccent else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Tasks main lazy column items
            Spacer(modifier = Modifier.height(4.dp))
            if (filteredTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Inbox,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(60.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No pending targets found.\nDraft some by tapping the adding dock!",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredTasks) { task ->
                        TaskItemCard(
                            task = task,
                            onStatusChange = { isDone ->
                                val nextStatus = if (isDone) "Done" else "In Progress"
                                viewModel.updateTask(task.copy(status = nextStatus))
                            },
                            onDelete = { viewModel.deleteTask(task) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { title, desc, date, category, priority, repeat, alert ->
                viewModel.addTask(title, desc, date, category, priority, repeat, alert)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun TaskItemCard(
    task: Task,
    onStatusChange: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val isChecked = task.status == "Done"
    val priorityColor = when (task.priority) {
        "High" -> GlowRed
        "Medium" -> GlowOrange
        else -> GlowGreen
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = GlassBg),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isChecked,
                onCheckedChange = { onStatusChange(it) },
                colors = CheckboxDefaults.colors(checkedColor = NeonCyan, uncheckedColor = TextSecondary)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    fontSize = 15.sp,
                    color = if (isChecked) TextSecondary else Color.White,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (isChecked) TextDecoration.LineThrough else null
                )
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Category indicator label
                    Text(
                        text = "• ${task.category}",
                        fontSize = 11.sp,
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold
                    )
                    // Priority Indicator label
                    Text(
                        text = "• ${task.priority}",
                        fontSize = 11.sp,
                        color = priorityColor,
                        fontWeight = FontWeight.Bold
                    )
                    if (task.exactReminderEnabled) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notification Scheduled",
                            tint = NeonPink,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete objective", tint = TextSecondary)
            }
        }
    }
}

// ==================== TASK CREATION INTERFACE ====================
@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Long, String, String, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Work") }
    var selectedPriority by remember { mutableStateOf("Medium") }
    var selectedRepeat by remember { mutableStateOf("Once") }
    var enableExactDelayAlert by remember { mutableStateOf(false) }

    // Calendar state selectors
    val calendar = Calendar.getInstance()
    var selectedTimestamp by remember { mutableStateOf(calendar.timeInMillis) }

    val simpleDateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, NeonCyan, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "CREATE TARGET OBJECTIVE",
                    fontSize = 18.sp,
                    color = NeonCyan,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        focusedLabelColor = NeonCyan,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("add_task_title_input")
                )

                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Task Description") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        focusedLabelColor = NeonCyan,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Date Time picker launcher row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlassBg, RoundedCornerShape(12.dp))
                        .clickable {
                            val dpd = DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    calendar.set(Calendar.YEAR, year)
                                    calendar.set(Calendar.MONTH, month)
                                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                    
                                    val tpd = TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                                            calendar.set(Calendar.MINUTE, minute)
                                            selectedTimestamp = calendar.timeInMillis
                                        },
                                        calendar.get(Calendar.HOUR_OF_DAY),
                                        calendar.get(Calendar.MINUTE),
                                        true
                                    )
                                    tpd.show()
                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            )
                            dpd.show()
                        }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "DUE SCHEDULE:", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = simpleDateFormat.format(Date(selectedTimestamp)),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                // Custom select spinner for category
                Text(text = "TASK CATEGORY", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Work", "Personal", "Health", "Learn").forEach { cat ->
                        val isSel = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (isSel) NeonCyan else GlassBg, RoundedCornerShape(8.dp))
                                .border(1.dp, if (isSel) Color.Transparent else GlassBorder, RoundedCornerShape(8.dp))
                                .clickable { selectedCategory = cat }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = cat,
                                color = if (isSel) Color.Black else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Custom select spinner for priority
                Text(text = "TASK PRIORITY", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("High", "Medium", "Low").forEach { pri ->
                        val isSel = selectedPriority == pri
                        val col = when (pri) {
                            "High" -> GlowRed
                            "Medium" -> GlowOrange
                            else -> GlowGreen
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (isSel) col.copy(alpha = 0.2f) else GlassBg, RoundedCornerShape(8.dp))
                                .border(1.dp, if (isSel) col else GlassBorder, RoundedCornerShape(8.dp))
                                .clickable { selectedPriority = pri }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = pri,
                                color = if (isSel) col else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Exact Alarm Alert Check
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "EXACT SMART REMINDER", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(text = "Trigger exact alarm notifications", color = TextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = enableExactDelayAlert,
                        onCheckedChange = { enableExactDelayAlert = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = GlassBg),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = "DISCARD", color = Color.White)
                    }

                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onConfirm(title, desc, selectedTimestamp, selectedCategory, selectedPriority, selectedRepeat, enableExactDelayAlert)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        modifier = Modifier.weight(1f).testTag("add_task_dialog_confirm"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = "DEPLOY", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


// ==================== TAB 2: HABITS HUB ====================
@Composable
fun HabitsTabScreen(viewModel: MainViewModel) {
    val habits by viewModel.allHabits.collectAsState()
    var showHabitDialog by remember { mutableStateOf(false) }

    var sleepLoggedState by remember { mutableStateOf("0") }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showHabitDialog = true },
                containerColor = NeonPink
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Habit Program", tint = Color.White)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // SLEEP & REST REMINDER WELLNESS COMPACT LOGGER
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = GlassBg),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "REST & GLOW STATISTICS", fontSize = 11.sp, color = NeonPink, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "Log Sleep Rest Duration", color = Color.White, fontSize = 14.sp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = sleepLoggedState,
                                        onValueChange = { sleepLoggedState = it },
                                        modifier = Modifier.width(60.dp).height(50.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = NeonPink,
                                            unfocusedBorderColor = GlassBorder,
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Hours logged", color = TextSecondary, fontSize = 12.sp)
                                }
                            }
                            Button(
                                onClick = {
                                    val hours = sleepLoggedState.toFloatOrNull() ?: 0f
                                    viewModel.logSleep(hours)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPink)
                            ) {
                                Text(text = "Log Rest")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "ACTIVE ROUTINES",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            if (habits.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(60.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(text = "Routine empty! Launch standard habit trackers.", color = TextSecondary, fontSize = 13.sp)
                        }
                    }
                }
            } else {
                items(habits) { habit ->
                    HabitCard(
                        habit = habit,
                        onComplete = { viewModel.completeHabitToday(habit) },
                        onDelete = { viewModel.deleteHabit(habit) }
                    )
                }
            }
        }
    }

    if (showHabitDialog) {
        CreateHabitDialog(
            onDismiss = { showHabitDialog = false },
            onConfirm = { name, category, freq ->
                viewModel.addHabit(name, category, freq)
                showHabitDialog = false
            }
        )
    }
}

@Composable
fun HabitCard(
    habit: Habit,
    onComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val simpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val todayStr = simpleDateFormat.format(Date())
    val alreadyCompletedToday = habit.lastCompletedDate == todayStr

    Card(
        colors = CardDefaults.cardColors(containerColor = GlassBg),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.name,
                    fontSize = 16.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(text = "🔥 Streak: ${habit.currentStreak} Days", color = NeonPink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(text = "✔ Sessions: ${habit.completedDays}", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = onComplete,
                colors = ButtonDefaults.buttonColors(containerColor = if (alreadyCompletedToday) GlowGreen else NeonPink),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (alreadyCompletedToday) "Done ✅" else "Check 🔥",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete Habit", tint = TextSecondary)
            }
        }
    }
}

// Dialog for adding habits
@Composable
fun CreateHabitDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Health") }
    var frequency by remember { mutableStateOf("Daily") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, NeonPink, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "ESTABLISH DAILY HABIT",
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = NeonPink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonPink,
                        focusedLabelColor = NeonPink,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(text = "FREQUENCY SCHEDULE", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Daily", "Weekly").forEach { freq ->
                        val isSel = frequency == freq
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (isSel) NeonPink else GlassBg, RoundedCornerShape(8.dp))
                                .clickable { frequency = freq }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = freq,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = GlassBg),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = "CANCEL", color = Color.White)
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onConfirm(name, category, frequency)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPink),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = "CREATE", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


// ==================== TAB 3: POMODORO FOCUS TIMER ====================
@Composable
fun FocusTabScreen(viewModel: MainViewModel) {
    val secRemaining by viewModel.pomodoroSecondsRemaining.collectAsState()
    val timerState by viewModel.pomodoroState.collectAsState()

    val minutes = secRemaining / 60
    val seconds = secRemaining % 60
    val formattedTime = String.format("%02d:%02d", minutes, seconds)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "HYPER POMODORO TIMER",
                fontSize = 12.sp,
                color = NeonCyan,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
            Text(
                text = when (timerState) {
                    "ACTIVE" -> "STAY DEEPLY CONCENTRATED"
                    "BREAK" -> "RESTORATIVE RECOVERY WINDOW"
                    "PAUSED" -> "CONCENTRATION INTERRUPTED"
                    else -> "LAUNCH SPRINT COMPONENT"
                },
                fontSize = 11.sp,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(30.dp))

            // Massive glowing clock countdown
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(240.dp)
                    .drawBehind {
                        drawCircle(
                            color = NeonCyan.copy(alpha = 0.08f)
                        )
                        // Cyber circular frame ticking
                        drawArc(
                            color = NeonCyan,
                            startAngle = -90f,
                            sweepAngle = (secRemaining.toFloat() / (25 * 60)) * 360f,
                            useCenter = false,
                            style = Stroke(width = 8.dp.toPx())
                        )
                    }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formattedTime,
                        fontSize = 48.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "focus minutes",
                        fontSize = 11.sp,
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (timerState != "ACTIVE") {
                    Button(
                        onClick = { viewModel.startPomodoro() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "ENGAGE FOCUS", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { viewModel.pausePomodoro() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPink),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Pause, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "PAUSE SPRINT", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = { viewModel.resetPomodoro() },
                    colors = ButtonDefaults.buttonColors(containerColor = GlassBg),
                    modifier = Modifier
                        .weight(0.5f)
                        .height(50.dp)
                        .border(1.dp, GlassBorder, RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "RESET", color = Color.White)
                }
            }
        }
    }
}


// ==================== TAB 4: VIP PRO REPORTS & VOICE INPUT ====================
@Composable
fun VipTabScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    var inputCommandText by remember { mutableStateOf("") }

    val focusSessionCount by viewModel.focusSessions.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // AI INTUITIVE VOICE DICTATION SIMULATOR
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GlassBg),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "VOICE INPUT & DICTATION COMMANDS",
                        color = NeonCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Quickly add goals or log stats using voice simulation commands! Type commands below.",
                        color = TextPrimary,
                        fontSize = 13.sp
                    )

                    OutlinedTextField(
                        value = inputCommandText,
                        onValueChange = { inputCommandText = it },
                        placeholder = { Text("e.g. 'Task Read Books' or 'Water'") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = NeonCyan
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("voice_command_input")
                    )

                    Button(
                        onClick = {
                            if (inputCommandText.isNotBlank()) {
                                viewModel.parseVoiceCommand(inputCommandText)
                                inputCommandText = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("voice_command_submit")
                    ) {
                        Text(text = "EXECUTE COMMAND", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // WEEKLY EXCEL / PDF REPORT WRITER
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GlassBg),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, NeonPink, RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null, tint = NeonPink)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "WEEKLY REPORT PDF WRITER",
                            color = NeonPink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    Text(
                        text = "Compile goals accuracy records, habits streaks logs, sleep profiles, and levels progression instantly into a printable report PDF stored local in your device.",
                        color = Color.White,
                        fontSize = 13.sp
                    )

                    Button(
                        onClick = { viewModel.exportTasksToPdf(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPink),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("export_pdf_btn")
                    ) {
                        Text(text = "EXPORT PRODUCTIVITY PDF", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // COMPANION LEVEL BADGES ACHIEVED
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GlassBg),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "OPERATIVE PRODUCTIVITY BADGES",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BadgeIcon("🏆", "Adept Level")
                        BadgeIcon("🔥", "Streak Titan")
                        BadgeIcon("⏱️", "Focus Guru")
                        BadgeIcon("💧", "Hydrated")
                    }
                }
            }
        }
    }
}

@Composable
fun BadgeIcon(emoji: String, subtitle: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(70.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(50.dp)
                .background(Color(0x1A00E5FF), CircleShape)
                .border(1.dp, NeonCyan, CircleShape)
        ) {
            Text(text = emoji, fontSize = 22.sp)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = subtitle, fontSize = 10.sp, color = Color.White, textAlign = TextAlign.Center)
    }
}
