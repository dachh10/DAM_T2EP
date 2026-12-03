package com.example.dam_t2ep.ui.viewmodel

import android.content.Context
import android.util.Log
import com.example.dam_t2ep.data.local.database.AppDatabase
import com.example.dam_t2ep.data.local.seed.DatabaseSeeder
import com.example.dam_t2ep.data.repository.DeliveryRepositoryImpl
import com.example.dam_t2ep.data.repository.DestinationRepositoryImpl
import com.example.dam_t2ep.data.repository.EvidenceRepositoryImpl
import com.example.dam_t2ep.data.repository.IncidentRepositoryImpl
import com.example.dam_t2ep.data.repository.OperatorRepositoryImpl
import com.example.dam_t2ep.data.repository.PackageRepositoryImpl
import com.example.dam_t2ep.domain.repository.DeliveryRepository
import com.example.dam_t2ep.domain.repository.DestinationRepository
import com.example.dam_t2ep.domain.repository.EvidenceRepository
import com.example.dam_t2ep.domain.repository.IncidentRepository
import com.example.dam_t2ep.domain.repository.OperatorRepository
import com.example.dam_t2ep.domain.repository.PackageRepository
import com.example.dam_t2ep.domain.usecase.ValidateExpirationUseCase
import com.example.dam_t2ep.domain.usecase.ValidateGpsUseCase
import com.example.dam_t2ep.domain.usecase.ValidateTemperatureUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(private val context: Context) {
    private val database: AppDatabase by lazy {
        AppDatabase.getInstance(context)
    }

    /** Operador autenticado en la sesión actual. */
    var currentOperatorId: Long? = null

    /** Alcance que vive lo que vive la aplicación, para trabajo sin pantalla. */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val operatorRepository: OperatorRepository by lazy {
        OperatorRepositoryImpl(database.operatorDao())
    }

    val destinationRepository: DestinationRepository by lazy {
        DestinationRepositoryImpl(database.destinationDao())
    }

    val packageRepository: PackageRepository by lazy {
        PackageRepositoryImpl(database.packageDao())
    }

    val deliveryRepository: DeliveryRepository by lazy {
        DeliveryRepositoryImpl(database)
    }

    val evidenceRepository: EvidenceRepository by lazy {
        EvidenceRepositoryImpl(database.evidenceDao())
    }

    val incidentRepository: IncidentRepository by lazy {
        IncidentRepositoryImpl(database.incidentDao())
    }

    val validateTemperature: ValidateTemperatureUseCase by lazy {
        ValidateTemperatureUseCase()
    }

    val validateExpiration: ValidateExpirationUseCase by lazy {
        ValidateExpirationUseCase()
    }

    val validateGps: ValidateGpsUseCase by lazy {
        ValidateGpsUseCase()
    }

    /**
     * Carga los datos de prueba de la ruta y el operador demo una sola vez.
     *
     * Es idempotente, así que también siembra un dispositivo que ya tenía la base
     * creada pero vacía, o que ya tenía paquetes pero no la cuenta demo. Se
     * dispara desde `App.onCreate`.
     */
    private var seedingJob: Job? = null

    fun seedIfEmpty() {
        seedingJob = applicationScope.launch {
            runCatching {
                DatabaseSeeder.seedIfEmpty(
                    destinationRepository,
                    packageRepository,
                    operatorRepository
                )
            }.onFailure { error ->
                Log.e(TAG, "No se pudieron cargar los datos de prueba de la ruta", error)
            }
        }
    }

    /**
     * El splash espera a esto antes de navegar: así la primera pantalla que consulta
     * paquetes u operadores nunca ve una lista vacía por una siembra que aún corre.
     */
    suspend fun awaitSeeding() {
        seedingJob?.join()
    }

    private companion object {
        const val TAG = "AppContainer"
    }
}