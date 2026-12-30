package com.example.kmrltimetable.ui.admin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.kmrltimetable.data.local.entity.TimetableEntity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kmrltimetable.ui.theme.*

// --------------------------------------------------------------------------
// Admin Panel Root
// --------------------------------------------------------------------------

@Composable
fun AdminScreen(
    viewModel: AdminViewModel,
    isDarkMode: Boolean = false,
    onThemeToggle: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    if (!uiState.isSignedIn) {
        AdminLoginScreen(viewModel, uiState, isDarkMode, onThemeToggle)
    } else {
        AdminDashboardScreen(viewModel, uiState, isDarkMode, onThemeToggle)
    }
}

// --------------------------------------------------------------------------
// Login Screen
// --------------------------------------------------------------------------

@Composable
fun AdminLoginScreen(
    viewModel: AdminViewModel,
    uiState: AdminUiState,
    isDarkMode: Boolean = false,
    onThemeToggle: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        // Top right theme toggle
        IconButton(
            onClick = onThemeToggle,
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
        ) {
            if (isDarkMode) {
                Icon(
                    Icons.Filled.LightMode,
                    contentDescription = "Switch to Light Mode",
                    tint = Color(0xFFFFD54F)
                )
            } else {
                Icon(
                    Icons.Filled.DarkMode,
                    contentDescription = "Switch to Dark Mode",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(8.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header
                    Box(
                        modifier = Modifier.size(64.dp).background(KmrlTeal, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
                    }

                    Text("Admin Panel", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                    Text("KMRL Timetable Management", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Admin Email") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = KmrlTeal) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KmrlTeal,
                            focusedLabelColor = KmrlTeal,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = KmrlTeal) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KmrlTeal,
                            focusedLabelColor = KmrlTeal,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )

                    // Error message
                    AnimatedVisibility(visible = uiState.error != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(uiState.error ?: "", modifier = Modifier.padding(12.dp), color = Color(0xFFC62828), style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Button(
                        onClick = { viewModel.signIn(email, password) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = KmrlTeal),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !uiState.isLoading && email.isNotBlank() && password.isNotBlank()
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Sign In", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

// --------------------------------------------------------------------------
// Admin Dashboard
// --------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel,
    uiState: AdminUiState,
    isDarkMode: Boolean = false,
    onThemeToggle: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Calendar", "Timetables", "Sync")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Panel", fontWeight = FontWeight.Bold, color = Color.White) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = KmrlTeal),
                actions = {
                    IconButton(onClick = onThemeToggle) {
                        if (isDarkMode) {
                            Icon(
                                Icons.Filled.LightMode,
                                contentDescription = "Switch to Light Mode",
                                tint = Color(0xFFFFD54F)
                            )
                        } else {
                            Icon(
                                Icons.Filled.DarkMode,
                                contentDescription = "Switch to Dark Mode",
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.loadAdminData(context) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                    IconButton(onClick = { viewModel.signOut() }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = Color.White)
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            // Success / Error banners
            uiState.successMessage?.let { msg ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32))
                        Spacer(Modifier.width(8.dp))
                        Text(msg, color = Color(0xFF2E7D32), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.clearMessages() }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFF2E7D32))
                        }
                    }
                }
            }

            uiState.error?.let { err ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFC62828))
                        Spacer(Modifier.width(8.dp))
                        Text(err, color = Color(0xFFC62828), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.clearMessages() }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFFC62828))
                        }
                    }
                }
            }

            // Tab bar
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = KmrlTeal
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(selected = selectedTab == index, onClick = { selectedTab = index }) {
                        Text(title, modifier = Modifier.padding(vertical = 12.dp), color = if (selectedTab == index) KmrlTeal else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = KmrlTeal)
                }
            } else {
                when (selectedTab) {
                    0 -> CalendarTab(viewModel, uiState)
                    1 -> TimetablesTab(uiState, viewModel)
                    2 -> SyncTab(uiState, viewModel)
                }
            }
        }
    }
}

// --------------------------------------------------------------------------
// Tab 1: Calendar (Date Assignments)
// --------------------------------------------------------------------------

@Composable
fun CalendarTab(viewModel: AdminViewModel, uiState: AdminUiState) {
    val next14Days = remember { viewModel.getNext14Days() }
    var showAssignDialog by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf("") }
    var selectedDateLabel by remember { mutableStateOf("") }

    var showWeekdayDialog by remember { mutableStateOf(false) }
    var showSundayDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("DEFAULT TIMETABLES", style = MaterialTheme.typography.labelLarge, color = KmrlTeal, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 2.dp))
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Weekday default row (Mon-Sat)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).background(KmrlTeal, CircleShape))
                                Spacer(Modifier.width(8.dp))
                                Text("Default Weekday (Mon–Sat)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = uiState.weekdayDefault ?: "Not set",
                                fontSize = 12.sp,
                                color = KmrlTeal,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(start = 16.dp)
                            )
                        }
                        Button(
                            onClick = { showWeekdayDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = KmrlTeal),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Change", fontSize = 12.sp)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Sunday default row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).background(sundayAccent(), CircleShape))
                                Spacer(Modifier.width(8.dp))
                                Text("Default Sunday", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = uiState.sundayDefault ?: "Not set",
                                fontSize = 12.sp,
                                color = sundayAccent(),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(start = 16.dp)
                            )
                        }
                        Button(
                            onClick = { showSundayDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7B1FA2)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Change", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("NEXT 14 DAYS (DATE OVERRIDES)", style = MaterialTheme.typography.labelLarge, color = KmrlTeal, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 2.dp))
        }

        items(next14Days) { (date, label) ->
            val assignedTimetable = uiState.dateAssignments[date]

            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = if (assignedTimetable != null) KmrlTeal.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(8.dp).background(
                                if (assignedTimetable != null) KmrlLime else MaterialTheme.colorScheme.outlineVariant,
                                CircleShape
                            )
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(label, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                            Text(
                                if (assignedTimetable != null) "Override: $assignedTimetable"
                                else "Default timetable",
                                color = if (assignedTimetable != null) KmrlTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = if (assignedTimetable != null) FontWeight.Medium else FontWeight.Normal
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = {
                                selectedDate = date
                                selectedDateLabel = label
                                showAssignDialog = true
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = KmrlTeal, modifier = Modifier.size(20.dp))
                        }
                        if (assignedTimetable != null) {
                            IconButton(
                                onClick = { viewModel.removeDateAssignment(date) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Remove override", tint = Color(0xFFC62828), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWeekdayDialog) {
        AssignTimetableDialog(
            dateLabel       = "Default Weekday Timetable (Mon–Sat)",
            timetables      = uiState.timetables,
            currentAssigned = uiState.weekdayDefault,
            onDismiss       = { showWeekdayDialog = false },
            onConfirm       = { timetableName ->
                viewModel.setDefaultWeekdayTimetable(timetableName)
                showWeekdayDialog = false
            }
        )
    }

    if (showSundayDialog) {
        AssignTimetableDialog(
            dateLabel       = "Default Sunday Timetable",
            timetables      = uiState.timetables,
            currentAssigned = uiState.sundayDefault,
            onDismiss       = { showSundayDialog = false },
            onConfirm       = { timetableName ->
                viewModel.setDefaultSundayTimetable(timetableName)
                showSundayDialog = false
            }
        )
    }

    if (showAssignDialog) {
        AssignTimetableDialog(
            dateLabel       = selectedDateLabel,
            timetables      = uiState.timetables,
            currentAssigned = uiState.dateAssignments[selectedDate],
            onDismiss       = { showAssignDialog = false },
            onConfirm       = { timetableName ->
                viewModel.assignTimetableToDate(selectedDate, timetableName)
                showAssignDialog = false
            }
        )
    }
}

// --------------------------------------------------------------------------
// Assignment Dialog with Search & Filters
// --------------------------------------------------------------------------

@Composable
fun AssignTimetableDialog(
    dateLabel: String,
    timetables: List<TimetableEntity>,
    currentAssigned: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var selected by remember { mutableStateOf(currentAssigned ?: timetables.firstOrNull()?.name ?: "") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }

    val categories = listOf("ALL", "WEEKDAY", "SUNDAY", "FESTIVAL", "SPECIAL")

    val filteredTimetables = remember(timetables, searchQuery, selectedCategory) {
        timetables.filter { tt ->
            val matchesSearch = searchQuery.isBlank() ||
                tt.name.contains(searchQuery, ignoreCase = true) ||
                tt.type.contains(searchQuery, ignoreCase = true)
            val matchesCat = when (selectedCategory) {
                "ALL" -> true
                "WEEKDAY" -> tt.type.equals("WEEKDAY", ignoreCase = true)
                "SUNDAY" -> tt.type.equals("SUNDAY", ignoreCase = true)
                "FESTIVAL" -> tt.type.equals("FESTIVAL", ignoreCase = true)
                "SPECIAL" -> tt.type.equals("SPECIAL", ignoreCase = true)
                else -> true
            }
            matchesSearch && matchesCat
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text("Assign Timetable", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(dateLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Search field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search (e.g. 16W, Sunday)...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = KmrlTeal, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KmrlTeal,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(8.dp)
                )

                Spacer(Modifier.height(8.dp))

                // Category chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories) { cat ->
                        val isSel = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSel) KmrlTeal else MaterialTheme.colorScheme.surface,
                            border = if (isSel) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.clickable { selectedCategory = cat }
                        ) {
                            Text(
                                text = cat,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    "Showing ${filteredTimetables.size} of ${timetables.size} timetables",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(6.dp))

                // Scrollable List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (filteredTimetables.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text("No matching timetables found", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(filteredTimetables) { tt ->
                            val isCurrentSelected = selected == tt.name
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        if (isCurrentSelected) KmrlTeal else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selected = tt.name },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isCurrentSelected) KmrlTeal.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isCurrentSelected,
                                        onClick = { selected = tt.name },
                                        colors = RadioButtonDefaults.colors(selectedColor = KmrlTeal),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tt.name, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TypeBadge(tt.type)
                                            tt.trainCount?.let { count ->
                                                Text("$count trains", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected) },
                colors = ButtonDefaults.buttonColors(containerColor = KmrlTeal),
                enabled = selected.isNotBlank()
            ) {
                Text("Assign")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}

// --------------------------------------------------------------------------
// Tab 2: Timetables list with Search & Category Filters
// --------------------------------------------------------------------------

@Composable
fun TimetablesTab(uiState: AdminUiState, viewModel: AdminViewModel) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var timetableToDelete by remember { mutableStateOf<TimetableEntity?>(null) }
    val categories = listOf("ALL", "WEEKDAY", "SUNDAY", "FESTIVAL", "SPECIAL")

    // Delete confirmation dialog
    timetableToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { timetableToDelete = null },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFE53935)) },
            title = { Text("Delete Timetable") },
            text = {
                Text(
                    "Are you sure you want to delete '${target.name}'?\n\nThis will permanently remove all associated trips and stop timings from the database."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTimetable(target)
                        timetableToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { timetableToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    val filtered = remember(uiState.timetables, searchQuery, selectedCategory) {
        uiState.timetables.filter { tt ->
            val matchesSearch = searchQuery.isBlank() ||
                tt.name.contains(searchQuery, ignoreCase = true) ||
                tt.type.contains(searchQuery, ignoreCase = true)
            val matchesCat = when (selectedCategory) {
                "ALL" -> true
                "WEEKDAY" -> tt.type.equals("WEEKDAY", ignoreCase = true)
                "SUNDAY" -> tt.type.equals("SUNDAY", ignoreCase = true)
                "FESTIVAL" -> tt.type.equals("FESTIVAL", ignoreCase = true)
                "SPECIAL" -> tt.type.equals("SPECIAL", ignoreCase = true)
                else -> true
            }
            matchesSearch && matchesCat
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("AVAILABLE TIMETABLES", style = MaterialTheme.typography.labelLarge, color = KmrlTeal, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
        }

        item {
            // Search field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by name or type...", fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = KmrlTeal) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KmrlTeal,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                shape = RoundedCornerShape(10.dp)
            )
        }

        item {
            // Category chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    val isSel = selectedCategory == cat
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSel) KmrlTeal else MaterialTheme.colorScheme.surface,
                        border = if (isSel) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.clickable { selectedCategory = cat }
                    ) {
                        Text(
                            text = cat,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontSize = 12.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Showing ${filtered.size} of ${uiState.timetables.size} timetables",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (filtered.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("No timetables found matching filters", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(filtered) { timetable ->
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val stripeColor = when (timetable.type.uppercase()) {
                            "WEEKDAY" -> KmrlTeal
                            "SUNDAY" -> sundayAccent()
                            "FESTIVAL" -> Color(0xFFE65100)
                            "SPECIAL" -> Color(0xFF00838F)
                            else -> KmrlTeal
                        }
                        Box(modifier = Modifier.width(6.dp).fillMaxHeight().background(stripeColor))
                        Column(modifier = Modifier.weight(1f).padding(14.dp)) {
                            Text(timetable.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(4.dp))
                            TypeBadge(timetable.type)
                            timetable.notes?.let {
                                Spacer(Modifier.height(2.dp))
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        timetable.trainCount?.let { count ->
                            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 6.dp)) {
                                Text("$count", fontWeight = FontWeight.Bold, color = KmrlTeal, fontSize = 18.sp)
                                Text("trains", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(
                            onClick = { timetableToDelete = timetable },
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Delete timetable",
                                tint = Color(0xFFE53935)
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                colors = CardDefaults.cardColors(containerColor = KmrlTeal.copy(alpha = 0.05f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = KmrlTeal)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "To add new timetables, use the Python import script on your PC. New timetables will appear here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/** Purple marks Sunday timetables; the lighter tone keeps it readable on dark surfaces. */
@Composable
private fun sundayAccent(): Color = if (MaterialTheme.colorScheme.isDark) Color(0xFFBA68C8) else Color(0xFF7B1FA2)

@Composable
fun TypeBadge(type: String) {
    val isDark = MaterialTheme.colorScheme.isDark
    val (bgColor, textColor) = when (type.uppercase()) {
        "WEEKDAY" -> Pair(KmrlTeal.copy(alpha = 0.15f), KmrlTeal)
        "SUNDAY" -> Pair(Color(0xFF7B1FA2).copy(alpha = 0.15f), sundayAccent())
        "FESTIVAL" -> Pair(Color(0xFFE65100).copy(alpha = 0.15f), if (isDark) Color(0xFFFFB74D) else Color(0xFFB34700))
        "SPECIAL" -> Pair(Color(0xFF00838F).copy(alpha = 0.15f), if (isDark) Color(0xFF4DD0E1) else Color(0xFF006978))
        else -> Pair(KmrlTeal.copy(alpha = 0.15f), KmrlTeal)
    }
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = bgColor
    ) {
        Text(
            text = type.uppercase(),
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

// --------------------------------------------------------------------------
// Tab 3: Sync Status
// --------------------------------------------------------------------------

@Composable
fun SyncTab(uiState: AdminUiState, viewModel: AdminViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val otaVersion = remember(uiState.lastSyncTime) { 
        com.example.kmrltimetable.data.remote.OtaSyncManager.getCurrentVersion(context) 
    }
    val lastOtaSync = remember(uiState.lastSyncTime) { 
        com.example.kmrltimetable.data.remote.OtaSyncManager.getLastSyncTime(context) 
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("OVER-THE-AIR (OTA) CLOUD SYNC", style = MaterialTheme.typography.labelLarge, color = KmrlTeal, fontWeight = FontWeight.Bold)
        }
        item {
            InfoCard(label = "Cloud Timetable Version", value = otaVersion, icon = Icons.Outlined.CloudDownload)
        }
        item {
            InfoCard(label = "Last Cloud OTA Sync", value = lastOtaSync ?: "Never", icon = Icons.Outlined.Schedule)
        }
        item {
            Button(
                onClick = { viewModel.syncFromCloud(context, force = true) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KmrlTeal),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Sync from Cloud (OTA)", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text("FIREBASE & LOCAL DATABASE", style = MaterialTheme.typography.labelLarge, color = KmrlTeal, fontWeight = FontWeight.Bold)
        }
        item {
            InfoCard(label = "Firebase Config Version", value = "v${uiState.configVersion}", icon = Icons.Outlined.CloudSync)
        }
        item {
            InfoCard(label = "Active Date Overrides", value = "${uiState.dateAssignments.size} dates", icon = Icons.Outlined.CalendarMonth)
        }
        item {
            OutlinedButton(
                onClick = { viewModel.reloadBundledDatabase(context) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = KmrlTeal),
                border = BorderStroke(1.5.dp, KmrlTeal),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Storage, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Reload from Bundled APK Assets", fontWeight = FontWeight.Bold)
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("How Cloud Timetable Sync Works", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text("• When a timetable Excel file is uploaded via GitHub or Web Admin, cloud automation processes it into a compressed database.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("• The app checks for new timetables automatically in the background (every 15 min).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("• Download is compressed (~2.5 MB) and completes in seconds over WiFi or mobile data.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("• No laptop, command line, or APK rebuild needed!", style = MaterialTheme.typography.bodySmall, color = KmrlTeal, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun InfoCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(40.dp).background(KmrlTeal.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = KmrlTeal, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
            }
        }
    }
}
