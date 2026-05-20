package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ClientRepository(private val appDao: AppDao) {

    val allClientsFlow: Flow<List<Client>> = appDao.getAllClients()
    val allEnlevementsFlow: Flow<List<Enlevement>> = appDao.getAllEnlevements()
    val allVersementsFlow: Flow<List<Versement>> = appDao.getAllVersements()

    fun getClientById(id: Int): Flow<Client?> = appDao.getClientById(id)

    fun getEnlevementsForClient(clientId: Int): Flow<List<Enlevement>> =
        appDao.getEnlevementsForClient(clientId)

    fun getVersementsForClient(clientId: Int): Flow<List<Versement>> =
        appDao.getVersementsForClient(clientId)

    suspend fun insertClient(client: Client): Long = appDao.insertClient(client)

    suspend fun updateClient(client: Client) = appDao.updateClient(client)

    suspend fun deleteClient(client: Client) = appDao.deleteClient(client)

    suspend fun addEnlevement(enlevement: Enlevement): Long =
        appDao.addEnlevementWithRecalc(enlevement)

    suspend fun addVersement(versement: Versement): Long =
        appDao.addVersementWithRecalc(versement)

    suspend fun deleteEnlevement(id: Int) = appDao.deleteEnlevementWithRecalc(id)

    suspend fun deleteVersement(id: Int) = appDao.deleteVersementWithRecalc(id)

    suspend fun forceRecalculate(clientId: Int) = appDao.recalculateClientBalance(clientId)
}
