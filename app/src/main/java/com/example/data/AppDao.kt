package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    // --- CLIENTS ---
    @Query("SELECT * FROM clients ORDER BY name ASC")
    fun getAllClients(): Flow<List<Client>>

    @Query("SELECT * FROM clients WHERE id = :id")
    fun getClientById(id: Int): Flow<Client?>

    @Query("SELECT * FROM clients WHERE id = :id")
    suspend fun getClientByIdSync(id: Int): Client?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: Client): Long

    @Update
    suspend fun updateClient(client: Client)

    @Delete
    suspend fun deleteClient(client: Client)

    // --- ENLEVEMENTS ---
    @Query("SELECT * FROM enlevements ORDER BY date DESC, timestamp DESC")
    fun getAllEnlevements(): Flow<List<Enlevement>>

    @Query("SELECT * FROM enlevements WHERE clientId = :clientId ORDER BY date DESC, timestamp DESC")
    fun getEnlevementsForClient(clientId: Int): Flow<List<Enlevement>>

    @Query("SELECT * FROM enlevements WHERE clientId = :clientId ORDER BY date DESC, timestamp DESC")
    suspend fun getEnlevementsForClientSync(clientId: Int): List<Enlevement>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEnlevementRaw(enlevement: Enlevement): Long

    @Query("DELETE FROM enlevements WHERE id = :id")
    suspend fun deleteEnlevementRaw(id: Int)

    @Query("SELECT * FROM enlevements WHERE id = :id")
    suspend fun getEnlevementById(id: Int): Enlevement?

    // --- VERSEMENTS ---
    @Query("SELECT * FROM versements ORDER BY date DESC, timestamp DESC")
    fun getAllVersements(): Flow<List<Versement>>

    @Query("SELECT * FROM versements WHERE clientId = :clientId ORDER BY date DESC, timestamp DESC")
    fun getVersementsForClient(clientId: Int): Flow<List<Versement>>

    @Query("SELECT * FROM versements WHERE clientId = :clientId ORDER BY date DESC, timestamp DESC")
    suspend fun getVersementsForClientSync(clientId: Int): List<Versement>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVersementRaw(versement: Versement): Long

    @Query("DELETE FROM versements WHERE id = :id")
    suspend fun deleteVersementRaw(id: Int)

    @Query("SELECT * FROM versements WHERE id = :id")
    suspend fun getVersementById(id: Int): Versement?


    // --- TRANSACTIONS POUR RECALCUL DE SOLDE AUTOMATIQUE ---
    
    @Transaction
    suspend fun addEnlevementWithRecalc(enlevement: Enlevement): Long {
        val cid = enlevement.clientId
        val client = getClientByIdSync(cid) ?: return -1
        
        // Enregistrer l'enlèvement
        val id = insertEnlevementRaw(enlevement)
        
        // Recalculer le solde
        recalculateClientBalance(cid)
        return id
    }

    @Transaction
    suspend fun addVersementWithRecalc(versement: Versement): Long {
        val cid = versement.clientId
        val client = getClientByIdSync(cid) ?: return -1
        
        // Enregistrer le versement
        val id = insertVersementRaw(versement)
        
        // Recalculer le solde
        recalculateClientBalance(cid)
        return id
    }

    @Transaction
    suspend fun deleteEnlevementWithRecalc(enlevementId: Int) {
        val enlevement = getEnlevementById(enlevementId) ?: return
        val cid = enlevement.clientId
        
        deleteEnlevementRaw(enlevementId)
        recalculateClientBalance(cid)
    }

    @Transaction
    suspend fun deleteVersementWithRecalc(versementId: Int) {
        val versement = getVersementById(versementId) ?: return
        val cid = versement.clientId
        
        deleteVersementRaw(versementId)
        recalculateClientBalance(cid)
    }

    @Transaction
    suspend fun recalculateClientBalance(clientId: Int) {
        val client = getClientByIdSync(clientId) ?: return
        
        val enlevements = getEnlevementsForClientSync(clientId)
        val versements = getVersementsForClientSync(clientId)
        
        val totalDeliveries = enlevements.sumOf { it.amount }
        val totalPayments = versements.sumOf { it.amount }
        val currentBalance = totalDeliveries - totalPayments
        
        val updatedClient = client.copy(
            currentBalance = currentBalance,
            totalDeliveries = totalDeliveries,
            totalPayments = totalPayments,
            lastOperationDate = System.currentTimeMillis()
        )
        updateClient(updatedClient)
    }
}
