package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "clients")
data class Client(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String,
    val address: String,
    val assignedAgent: String, // Commercial assigné
    val creditLimit: Double,
    val currentBalance: Double = 0.0, // Solde actuel (Total Enlèvements - Total Versements)
    val totalPayments: Double = 0.0, // Total des versements
    val totalDeliveries: Double = 0.0, // Total des enlèvements
    val lastOperationDate: Long = System.currentTimeMillis()
) : Serializable {
    val creditAvailable: Double
        get() = maxOf(0.0, creditLimit - currentBalance)

    val creditExceeded: Boolean
        get() = currentBalance > creditLimit

    val status: ClientStatus
        get() {
            return when {
                currentBalance >= creditLimit -> ClientStatus.EXCEEDED
                currentBalance >= creditLimit * 0.85 -> ClientStatus.WARNING
                else -> ClientStatus.NORMAL
            }
        }
}

enum class ClientStatus {
    NORMAL,    // Vert - Normal
    WARNING,   // Orange - Proche limite (85%+)
    EXCEEDED   // Rouge - Dépassement
}

@Entity(tableName = "enlevements")
data class Enlevement(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val clientId: Int,
    val date: Long = System.currentTimeMillis(),
    val invoiceNumber: String, // Numéro facture
    val productName: String,   // Produit
    val quantity: Double,
    val amount: Double,
    val deliveryRef: String,   // Référence livraison
    val timestamp: Long = System.currentTimeMillis()
) : Serializable

@Entity(tableName = "versements")
data class Versement(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val clientId: Int,
    val date: Long = System.currentTimeMillis(),
    val amount: Double,
    val paymentMode: String,       // Virement, Chèque, Espèces, Wave, Orange Money
    val paymentRef: String,        // Référence
    val bankName: String,          // Banque (obligatoire pour chèque/virement, facultatif sinon)
    val transactionNumber: String, // N° de transaction / chèque / bordereau
    val comment: String,           // Commentaire
    val timestamp: Long = System.currentTimeMillis()
) : Serializable
