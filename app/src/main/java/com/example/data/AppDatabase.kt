package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Client::class, Enlevement::class, Versement::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "creances_database"
                )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Pré-remplir l'application avec d'excellentes données initiales (Sénégal/Afrique de l'Ouest)
                        INSTANCE?.let { database ->
                            CoroutineScope(Dispatchers.IO).launch {
                                populateInitialData(database.appDao())
                            }
                        }
                    }
                })
                .build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun populateInitialData(dao: AppDao) {
            val now = System.currentTimeMillis()
            
            // Clients
            val c1 = Client(
                name = "Établissements Diallo & Frères",
                phone = "+221 77 654 32 10",
                address = "Grand Yoff, Dakar",
                assignedAgent = "Moussa Sarr",
                creditLimit = 1500000.0, // 1.5M FCFA
                lastOperationDate = now
            )
            val c2 = Client(
                name = "Sorema S.A.R.L.",
                phone = "+221 76 432 98 76",
                address = "Zone Industrielle de Mbao, Dakar",
                assignedAgent = "Mariama Diallo",
                creditLimit = 5000000.0, // 5M FCFA
                lastOperationDate = now
            )
            val c3 = Client(
                name = "Alimentation Générale Touba Belier",
                phone = "+221 33 821 45 67",
                address = "Marché Sandaga, Dakar",
                assignedAgent = "Moussa Sarr",
                creditLimit = 800000.0, // 800k FCFA
                lastOperationDate = now
            )
            val c4 = Client(
                name = "Quincaillerie Moderne Thiès",
                phone = "+221 78 123 45 67",
                address = "Escale, Thiès",
                assignedAgent = "Fatou Kane",
                creditLimit = 2000000.0, // 2M FCFA
                lastOperationDate = now
            )

            val cid1 = dao.insertClient(c1).toInt()
            val cid2 = dao.insertClient(c2).toInt()
            val cid3 = dao.insertClient(c3).toInt()
            val cid4 = dao.insertClient(c4).toInt()

            // Enlèvements pour Diallo (Proche limite)
            val e1 = Enlevement(
                clientId = cid1,
                date = now - 5 * 24 * 3600 * 1000, // 5 jours avant
                invoiceNumber = "FACT-2026-001",
                productName = "Sacs de Ciment SOCOCIM S2",
                quantity = 200.0, // 200 sacs
                amount = 1300000.0, // 1.3M FCFA
                deliveryRef = "BL-0045"
            )
            dao.addEnlevementWithRecalc(e1)

            val v1 = Versement(
                clientId = cid1,
                date = now - 3 * 24 * 3600 * 1000, // 3 jours avant
                amount = 400000.0, // 400K FCFA
                paymentMode = "Wave",
                paymentRef = "WAV-9812-Dakar",
                bankName = "Wave Mobile Money",
                transactionNumber = "TX-WV-10293",
                comment = "Acompte marchandise ciment"
            )
            dao.addVersementWithRecalc(v1)

            val e12 = Enlevement(
                clientId = cid1,
                date = now - 1 * 24 * 3600 * 1000, // 1 jour avant
                invoiceNumber = "FACT-2026-003",
                productName = "Fers à béton 12mm",
                quantity = 50.0,
                amount = 450000.0,
                deliveryRef = "BL-0049"
            )
            dao.addEnlevementWithRecalc(e12)
            // Balance pour Diallo: 1.3M - 400K + 450K = 1,350,000 (Limite 1,5M, proche limite!)

            // Enlèvements pour Sorema (Dépassement)
            val e2 = Enlevement(
                clientId = cid2,
                date = now - 10 * 24 * 3600 * 1000,
                invoiceNumber = "FACT-2026-002",
                productName = "Conteneur Huile de Palme 20L",
                quantity = 300.0,
                amount = 5200000.0, // 5.2M FCFA (Limite 5M, dépassement d'emblée!)
                deliveryRef = "BL-0042"
            )
            dao.addEnlevementWithRecalc(e2)

            val v2 = Versement(
                clientId = cid2,
                date = now - 6 * 24 * 3600 * 1000,
                amount = 1000000.0, // 1M recouvré
                paymentMode = "Virement",
                paymentRef = "VIR-SGBS-9092",
                bankName = "Société Générale",
                transactionNumber = "SGB-VIR-8834721",
                comment = "Règlement partiel"
            )
            dao.addVersementWithRecalc(v2)

            val e22 = Enlevement(
                clientId = cid2,
                date = now - 2 * 24 * 3600 * 1000,
                invoiceNumber = "FACT-2026-005",
                productName = "Sacs de Riz Brisé Parfumé",
                quantity = 150.0,
                amount = 1200000.0,
                deliveryRef = "BL-0051"
            )
            dao.addEnlevementWithRecalc(e22)
            // Balance pour Sorema: 5.2M - 1M + 1.2M = 5.4M (Limite 5.0M -> Dépassement!)

            // Touba Belier (Statut normal)
            val e3 = Enlevement(
                clientId = cid3,
                date = now - 4 * 24 * 3600 * 1000,
                invoiceNumber = "FACT-2026-004",
                productName = "Sucre Blanc en Poudre (50kg)",
                quantity = 15.0,
                amount = 450000.0,
                deliveryRef = "BL-0048"
            )
            dao.addEnlevementWithRecalc(e3)

            val v3 = Versement(
                clientId = cid3,
                date = now - 2 * 24 * 3600 * 1000,
                amount = 250000.0,
                paymentMode = "Orange Money",
                paymentRef = "OM-4412-PAY",
                bankName = "Orange Money",
                transactionNumber = "TX-OM-449102",
                comment = "Paiement boutique via Orange Money"
            )
            dao.addVersementWithRecalc(v3)
            // Balance Touba: 450k - 250k = 200k (Limite 800k -> Normal)

            // Quincaillerie Moderne Thiès
            val e4 = Enlevement(
                clientId = cid4,
                date = now - 8 * 24 * 3600 * 1000,
                invoiceNumber = "FACT-2026-006",
                productName = "Tôles ondulées galvanisées",
                quantity = 80.0,
                amount = 800000.0,
                deliveryRef = "BL-0039"
            )
            dao.addEnlevementWithRecalc(e4)
            // Balance Quincaillerie: 800k (Limite 2.0M -> Normal)
        }
    }
}
