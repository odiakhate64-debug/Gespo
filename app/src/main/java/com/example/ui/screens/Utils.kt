package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

object Utils {

    fun formatFCFA(amount: Double): String {
        val format = NumberFormat.getIntegerInstance(Locale.FRANCE)
        return "${format.format(amount.toLong())} FCFA"
    }

    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy à HH:mm", Locale.FRENCH)
        return sdf.format(Date(timestamp))
    }

    fun formatDateOnly(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.FRENCH)
        return sdf.format(Date(timestamp))
    }

    fun sendWhatsAppReminder(context: Context, phone: String, clientName: String, balance: Double, limit: Double) {
        val cleanPhone = phone.replace(" ", "").replace("-", "")
        val formattedPhone = if (cleanPhone.startsWith("+")) cleanPhone else "+221$cleanPhone" // Par défaut Sénégal
        
        val message = """
            *RAPPEL DE CRÉANCE - Créances ERP*
            
            Bonjour *$clientName*,
            
            Nous vous contactons concernant le suivi de votre compte de crédit commercial.
            
            *  *Solde en cours :* ${formatFCFA(balance)}
            *  *Limite autorisée :* ${formatFCFA(limit)}
            *  *En cours disponible :* ${formatFCFA(maxOf(0.0, limit - balance))}
            
            Merci de bien vouloir régulariser votre situation ou planifier votre prochain versement dans les plus brefs délais.
            
            Cordialement,
            Le service de recouvrement.
        """.trimIndent()

        try {
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("https://api.whatsapp.com/send?phone=$formattedPhone&text=${Uri.encode(message)}")
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Impossible d'ouvrir WhatsApp. Vérifiez s'il est installé.", Toast.LENGTH_SHORT).show()
        }
    }

    fun simulatePdfExport(context: Context, clientName: String, description: String) {
        Toast.makeText(context, "Génération du PDF pour $clientName en cours...", Toast.LENGTH_SHORT).show()
        Toast.makeText(context, "PDF Exporté avec sùreté : Rel_Client_${clientName.replace(" ", "_")}.pdf", Toast.LENGTH_LONG).show()
    }

    fun simulateExcelExport(context: Context, fileName: String) {
        Toast.makeText(context, "Exportation du grand livre vers Excel...", Toast.LENGTH_SHORT).show()
        Toast.makeText(context, "Fichier enregistré : $fileName.xlsx", Toast.LENGTH_LONG).show()
    }
}
