package com.example.ui.workspaces

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.BazarCategory
import com.example.model.BazarItem
import com.example.model.LoanDirection
import com.example.model.LoanEntry
import com.example.model.ReminderItem
import com.example.model.ReminderPriority
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberNavy
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonViolet
import com.example.viewmodel.DataUiState
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    remindersState: DataUiState<List<ReminderItem>>,
    onBack: () -> Unit,
    onAddReminder: (String, String, String, ReminderPriority) -> Unit,
    onToggleReminder: (ReminderItem) -> Unit,
    onDeleteReminder: (String) -> Unit
) {
    BackHandler { onBack() }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = DeepMidnight,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberNavy),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Reminders", style = MaterialTheme.typography.titleLarge) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = ElectricCyan,
                contentColor = DeepMidnight,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_reminder_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add reminder")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (remindersState) {
                is DataUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = ElectricCyan
                    )
                }
                is DataUiState.Error -> {
                    Text(
                        text = remindersState.message,
                        color = CoralAlert,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }
                is DataUiState.Success -> {
                    val items = remindersState.data
                    if (items.isEmpty()) {
                        EmptyWorkspaceState(
                            icon = Icons.Default.NotificationsNone,
                            title = "No reminders yet",
                            subtitle = "Tap + to add a task or schedule reminder."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(items, key = { it.id.ifEmpty { it.hashCode() } }) { item ->
                                val priority = ReminderPriority.fromRaw(item.priority)
                                val priorityColor = when (priority) {
                                    ReminderPriority.HIGH -> CoralAlert
                                    ReminderPriority.MEDIUM -> AmberGlow
                                    ReminderPriority.LOW -> EmeraldPulse
                                }
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = CyberSurfaceElevated,
                                    border = BorderStroke(1.dp, CyberOutline.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = item.completed,
                                            onCheckedChange = { onToggleReminder(item) },
                                            colors = CheckboxDefaults.colors(checkedColor = ElectricCyan)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                textDecoration = if (item.completed) TextDecoration.LineThrough else null,
                                                color = if (item.completed) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            if (item.notes.isNotBlank()) {
                                                Text(
                                                    text = item.notes,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    text = item.dueLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ElectricCyan
                                                )
                                                Text(
                                                    text = priority.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = priorityColor
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onDeleteReminder(item.id) }) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete reminder",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddReminderDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { title, notes, due, priority ->
                onAddReminder(title, notes, due, priority)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddReminderDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, ReminderPriority) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueLabel by remember { mutableStateOf("Today, 6:00 PM") }
    var priority by remember { mutableStateOf(ReminderPriority.MEDIUM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberNavy,
        title = { Text("New Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueLabel,
                    onValueChange = { dueLabel = it },
                    label = { Text("When") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReminderPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, notes, dueLabel, priority) },
                enabled = title.trim().isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessBazarScreen(
    bazarState: DataUiState<List<BazarItem>>,
    defaultBuyerName: String,
    onBack: () -> Unit,
    onAddItem: (String, String, Double, String, BazarCategory) -> Unit,
    onDeleteItem: (String) -> Unit,
    onAskAiSummary: (String) -> Unit
) {
    BackHandler { onBack() }
    var showAddDialog by remember { mutableStateOf(false) }
    val currency = remember { NumberFormat.getNumberInstance(Locale.getDefault()) }

    Scaffold(
        containerColor = DeepMidnight,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberNavy),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Mess Bazar", style = MaterialTheme.typography.titleLarge) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = ElectricCyan,
                contentColor = DeepMidnight,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_bazar_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add bazar expense")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (bazarState) {
                is DataUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = ElectricCyan
                    )
                }
                is DataUiState.Error -> {
                    Text(
                        text = bazarState.message,
                        color = CoralAlert,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }
                is DataUiState.Success -> {
                    val items = bazarState.data
                    val totalCost = items.sumOf { it.cost }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = CyberSurface,
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "TOTAL BAZAR SPENT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricCyan
                                        )
                                        Text(
                                            text = currency.format(totalCost),
                                            style = MaterialTheme.typography.displaySmall,
                                            color = Color.White
                                        )
                                    }
                                    Text(
                                        text = "${items.size} items",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NeonViolet
                                    )
                                }
                                if (items.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            val summaryPrompt = buildString {
                                                append("Analyze my Mess Bazar expenses (Total: ${currency.format(totalCost)}) and summarize spending by buyer and category with 2 money-saving tips:\n")
                                                items.take(25).forEach {
                                                    append("- ${it.itemName} (${it.quantityLabel}): ${it.cost} by ${it.buyerName} [${it.category}]\n")
                                                }
                                            }
                                            onAskAiSummary(summaryPrompt)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NeonViolet,
                                            contentColor = DeepMidnight
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Summarize with AI", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (items.isEmpty()) {
                            EmptyWorkspaceState(
                                icon = Icons.Default.ShoppingBag,
                                title = "No bazar items logged",
                                subtitle = "Track groceries, meat, dairy, and shared mess purchases."
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(items, key = { it.id.ifEmpty { it.hashCode() } }) { item ->
                                    val cat = BazarCategory.fromRaw(item.category)
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = CyberSurfaceElevated,
                                        border = BorderStroke(1.dp, CyberOutline.copy(alpha = 0.6f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${item.itemName} • ${item.quantityLabel}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Bought by ${item.buyerName} • ${cat.label}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = currency.format(item.cost),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldPulse
                                            )
                                            IconButton(onClick = { onDeleteItem(item.id) }) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete bazar item",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddBazarDialog(
            defaultBuyerName = defaultBuyerName,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, qty, cost, buyer, cat ->
                onAddItem(name, qty, cost, buyer, cat)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddBazarDialog(
    defaultBuyerName: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Double, String, BazarCategory) -> Unit
) {
    var itemName by remember { mutableStateOf("") }
    var quantityLabel by remember { mutableStateOf("1 kg") }
    var costText by remember { mutableStateOf("") }
    var buyerName by remember { mutableStateOf(defaultBuyerName.ifBlank { "Me" }) }
    var category by remember { mutableStateOf(BazarCategory.GROCERIES) }
    val parsedCost = costText.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberNavy,
        title = { Text("Log Bazar Expense") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = { Text("Item Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantityLabel,
                        onValueChange = { quantityLabel = it },
                        label = { Text("Qty") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it },
                        label = { Text("Cost") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = buyerName,
                    onValueChange = { buyerName = it },
                    label = { Text("Bought By") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BazarCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedCost != null && parsedCost >= 0.0) {
                        onConfirm(itemName, quantityLabel, parsedCost, buyerName, category)
                    }
                },
                enabled = itemName.trim().isNotEmpty() && parsedCost != null && parsedCost >= 0.0
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanTrackerScreen(
    loansState: DataUiState<List<LoanEntry>>,
    onBack: () -> Unit,
    onAddLoan: (String, Double, LoanDirection, String) -> Unit,
    onToggleSettled: (LoanEntry) -> Unit,
    onDeleteLoan: (String) -> Unit
) {
    BackHandler { onBack() }
    var showAddDialog by remember { mutableStateOf(false) }
    val currency = remember { NumberFormat.getNumberInstance(Locale.getDefault()) }

    Scaffold(
        containerColor = DeepMidnight,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberNavy),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Loan Tracker", style = MaterialTheme.typography.titleLarge) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = ElectricCyan,
                contentColor = DeepMidnight,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_loan_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add loan entry")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (loansState) {
                is DataUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = ElectricCyan
                    )
                }
                is DataUiState.Error -> {
                    Text(
                        text = loansState.message,
                        color = CoralAlert,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }
                is DataUiState.Success -> {
                    val entries = loansState.data
                    val activeLent = entries
                        .filter { !it.settled && LoanDirection.fromRaw(it.direction) == LoanDirection.LENT }
                        .sumOf { it.amount }
                    val activeBorrowed = entries
                        .filter { !it.settled && LoanDirection.fromRaw(it.direction) == LoanDirection.BORROWED }
                        .sumOf { it.amount }

                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            SummaryMetricCard(
                                label = "YOU LENT",
                                value = currency.format(activeLent),
                                color = EmeraldPulse,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricCard(
                                label = "YOU BORROWED",
                                value = currency.format(activeBorrowed),
                                color = AmberGlow,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (entries.isEmpty()) {
                            EmptyWorkspaceState(
                                icon = Icons.Default.SwapHoriz,
                                title = "No loan entries yet",
                                subtitle = "Tap + to track money you lent or borrowed."
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(entries, key = { it.id.ifEmpty { it.hashCode() } }) { entry ->
                                    val dir = LoanDirection.fromRaw(entry.direction)
                                    val accent = if (dir == LoanDirection.LENT) EmeraldPulse else AmberGlow
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = CyberSurfaceElevated,
                                        border = BorderStroke(1.dp, CyberOutline.copy(alpha = 0.6f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.personName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    textDecoration = if (entry.settled) TextDecoration.LineThrough else null,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${dir.label}${if (entry.note.isNotBlank()) " • ${entry.note}" else ""}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = currency.format(entry.amount),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (entry.settled) MaterialTheme.colorScheme.onSurfaceVariant else accent
                                                )
                                                TextButton(
                                                    onClick = { onToggleSettled(entry) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                                ) {
                                                    Text(
                                                        text = if (entry.settled) "Settled" else "Mark Settled",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (entry.settled) EmeraldPulse else ElectricCyan
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { onDeleteLoan(entry.id) }) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete loan entry",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddLoanDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { person, amount, dir, note ->
                onAddLoan(person, amount, dir, note)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddLoanDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Double, LoanDirection, String) -> Unit
) {
    var personName by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var direction by remember { mutableStateOf(LoanDirection.LENT) }
    var note by remember { mutableStateOf("") }
    val parsedAmount = amountText.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberNavy,
        title = { Text("New Loan Entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = personName,
                    onValueChange = { personName = it },
                    label = { Text("Person Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LoanDirection.entries.forEach { d ->
                        FilterChip(
                            selected = direction == d,
                            onClick = { direction = d },
                            label = { Text(d.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Memo (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedAmount != null && parsedAmount > 0.0) {
                        onConfirm(personName, parsedAmount, direction, note)
                    }
                },
                enabled = personName.trim().isNotEmpty() && parsedAmount != null && parsedAmount > 0.0
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CyberSurface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun EmptyWorkspaceState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ElectricCyan.copy(alpha = 0.8f),
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
