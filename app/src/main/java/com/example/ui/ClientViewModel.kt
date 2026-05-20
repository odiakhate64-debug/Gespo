package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ClientViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = ClientRepository(db.appDao())

    // State of search filter
    val searchQuery = MutableStateFlow("")

    // Clients flow
    val clients: StateFlow<List<Client>> = repository.allClientsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Enlèvements flow
    val enlevements: StateFlow<List<Enlevement>> = repository.allEnlevementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Versements flow
    val versements: StateFlow<List<Versement>> = repository.allVersementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // State for selected Client detail (id)
    val selectedClientId = MutableStateFlow<Int?>(null)

    // Flow for current selected client
    val selectedClient: StateFlow<Client?> = selectedClientId
        .flatMapLatest { id ->
            if (id == null) flowOf(null)
            else repository.getClientById(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Deliveries (Enlèvements) for selected client
    val selectedClientEnlevements: StateFlow<List<Enlevement>> = selectedClientId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else repository.getEnlevementsForClient(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Payments (Versements) for selected client
    val selectedClientVersements: StateFlow<List<Versement>> = selectedClientId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else repository.getVersementsForClient(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- KPI COMPILATIONS FOR THE EXECUTIVE DASHBOARD ---

    // Total outstanding receivables from clients (Total des créances)
    val totalOutstandingDebt: StateFlow<Double> = clients.map { list ->
        list.sumOf { it.currentBalance }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Total limit of credits granted
    val totalCreditLimit: StateFlow<Double> = clients.map { list ->
        list.sumOf { it.creditLimit }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Total of payments received today (Versement du jour)
    val totalPaymentsToday: StateFlow<Double> = versements.map { list ->
        val todayStr = getTodayDateString()
        list.filter { isDateToday(it.date, todayStr) }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Number of clients with exceeded limit (Dépassement)
    val exceededCount: StateFlow<Int> = clients.map { list ->
        list.count { it.status == ClientStatus.EXCEEDED }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Number of clients near limit (Proche limite)
    val warningCount: StateFlow<Int> = clients.map { list ->
        list.count { it.status == ClientStatus.WARNING }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Top debtor clients
    val topDebtors: StateFlow<List<Client>> = clients.map { list ->
        list.filter { it.currentBalance > 0 }.sortedByDescending { it.currentBalance }.take(6)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- OPERATIONAL FUNCTIONS (ACTIONS) ---

    // Client CRUD
    fun addClient(name: String, phone: String, address: String, commercial: String, creditLimit: Double, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            if (name.isBlank() || creditLimit <= 0) {
                onResult(false)
                return@launch
            }
            val client = Client(
                name = name.trim(),
                phone = phone.trim(),
                address = address.trim(),
                assignedAgent = commercial.trim(),
                creditLimit = creditLimit
            )
            repository.insertClient(client)
            onResult(true)
        }
    }

    fun updateClientDetails(id: Int, name: String, phone: String, address: String, commercial: String, creditLimit: Double, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val existing = db.appDao().getClientByIdSync(id)
            if (existing != null) {
                val updatedClient = existing.copy(
                    name = name.trim(),
                    phone = phone.trim(),
                    address = address.trim(),
                    assignedAgent = commercial.trim(),
                    creditLimit = creditLimit
                )
                repository.updateClient(updatedClient)
                repository.forceRecalculate(id)
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun deleteClient(client: Client, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            // Delete corresponding operations for consistency
            viewModelScope.launch {
                repository.deleteClient(client)
                onResult(true)
            }
        }
    }

    // Enregistrement d'un Enlèvement avec détection de blocage
    // Retourne un code d'erreur / succès :
    // - "SUCCESS" : Ajouté avec succès
    // - "BLOCKED" : Opération bloquée car le crédit est dépassé
    // - "WARNING" : Ajouté mais attention, le client est maintenant proche ou en dépassement
    fun addEnlevement(
        clientId: Int,
        invoiceNumber: String,
        productName: String,
        quantity: Double,
        amount: Double,
        deliveryRef: String,
        date: Long,
        onResult: (String) -> Unit
    ) {
        viewModelScope.launch {
            val client = db.appDao().getClientByIdSync(clientId)
            if (client == null) {
                onResult("CLIENT_NOT_FOUND")
                return@launch
            }

            // Vérifier si le client a déjà dépassé son crédit de manière stricte
            if (client.currentBalance >= client.creditLimit) {
                onResult("BLOCKED")
                return@launch
            }

            val enlevement = Enlevement(
                clientId = clientId,
                date = date,
                invoiceNumber = invoiceNumber.trim().ifBlank { "FACT-" + System.currentTimeMillis().toString().takeLast(6) },
                productName = productName.trim().ifBlank { "Marchandise diverse" },
                quantity = quantity,
                amount = amount,
                deliveryRef = deliveryRef.trim().ifBlank { "BL-" + System.currentTimeMillis().toString().takeLast(5) }
            )

            repository.addEnlevement(enlevement)
            
            // Re-fetch client values for post-recalculation feedback alert
            val updatedClient = db.appDao().getClientByIdSync(clientId)
            if (updatedClient != null && updatedClient.currentBalance > updatedClient.creditLimit) {
                onResult("WARNING_LIMIT_EXCEEDED")
            } else if (updatedClient != null && updatedClient.currentBalance >= updatedClient.creditLimit * 0.85) {
                onResult("WARNING_NEAR_LIMIT")
            } else {
                onResult("SUCCESS")
            }
        }
    }

    // Enregistrement d'un Versement
    fun addVersement(
        clientId: Int,
        amount: Double,
        paymentMode: String,
        paymentRef: String,
        bankName: String,
        transactionNumber: String,
        comment: String,
        date: Long,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            if (amount <= 0.0) {
                onResult(false)
                return@launch
            }

            val versement = Versement(
                clientId = clientId,
                date = date,
                amount = amount,
                paymentMode = paymentMode,
                paymentRef = paymentRef.trim().ifBlank { "REF-" + System.currentTimeMillis().toString().takeLast(5) },
                bankName = bankName.trim(),
                transactionNumber = transactionNumber.trim(),
                comment = comment.trim()
            )

            repository.addVersement(versement)
            onResult(true)
        }
    }

    fun deleteEnlevement(id: Int) {
        viewModelScope.launch {
            repository.deleteEnlevement(id)
        }
    }

    fun deleteVersement(id: Int) {
        viewModelScope.launch {
            repository.deleteVersement(id)
        }
    }

    fun selectClient(id: Int?) {
        selectedClientId.value = id
    }

    // --- HELPER TIME DATE UTILS ---
    private fun getTodayDateString(): String {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        return sdf.format(Date())
    }

    private fun isDateToday(timestamp: Long, todayStr: String): Boolean {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        return sdf.format(Date(timestamp)) == todayStr
    }

    // Factory Class pattern
    class Factory(private val application: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ClientViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return ClientViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
