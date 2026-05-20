package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.ClientViewModel
import com.example.ui.theme.*
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientDetailScreen(
    viewModel: ClientViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val client by viewModel.selectedClient.collectAsState()
    val enlevements by viewModel.selectedClientEnlevements.collectAsState()
    val versements by viewModel.selectedClientVersements.collectAsState()

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Enlèvements, 1 = Versements

    // Form Dialogs
    var showEnlevementDialog by remember { mutableStateOf(false) }
    var showVersementDialog by remember { mutableStateOf(false) }
    var showPrintReceiptDialog by remember { mutableStateOf(false) }

    if (client == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(8.dp))
                Text("Sélectionnez un client pour voir son grand livre.")
            }
        }
        return
    }

    val activeClient = client!!

    val statusColor = when (activeClient.status) {
        ClientStatus.NORMAL -> ColorSuccess
        ClientStatus.WARNING -> ColorWarning
        ClientStatus.EXCEEDED -> ColorError
    }

    val statusText = when (activeClient.status) {
        ClientStatus.NORMAL -> "Sain - Autorisé"
        ClientStatus.WARNING -> "Proche Limite - Attention"
        ClientStatus.EXCEEDED -> "BLOQUÉ - Crédit Dépassé"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- BACK BUTTON & TITLE ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Retour", tint = MaterialTheme.colorScheme.primary)
                }
                Text(
                    text = "Dossier Compte Client",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                // Delete client / Settings options can be added if required
                IconButton(onClick = { viewModel.deleteClient(activeClient) { onBack() } }) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Supprimer", tint = ColorError)
                }
            }
        }

        // --- CLIENT HEADER CARD ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeClient.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(statusColor.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = statusText,
                                color = statusColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(activeClient.phone, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.PinDrop, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(activeClient.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Commercial assigné :",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            Text(
                                text = activeClient.assignedAgent,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))

                    // Detail numbers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "Total Enlèvements",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            Text(
                                Utils.formatFCFA(activeClient.totalDeliveries),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "Total Versements",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            Text(
                                Utils.formatFCFA(activeClient.totalPayments),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ColorSuccess
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "Dernier mouvement",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            Text(
                                Utils.formatDateOnly(activeClient.lastOperationDate),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // --- EXTREMELY VISUAL CREDIT RATIO / GAUGE SYSTEM ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Utilisation du Crédit Autorisé",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        val pct = if (activeClient.creditLimit > 0) (activeClient.currentBalance / activeClient.creditLimit * 100).toInt() else 0
                        Text(
                            text = "$pct%",
                            fontWeight = FontWeight.ExtraBold,
                            color = statusColor,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    // Progress bar
                    val progressRatio = if (activeClient.creditLimit > 0) (activeClient.currentBalance / activeClient.creditLimit).toFloat() else 0f
                    LinearProgressIndicator(
                        progress = { minOf(1f, progressRatio) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                        color = statusColor,
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("SOLDE DÉBITEUR", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            Text(
                                Utils.formatFCFA(activeClient.currentBalance),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = if (activeClient.status == ClientStatus.EXCEEDED) ColorError else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("CONCORDANCE DE SÉCURITÉ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            Text(
                                "Crédit restant : ${Utils.formatFCFA(activeClient.creditAvailable)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (activeClient.creditAvailable == 0.0) ColorError else ColorSuccess
                            )
                        }
                    }

                    if (activeClient.status == ClientStatus.EXCEEDED) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ColorError.copy(alpha = 0.1f))
                                .padding(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Block, contentDescription = null, tint = ColorError)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Nouveaux enlèvements bloqués. Le solde du client dépasse sa limite contractuelle de ${Utils.formatFCFA(activeClient.creditLimit)}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ColorError,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- LOCALIZED RAPID ACTION BUTTONS ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // WhatsApp Relance
                Button(
                    onClick = {
                        Utils.sendWhatsAppReminder(
                            context = context,
                            phone = activeClient.phone,
                            clientName = activeClient.name,
                            balance = activeClient.currentBalance,
                            limit = activeClient.creditLimit
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ColorSuccess)
                ) {
                    Icon(imageVector = Icons.Default.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WhatsApp Relance", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // Facture/Relevé Print preview button
                Button(
                    onClick = { showPrintReceiptDialog = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(imageVector = Icons.Default.ReceiptLong, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Relevé de Compte", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // --- OPERATIONS ACTION REGISTER ROW ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Record delivery
                Button(
                    onClick = { showEnlevementDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                    enabled = activeClient.status != ClientStatus.EXCEEDED, // Bloquer les nouveaux enlèvements si la limite est dépassée !
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.LocalShipping, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nouvel Enlèvement", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                // Record versement
                Button(
                    onClick = { showVersementDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ColorSuccess)
                ) {
                    Icon(imageVector = Icons.Default.AddCard, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nouveau Versement", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // --- TAB SELECTOR FOR HISTORY ---
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                TabRow(
                    selectedTabIndex = activeTab,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("Enlèvements (${enlevements.size})", fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Versements (${versements.size})", fontWeight = FontWeight.Bold, color = ColorSuccess) }
                    )
                }
            }
        }

        // --- HISTORY ITEMS DYNAMIC INJECTION ---
        if (activeTab == 0) {
            if (enlevements.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("Aucun enlèvement enregistré pour ce client.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                }
            } else {
                items(enlevements, key = { "e-${it.id}" }) { e ->
                    EnlevementItem(
                        enlevement = e,
                        onDelete = { viewModel.deleteEnlevement(e.id) }
                    )
                }
            }
        } else {
            if (versements.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("Aucun versement enregistré pour ce client.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                }
            } else {
                items(versements, key = { "v-${it.id}" }) { v ->
                    VersementItem(
                        versement = v,
                        onDelete = { viewModel.deleteVersement(v.id) }
                    )
                }
            }
        }
    }

    // --- FORM DIALOG: ENREGISTRER ENLÈVEMENT ---
    if (showEnlevementDialog) {
        EnlevementFormDialog(
            onSubmit = { invoiceRef, product, quantity, amount, deliveryRef, date ->
                viewModel.addEnlevement(
                    clientId = activeClient.id,
                    invoiceNumber = invoiceRef,
                    productName = product,
                    quantity = quantity,
                    amount = amount,
                    deliveryRef = deliveryRef,
                    date = date
                ) { code ->
                    when (code) {
                        "SUCCESS" -> {}
                        "WARNING_LIMIT_EXCEEDED" -> {}
                        "WARNING_NEAR_LIMIT" -> {}
                    }
                }
                showEnlevementDialog = false
            },
            onDismiss = { showEnlevementDialog = false }
        )
    }

    // --- FORM DIALOG: ENREGISTRER VERSEMENT ---
    if (showVersementDialog) {
        VersementFormDialog(
            onSubmit = { amount, mode, ref, bank, numTx, comment, date ->
                viewModel.addVersement(
                    clientId = activeClient.id,
                    amount = amount,
                    paymentMode = mode,
                    paymentRef = ref,
                    bankName = bank,
                    transactionNumber = numTx,
                    comment = comment,
                    date = date
                ) {
                    // Success callback
                }
                showVersementDialog = false
            },
            onDismiss = { showVersementDialog = false }
        )
    }

    // --- DIALOG: PRINT STATEMENTS RECEIPT ---
    if (showPrintReceiptDialog) {
        PrintReceiptDialog(
            client = activeClient,
            enlevements = enlevements,
            versements = versements,
            onDismiss = { showPrintReceiptDialog = false }
        )
    }
}

// History Card Items widgets
@Composable
fun EnlevementItem(
    enlevement: Enlevement,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = enlevement.productName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Facture : ${enlevement.invoiceNumber} • BL : ${enlevement.deliveryRef}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "Qté : ${enlevement.quantity} • Date : ${Utils.formatDateOnly(enlevement.date)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "+ ${Utils.formatFCFA(enlevement.amount)}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onDelete) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Supprimer", tint = ColorError.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun VersementItem(
    versement: Versement,
    onDelete: () -> Unit
) {
    val modeColor = when (versement.paymentMode) {
        "Wave" -> SecondaryColor
        "Orange Money" -> ColorWarning
        else -> ColorSuccess
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(modeColor.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (versement.paymentMode) {
                            "Wave", "Orange Money" -> Icons.Default.PhoneAndroid
                            "Virement" -> Icons.Default.AccountBalance
                            else -> Icons.Default.AccountBalanceWallet
                        },
                        contentDescription = null,
                        tint = modeColor
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Versement via ${versement.paymentMode}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Réf : ${versement.paymentRef} • Tx : ${versement.transactionNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    if (versement.bankName.isNotBlank()) {
                        Text(
                            text = "Banque : ${versement.bankName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                    if (versement.comment.isNotBlank()) {
                        Text(
                            text = "\"${versement.comment}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                    Text(
                        text = "Date : ${Utils.formatDateOnly(versement.date)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "- ${Utils.formatFCFA(versement.amount)}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = ColorSuccess
                )
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onDelete) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Supprimer", tint = ColorError.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// --- SUB-FORMS FOR DELIVERIES & PAYMENTS ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnlevementFormDialog(
    onSubmit: (invoiceRef: String, product: String, quantity: Double, amount: Double, deliveryRef: String, date: Long) -> Unit,
    onDismiss: () -> Unit
) {
    var invoiceRef by remember { mutableStateOf("") }
    var product by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var deliveryRef by remember { mutableStateOf("") }
    var operationDate by remember { mutableStateOf(System.currentTimeMillis()) }

    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Enregistrer Nouveau Bon d'Enlèvement")
        } },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (errorText != null) {
                    Text(errorText!!, color = ColorError, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = invoiceRef,
                    onValueChange = { invoiceRef = it },
                    label = { Text("Numéro Facture / Réf") },
                    placeholder = { Text("Ex: FACT-4492") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = product,
                    onValueChange = { product = it },
                    label = { Text("Désignation Produit") },
                    placeholder = { Text("Ex: Sacs de Ciment") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it },
                        label = { Text("Quantité") },
                        placeholder = { Text("Ex: 100") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Montant Total (FCFA)") },
                        placeholder = { Text("Ex: 650000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                OutlinedTextField(
                    value = deliveryRef,
                    onValueChange = { deliveryRef = it },
                    label = { Text("Réf Bon de Livraison (BL)") },
                    placeholder = { Text("Ex: BL-1092") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val q = quantityText.toDoubleOrNull() ?: 1.0
                    val am = amountText.toDoubleOrNull() ?: 0.0
                    when {
                        invoiceRef.isBlank() -> errorText = "Le numéro de facture est obligatoire."
                        product.isBlank() -> errorText = "Le nom du produit est requis."
                        am <= 0.0 -> errorText = "Le montant de l'opération doit être positif."
                        else -> {
                            onSubmit(invoiceRef, product, q, am, deliveryRef, operationDate)
                        }
                    }
                }
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
        shape = RoundedCornerShape(16.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VersementFormDialog(
    onSubmit: (amount: Double, mode: String, ref: String, bank: String, numTx: String, comment: String, date: Long) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("Wave") }
    var paymentRef by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var transactionNum by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var paymentDate by remember { mutableStateOf(System.currentTimeMillis()) }

    val paymentModes = listOf("Wave", "Orange Money", "Espèces", "Chèque", "Virement")
    var modeDropdownExpanded by remember { mutableStateOf(false) }

    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.AccountBalanceWallet, contentDescription = null, tint = ColorSuccess)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Enregistrer Nouveau Versement")
        } },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (errorText != null) {
                    Text(errorText!!, color = ColorError, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Montant Versement (FCFA)") },
                    placeholder = { Text("Ex: 500000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Mode de paiement selection
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedMode,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Mode de Paiement") },
                        trailingIcon = {
                            IconButton(onClick = { modeDropdownExpanded = !modeDropdownExpanded }) {
                                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = modeDropdownExpanded,
                        onDismissRequest = { modeDropdownExpanded = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        paymentModes.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode) },
                                onClick = {
                                    selectedMode = mode
                                    modeDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = paymentRef,
                    onValueChange = { paymentRef = it },
                    label = { Text("Référence du Paiement") },
                    placeholder = { Text("Ex: PAY-772921") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // If check or transfer, bank name is useful
                if (selectedMode == "Chèque" || selectedMode == "Virement") {
                    OutlinedTextField(
                        value = bankName,
                        onValueChange = { bankName = it },
                        label = { Text("Établissement / Banque Émettrice") },
                        placeholder = { Text("Ex: CBAO, SGBS, Ecobank...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = transactionNum,
                    onValueChange = { transactionNum = it },
                    label = { Text("N° Transaction / Chèque / Bordereau") },
                    placeholder = { Text("Ex: TX-901238 ou N° chèque") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Commentaire / Notes") },
                    placeholder = { Text("Ex: Solde reliquat ciment") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val am = amountText.toDoubleOrNull() ?: 0.0
                    when {
                        am <= 0.0 -> errorText = "Veuillez entrer un montant positif."
                        else -> {
                            onSubmit(am, selectedMode, paymentRef, bankName, transactionNum, comment, paymentDate)
                        }
                    }
                }
            ) {
                Text("Enregistrer Versement")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
        shape = RoundedCornerShape(16.dp)
    )
}

// --- PRINT RECEIPT PREVIEW DIALOG ---
@Composable
fun PrintReceiptDialog(
    client: Client,
    enlevements: List<Enlevement>,
    versements: List<Versement>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Impression Relevé Commercial", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .clip(RoundedCornerShape(8.dp))
                    .padding(14.dp)
            ) {
                // Header Simulation
                Text(
                    "SOCIÉTÉ DE DISTRIBUTION OUEST-AFRICAINE",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Dakar, Sénégal • Email: accounts@sodistrib.sn",
                    fontSize = 10.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "-".repeat(60),
                    fontSize = 10.sp,
                    color = Color.LightGray
                )
                
                Spacer(modifier = Modifier.height(10.dp))
                
                Text("RELEVÉ DE CRÉANCE CLIENT", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                Text("Date d'édition : ${Utils.formatDate(System.currentTimeMillis())}", fontSize = 10.sp, color = Color.Gray)
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text("* Client : ${client.name}", fontSize = 11.sp, color = Color.DarkGray, fontWeight = FontWeight.Bold)
                Text("* Téléphone : ${client.phone}", fontSize = 11.sp, color = Color.DarkGray)
                Text("* Ville/Adresse : ${client.address}", fontSize = 11.sp, color = Color.DarkGray)
                
                Spacer(modifier = Modifier.height(8.dp))
                Text("-".repeat(60), fontSize = 10.sp, color = Color.LightGray)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Enlèvements :", fontSize = 11.sp, color = Color.Black)
                    Text(Utils.formatFCFA(client.totalDeliveries), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Versements obtenus :", fontSize = 11.sp, color = Color.Black)
                    Text(Utils.formatFCFA(client.totalPayments), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ColorSuccess)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("LIMITE DE CRÉDIT CONTRACTUELLE :", fontSize = 11.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                    Text(Utils.formatFCFA(client.creditLimit), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
                
                Spacer(modifier = Modifier.height(6.dp))
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Yellow.copy(alpha = 0.2f))
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("SOLDE DÉBITEUR À PAYER :", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                        Text(Utils.formatFCFA(client.currentBalance), fontSize = 12.sp, fontWeight = FontWeight.Black, color = ColorError)
                    }
                }
                
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "Ce relevé fait foi de créance pour réclamation de fonds commerciaux.",
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    color = Color.Gray,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    Utils.simulatePdfExport(context, client.name, "Relevé Complet")
                    onDismiss()
                }
            ) {
                Icon(imageVector = Icons.Default.Print, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Imprimer / Partager")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fermer") }
        },
        shape = RoundedCornerShape(16.dp)
    )
}
