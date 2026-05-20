package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.*
import com.example.ui.ClientViewModel
import com.example.ui.theme.*

// Class to represent a unified operation tuple
data class UnifiedOperation(
    val isEnlevement: Boolean,
    val id: Int,
    val clientId: Int,
    val clientName: String,
    val date: Long,
    val amount: Double,
    val reference: String,
    val detail: String,
    val summary: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TraceCentralScreen(
    viewModel: ClientViewModel,
    onSelectClient: (Int) -> Unit,
    onNavigateToClients: () -> Unit
) {
    val context = LocalContext.current
    val clients by viewModel.clients.collectAsState()
    val enlevements by viewModel.enlevements.collectAsState()
    val versements by viewModel.versements.collectAsState()

    var queryText by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<String?>("ALL") } // ALL, ENLEVEMENT, VERSEMENT

    // Match Client Map for quick lookup
    val clientMap = remember(clients) {
        clients.associateBy { it.id }
    }

    // Build consolidated list
    val consolidatedList = remember(enlevements, versements, clientMap) {
        val list = mutableListOf<UnifiedOperation>()
        
        // Add deliveries
        enlevements.forEach { e ->
            val clientName = clientMap[e.clientId]?.name ?: "Client Inconnu"
            list.add(
                UnifiedOperation(
                    isEnlevement = true,
                    id = e.id,
                    clientId = e.clientId,
                    clientName = clientName,
                    date = e.date,
                    amount = e.amount,
                    reference = e.invoiceNumber,
                    detail = e.productName,
                    summary = "Enlèvement: ${e.productName} (Qté: ${e.quantity}) • BL: ${e.deliveryRef}"
                )
            )
        }

        // Add collections
        versements.forEach { v ->
            val clientName = clientMap[v.clientId]?.name ?: "Client Inconnu"
            list.add(
                UnifiedOperation(
                    isEnlevement = false,
                    id = v.id,
                    clientId = v.clientId,
                    clientName = clientName,
                    date = v.date,
                    amount = v.amount,
                    reference = v.paymentRef,
                    detail = v.paymentMode,
                    summary = "Versement via ${v.paymentMode} • N° Tx: ${v.transactionNumber} - ${v.comment}"
                )
            )
        }

        // Sort chronologically (most recent first)
        list.sortedByDescending { it.date }
    }

    // Filter consolidated operations
    val filteredOperations = remember(consolidatedList, queryText, selectedTypeFilter) {
        consolidatedList.filter { op ->
            val q = queryText.trim()
            val matchesSearch = q.isEmpty() ||
                    op.clientName.contains(q, ignoreCase = true) ||
                    op.reference.contains(q, ignoreCase = true) ||
                    op.detail.contains(q, ignoreCase = true) ||
                    op.summary.contains(q, ignoreCase = true) ||
                    op.amount.toString().contains(q) ||
                    Utils.formatDateOnly(op.date).contains(q)

            val matchesType = when (selectedTypeFilter) {
                "ENLEVEMENT" -> op.isEnlevement
                "VERSEMENT" -> !op.isEnlevement
                else -> true
            }

            matchesSearch && matchesType
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- HEADER TABS ROWS ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .background(ColorWarning, RoundedCornerShape(2.dp))
                )
                Text(
                    text = "Traçabilité & Historique",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(
                onClick = { Utils.simulateExcelExport(context, "Grand_Livre_Créances_ERP") }
            ) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = "Excel",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // --- SEARCH AUDIT LOG ---
        OutlinedTextField(
            value = queryText,
            onValueChange = { queryText = it },
            placeholder = { Text("Rechercher par date, montant, produit, facture, client...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
            trailingIcon = {
                if (queryText.isNotEmpty()) {
                    IconButton(onClick = { queryText = "" }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = null)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        // --- QUICK SEGMENT CONTROLLER ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterTypePill(
                label = "Toutes Opérations",
                isSelected = selectedTypeFilter == "ALL",
                onClick = { selectedTypeFilter = "ALL" }
            )
            FilterTypePill(
                label = "Enlèvements",
                isSelected = selectedTypeFilter == "ENLEVEMENT",
                activeColor = MaterialTheme.colorScheme.primary,
                onClick = { selectedTypeFilter = "ENLEVEMENT" }
            )
            FilterTypePill(
                label = "Versements",
                isSelected = selectedTypeFilter == "VERSEMENT",
                activeColor = ColorSuccess,
                onClick = { selectedTypeFilter = "VERSEMENT" }
            )
        }

        // --- EXPORT METRIC ROW HEADER ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filteredOperations.size} opérations trouvées",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                fontWeight = FontWeight.SemiBold
            )
        }

        // --- RHYTHMICAL LIST TRAIL ---
        if (filteredOperations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Aucune opération enregistrée ou ne correspond.",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredOperations) { op ->
                    AuditLogItem(
                        op = op,
                        onClick = {
                            onNavigateToClients()
                            onSelectClient(op.clientId)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FilterTypePill(
    label: String,
    isSelected: Boolean,
    activeColor: Color = MaterialTheme.colorScheme.secondary,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) activeColor else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun AuditLogItem(
    op: UnifiedOperation,
    onClick: () -> Unit
) {
    val indicatorColor = if (op.isEnlevement) MaterialTheme.colorScheme.primary else ColorSuccess
    val formatSign = if (op.isEnlevement) "+" else "-"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                // Circle element
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(indicatorColor.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (op.isEnlevement) Icons.Default.LocalShipping else Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = indicatorColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = op.clientName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = op.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = Utils.formatDate(op.date),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        fontSize = 10.sp
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$formatSign ${Utils.formatFCFA(op.amount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = indicatorColor
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(indicatorColor.copy(alpha = 0.1f))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = op.reference,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = indicatorColor
                    )
                }
            }
        }
    }
}
