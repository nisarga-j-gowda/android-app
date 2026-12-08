package com.example.chidu

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.chidu.ui.theme.ChiduTheme
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random


// --- 1. DATA AND CONSTANTS ---

data class Expense(
    val id: Int = Random.nextInt(),
    val name: String,
    val amount: Double,
    val category: String,
    val date: String
)

val initialExpenses = listOf(
    Expense(name = "Groceries", amount = 755.50, category = "Food", date = "2025-10-25"),
    Expense(name = "Gas Bill", amount = 550.00, category = "Utilities", date = "2025-10-24"),
    Expense(name = "Movie Tickets", amount = 220.00, category = "Entertainment", date = "2025-10-23"),
    Expense(name = "Salary Deposit", amount = 15000.00, category = "Income", date = "2025-10-22"),
    Expense(name = "Coffee", amount = 45.00, category = "Food", date = "2025-10-21"),
    Expense(name = "New Shoes", amount = 999.99, category = "Shopping", date = "2025-10-20"),
    Expense(name = "Rent Payment", amount = 8000.00, category = "Housing", date = "2025-10-15"),
    Expense(name = "Electric Bill", amount = 1200.00, category = "Utilities", date = "2025-09-30"),
    Expense(name = "Dinner Out", amount = 650.00, category = "Food", date = "2025-09-18"),
    Expense(name = "Bonus", amount = 5000.00, category = "Income", date = "2025-09-05")
)

val expenseCategories = listOf("Food", "Utilities", "Entertainment", "Shopping", "Housing", "Income", "Other")

val indianRupeeFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).apply {
    maximumFractionDigits = 2
}

val categoryColors = mapOf(
    "Food" to Color(0xFFE57373),
    "Utilities" to Color(0xFF64B5F6),
    "Entertainment" to Color(0xFFFFB74D),
    "Shopping" to Color(0xFFBA68C8),
    "Housing" to Color(0xFF4DB6AC),
    "Income" to Color(0xFF81C784),
    "Other" to Color(0xFF90A4AE)
)

enum class BottomNavScreen(val title: String, val icon: ImageVector) {
    Dashboard("Dashboard", Icons.Default.Dashboard),
    Analytics("Analytics", Icons.Default.Assessment),
    Settings("Settings", Icons.Default.Settings),
    Profile("Profile", Icons.Default.AccountCircle)
}

// --- 2. MAIN ACTIVITY & NAVIGATION ---

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ChiduTheme {
                // A surface container using the 'background' color from the theme
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var isLoggedIn by rememberSaveable { mutableStateOf(false) }

                    if (isLoggedIn) {
                        MainAppScreen(onLogout = { isLoggedIn = false })
                    } else {
                        var showCreateAccountDialog by rememberSaveable { mutableStateOf(false) }
                        val context = LocalContext.current

                        LoginScreen(
                            onLoginSuccess = {
                                Toast.makeText(context, "Welcome to MyRupee!", Toast.LENGTH_SHORT).show()
                                isLoggedIn = true
                            },
                            onCreateAccount = { showCreateAccountDialog = true }
                        )

                        if (showCreateAccountDialog) {
                            CreateAccountDialog(
                                onDismiss = { showCreateAccountDialog = false },
                                onAccountCreate = {
                                    Toast.makeText(context, "Account request for $it submitted. Please check your email!", Toast.LENGTH_LONG).show()
                                    showCreateAccountDialog = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MainAppScreen(onLogout: () -> Unit) {
    val expensesState = remember { mutableStateOf(initialExpenses.sortedByDescending { it.date }) }
    var currentScreen by rememberSaveable { mutableStateOf(BottomNavScreen.Dashboard) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                BottomNavScreen.entries.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = currentScreen == screen,
                        onClick = { currentScreen = screen }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentScreen) {
                BottomNavScreen.Dashboard -> ExpenseTrackerScreen(expensesState = expensesState)
                BottomNavScreen.Analytics -> AnalyticsScreen(expenses = expensesState.value)
                BottomNavScreen.Settings -> SettingsScreen()
                BottomNavScreen.Profile -> ProfileScreen(onLogout = onLogout)
            }
        }
    }
}

// --- 3. SCREEN COMPOSABLES ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseTrackerScreen(
    expensesState: MutableState<List<Expense>>
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var sortOrder by rememberSaveable { mutableStateOf("Date_Desc") }

    val sortedExpenses = remember(expensesState.value, sortOrder) {
        when (sortOrder) {
            "Date_Asc" -> expensesState.value.sortedBy { it.date }
            "Amount_Desc" -> expensesState.value.sortedByDescending { it.amount }
            "Amount_Asc" -> expensesState.value.sortedBy { it.amount }
            else -> expensesState.value.sortedByDescending { it.date }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("MyRupee Dashboard", fontWeight = FontWeight.Bold) },
                actions = {
                    SortMenu(currentSort = sortOrder, onSortChange = { sortOrder = it })
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Transaction")
            }
        }
    ) { paddingValues ->

        if (showAddDialog) {
            AddTransactionDialog(
                onDismiss = { showAddDialog = false },
                onAddTransaction = { newExpense ->
                    expensesState.value = (listOf(newExpense) + expensesState.value).sortedByDescending { it.date }
                    showAddDialog = false
                }
            )
        }

        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                TotalBalanceCard(expenses = expensesState.value)
            }

            item {
                DashboardSummary(expenses = expensesState.value)
            }

            item {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(sortedExpenses, key = { it.id }) { expense ->
                ExpenseItemRow(expense = expense)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(expenses: List<Expense>) {
    val spendingExpenses = expenses.filter { it.category != "Income" }
    val categoryTotals = spendingExpenses
        .groupBy { it.category }
        .mapValues { (_, expenses) -> expenses.sumOf { it.amount } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Analytics") }
            )
        }
    ) { paddingValues ->
        if (spendingExpenses.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text("No expense data to analyze.")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text("Expense Breakdown", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(16.dp))
                    ExpensePieChart(categoryTotals = categoryTotals)
                }

                item {
                    CategoryBreakdownList(categoryTotals = categoryTotals)
                }
            }
        }
    }
}

@Composable
fun ExpensePieChart(categoryTotals: Map<String, Double>) {
    val total = categoryTotals.values.sum()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(200.dp)) {
            var startAngle = 0f
            categoryTotals.forEach { (category, amount) ->
                val sweepAngle = (amount / total * 360).toFloat()
                val color = categoryColors[category] ?: Color.Gray
                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = true
                )
                startAngle += sweepAngle
            }
        }
    }
}

@Composable
fun CategoryBreakdownList(categoryTotals: Map<String, Double>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        categoryTotals.forEach { (category, total) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .background(categoryColors[category] ?: Color.Gray, shape = CircleShape)
                )
                Spacer(Modifier.width(8.dp))
                Text(category, modifier = Modifier.weight(1f))
                Text(
                    indianRupeeFormat.format(total),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    var isDarkMode by rememberSaveable { mutableStateOf(false) }
    var enableNotifications by rememberSaveable { mutableStateOf(true) }
    var currency by rememberSaveable { mutableStateOf("INR") }
    var currencyMenuExpanded by remember { mutableStateOf(false) }
    val currencies = listOf("INR", "USD", "EUR", "GBP")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(vertical = 8.dp)
        ) {
            item {
                SettingsGroup(title = "Appearance") {
                    SettingsToggleItem(
                        title = "Dark Mode",
                        checked = isDarkMode,
                        onCheckedChange = { isDarkMode = it },
                        icon = Icons.Default.Brightness4
                    )
                }
            }
            item {
                SettingsGroup(title = "General") {
                    SettingsToggleItem(
                        title = "Enable Notifications",
                        checked = enableNotifications,
                        onCheckedChange = { enableNotifications = it },
                        icon = Icons.Default.Notifications
                    )
                    SettingsClickableItem(
                        title = "Default Currency",
                        value = currency,
                        icon = Icons.Default.AttachMoney
                    ) {
                        currencyMenuExpanded = true
                    }
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        DropdownMenu(
                            expanded = currencyMenuExpanded,
                            onDismissRequest = { currencyMenuExpanded = false }
                        ) {
                            currencies.forEach { currencyOption ->
                                DropdownMenuItem(
                                    text = { Text(currencyOption) },
                                    onClick = {
                                        currency = currencyOption
                                        currencyMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
            item {
                SettingsGroup(title = "About") {
                    SettingsClickableItem(title = "Privacy Policy", icon = Icons.Default.Shield) {}
                    SettingsClickableItem(title = "Terms of Service", icon = Icons.Default.Description) {}
                    SettingsClickableItem(title = "App Version", value = "1.0.0", icon = Icons.Default.Info) {}
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(onLogout: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = "Profile Picture",
                modifier = Modifier.size(100.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            Text("Chidu", style = MaterialTheme.typography.headlineSmall)
            Text("chidu@example.com", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
            Spacer(Modifier.height(32.dp))

            SettingsClickableItem(title = "Edit Profile", icon = Icons.Default.Edit) {}
            HorizontalDivider()
            SettingsClickableItem(title = "Change Password", icon = Icons.Default.Lock) {}
            HorizontalDivider()

            Spacer(Modifier.weight(1f))
            Button(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Logout")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit, onCreateAccount: () -> Unit) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF6200EE),
                        Color(0xFF03DAC5)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Welcome to MyRupee", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Spacer(Modifier.height(32.dp))

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username", color = Color.White) },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color.White) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White,
                    focusedLabelColor = Color.White,
                    unfocusedLabelColor = Color.White,
                    cursorColor = Color.White,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password", color = Color.White) },
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White) },
                trailingIcon = {
                    val image = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(image, contentDescription = "Toggle password visibility", tint = Color.White)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White,
                    focusedLabelColor = Color.White,
                    unfocusedLabelColor = Color.White,
                    cursorColor = Color.White,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    if (username.isNotBlank() && password.isNotBlank()) {
                        onLoginSuccess()
                    } else {
                        Toast.makeText(context, "Please enter username and password", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF6200EE))
            ) {
                Text("Login", style = MaterialTheme.typography.bodyLarge)
            }
            TextButton(onClick = onCreateAccount) {
                Text("Don't have an account? Create one", color = Color.White)
            }
        }
    }
}

// --- 4. REUSABLE COMPONENTs ---

@Composable
fun SortMenu(currentSort: String, onSortChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val sortOptions = mapOf(
        "Date_Desc" to "Newest First",
        "Date_Asc" to "Oldest First",
        "Amount_Desc" to "Amount (High)",
        "Amount_Asc" to "Amount (Low)"
    )

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Sort Options")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            sortOptions.forEach { (key, value) ->
                DropdownMenuItem(
                    text = { Text(value) },
                    onClick = {
                        onSortChange(key)
                        expanded = false
                    },
                    leadingIcon = {
                        if (key == currentSort) {
                            Icon(Icons.Default.Check, contentDescription = "Selected")
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun AddTransactionDialog(onDismiss: () -> Unit, onAddTransaction: (Expense) -> Unit) {
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(expenseCategories.first()) }
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Transaction") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Transaction Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { char -> char.isDigit() || char == '.' } },
                    label = { Text("Amount (in Rupees)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(onClick = { expanded = true })
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(selectedCategory, style = MaterialTheme.typography.bodyLarge)
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        expenseCategories.forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category) },
                                onClick = {
                                    selectedCategory = category
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (name.isNotBlank() && amount != null && amount > 0) {
                        val newExpense = Expense(name = name, amount = amount, category = selectedCategory, date = currentDate)
                        onAddTransaction(newExpense)
                    } else {
                        Toast.makeText(context, "Please enter valid details.", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = name.isNotBlank() && amountText.toDoubleOrNull() != null
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun DashboardSummary(expenses: List<Expense>) {
    val totalIncome = expenses.filter { it.category == "Income" }.sumOf { it.amount }
    val totalExpense = expenses.filter { it.category != "Income" }.sumOf { it.amount }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SummaryBox(title = "Total Income", amount = totalIncome, color = Color(0xFF4CAF50), icon = Icons.AutoMirrored.Filled.TrendingUp, modifier = Modifier.weight(1f))
        SummaryBox(title = "Total Expenses", amount = totalExpense, color = Color(0xFFF44336), icon = Icons.AutoMirrored.Filled.TrendingDown, modifier = Modifier.weight(1f))
    }

    Spacer(modifier = Modifier.height(16.dp))
    CategoryBreakdownCard(expenses = expenses.filter { it.category != "Income" })
}

@Composable
fun SummaryBox(title: String, amount: Double, color: Color, icon: ImageVector, modifier: Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.15f)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(4.dp))
                Text(title, style = MaterialTheme.typography.labelMedium, color = color)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = indianRupeeFormat.format(amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
fun CategoryBreakdownCard(expenses: List<Expense>) {
    val spendingExpenses = expenses.filter { it.category != "Income" }
    val totalSpending = spendingExpenses.sumOf { it.amount }
    val categoryTotals = spendingExpenses
        .groupBy { it.category }
        .mapValues { (_, expenses) -> expenses.sumOf { it.amount } }
        .toList()
        .sortedByDescending { it.second }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Category Breakdown (Expenses)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            if (categoryTotals.isEmpty()) {
                Text("No expense data available.", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
            } else {
                categoryTotals.forEach { (category, total) ->
                    val percentage = if (totalSpending > 0) (total / totalSpending * 100).toFloat() else 0f
                    CategoryProgressRow(
                        category = category,
                        total = total,
                        percentage = percentage,
                        color = categoryColors[category] ?: Color.Gray
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun CategoryProgressRow(category: String, total: Double, percentage: Float, color: Color) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(category, style = MaterialTheme.typography.bodyMedium)
            Text(
                indianRupeeFormat.format(total),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { percentage / 100f },
            modifier = Modifier.fillMaxWidth(),
            color = color,
        )
    }
}

@Composable
fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        content()
    }
}

@Composable
fun SettingsToggleItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
fun SettingsClickableItem(
    title: String,
    value: String? = null,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    }
}

@Composable
fun CreateAccountDialog(onDismiss: () -> Unit, onAccountCreate: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Account") },
        text = { Text("This is a placeholder for account creation.") },
        confirmButton = {
            Button(onClick = { onAccountCreate("user@example.com") }) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun TotalBalanceCard(expenses: List<Expense>) {
    val totalIncome = expenses.filter { it.category == "Income" }.sumOf { it.amount }
    val totalExpense = expenses.filter { it.category != "Income" }.sumOf { it.amount }
    val balance = totalIncome - totalExpense

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Total Balance", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                text = indianRupeeFormat.format(balance),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = if (balance >= 0) Color(0xFF4CAF50) else Color(0xFFF44336)
            )
        }
    }
}

@Composable
fun ExpenseItemRow(expense: Expense) {
    val isIncome = expense.category == "Income"
    // val color = if (isIncome) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurface // Removed unused variable
    val sign = if (isIncome) "+" else "-"
    val icon = when (expense.category) {
        "Food" -> Icons.Default.Fastfood
        "Utilities" -> Icons.AutoMirrored.Filled.ReceiptLong
        "Entertainment" -> Icons.Default.Movie
        "Shopping" -> Icons.Default.ShoppingCart
        "Housing" -> Icons.Default.Home
        "Income" -> Icons.Default.AttachMoney
        else -> Icons.AutoMirrored.Filled.Label
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = expense.category,
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = (categoryColors[expense.category] ?: Color.Gray).copy(alpha = 0.1f),
                        shape = CircleShape
                    )
                    .padding(8.dp),
                tint = categoryColors[expense.category] ?: Color.Gray
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(expense.name, fontWeight = FontWeight.Bold)
                Text(expense.date, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Text(
                text = "$sign${indianRupeeFormat.format(expense.amount)}",
                color = if (isIncome) Color(0xFF4CAF50) else Color(0xFFF44336),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}