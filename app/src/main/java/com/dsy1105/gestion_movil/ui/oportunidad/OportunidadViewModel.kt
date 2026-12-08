package com.dsy1105.gestion_movil.ui.oportunidad

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dsy1105.gestion_movil.datos.local.AppDataBase
import com.dsy1105.gestion_movil.datos.local.OportunidadEntity
import com.dsy1105.gestion_movil.datos.repository.OportunidadRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


class OportunidadViewModel(application: Application) : AndroidViewModel(application) {

    // Instancia del repositorio que centraliza las operaciones de datos (Room)
    private val repository: OportunidadRepository

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshingState: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        // Inicialización de la base de datos de H2 y del repositorio
        val dao = AppDataBase.getDatabase(application).oportunidadDao()
        repository = OportunidadRepository(dao)
        sincronizarOportunidades()
    }

    fun sincronizarOportunidades() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                repository.sincronizarConServidor()
            } catch (e: Exception) {
                // Si no hay conexión, la UI sigue mostrando lo guardado en Room sin caerse
                _uiState.update {
                    it.copy(mensajeError = "Modo sin conexión: ${e.localizedMessage}")
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }


    // ESTADO DE LA UI (StateFlow - Single Source of Truth)

    // LISTA DE OPORTUNIDADES ALMACENADAS EN ROOM
    // Flujo reactivo que emite automáticamente cualquier cambio en la base de datos hacia la UI.
    val listaOportunidades: StateFlow<List<OportunidadEntity>> = repository.todasLasOportunidades
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Estado interno mutable del formulario de registro/edición
    private val _uiState = MutableStateFlow(OportunidadFormState(
        fechaDeteccion = obtenerFechaActual()
    ))

    // Estado público inmutable expuesto hacia las pantallas de Jetpack Compose
    val uiState: StateFlow<OportunidadFormState> = _uiState.asStateFlow()

    /**
     * Función auxiliar privada para obtener la fecha
     */
    private fun obtenerFechaActual(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date())
    }

    // EVENTOS DE ACTUALIZACIÓN DE CAMPOS

    fun onNombreChanged(nombre: String) {
        _uiState.update { 
            it.copy(
                nombre = nombre,
                nombreError = if (nombre.isBlank()) "El nombre es obligatorio" else null
            ) 
        }
    }

    fun onTipoChanged(tipo: String) {
        _uiState.update { 
            it.copy(
                tipo = tipo,
                tipoError = if (tipo.isBlank()) "Selecciona un tipo" else null
            ) 
        }
    }

    fun onDescripcionChanged(descripcion: String) {
        _uiState.update { 
            it.copy(
                descripcion = descripcion,
                descripcionError = if (descripcion.isBlank()) "La descripción es obligatoria" else null
            ) 
        }
    }

    fun onFuenteChanged(fuente: String) {
        _uiState.update { it.copy(fuente = fuente) }
    }

    fun onFechaDeteccionChanged(fechaDeteccion: String) {
        _uiState.update { it.copy(fechaDeteccion = fechaDeteccion) }
    }

    fun onResponsableInternoChanged(responsableInterno: String) {
        _uiState.update { 
            it.copy(
                responsableInterno = responsableInterno,
                responsableInternoError = if (responsableInterno.isBlank()) "El responsable interno es obligatorio" else null
            ) 
        }
    }

    fun onPrioridadChanged(prioridad: String) {
        _uiState.update { it.copy(prioridad = prioridad) }
    }

    fun onPotencialChanged(potencial: String) {
        _uiState.update { it.copy(potencial = potencial) }
    }

    fun onEstadoChanged(estado: String) {
        _uiState.update { it.copy(estado = estado) }
    }

    fun onObservacionesChanged(observaciones: String) {
        _uiState.update { it.copy(observaciones = observaciones) }
    }

    fun onOrganizacionChanged(organizacion: String) {
        _uiState.update { it.copy(organizacion = organizacion) }
    }

    fun onContactoChanged(contacto: String) {
        _uiState.update { it.copy(contacto = contacto) }
    }

    fun onResultadoActivacionChanged(resultadoActivacion: String) {
        _uiState.update { it.copy(resultadoActivacion = resultadoActivacion) }
    }

    fun onProximasAccionesChanged(proximasAcciones: String) {
        _uiState.update { it.copy(proximasAcciones = proximasAcciones) }
    }

    fun onCondicionesChanged(condiciones: String) {
        _uiState.update { it.copy(condiciones = condiciones) }
    }

    fun onEvidenciasChanged(evidencias: String) {
        _uiState.update { it.copy(evidencias = evidencias) }
    }

    // 3. OPERACIONES DE LECTURA

    /**
     * Carga de forma asíncrona una oportunidad desde Room utilizando su ID
     * para poblar el formulario en modo de edición.
     */
    fun cargarOportunidadPorId(id: Long) {
        if (id <= 0L) return
        viewModelScope.launch {
            _uiState.update { it.copy(isGuardando = true) }
            val oportunidad = repository.obtenerPorId(id)
            if (oportunidad != null) {
                _uiState.update {
                    it.copy(
                        id = oportunidad.id,
                        nombre = oportunidad.nombre,
                        tipo = oportunidad.tipo,
                        descripcion = oportunidad.descripcion,
                        fuente = oportunidad.fuente,
                        fechaDeteccion = oportunidad.fechaDeteccion.ifBlank { obtenerFechaActual() },
                        responsableInterno = oportunidad.responsableInterno,
                        prioridad = oportunidad.prioridad,
                        potencial = oportunidad.potencial,
                        estado = oportunidad.estado,
                        fechaActualizacion = oportunidad.fechaActualizacion,
                        observaciones = oportunidad.observaciones,
                        organizacion = oportunidad.organizacion,
                        contacto = oportunidad.contacto,
                        resultadoActivacion = oportunidad.resultadoActivacion,
                        proximasAcciones = oportunidad.proximasAcciones,
                        condiciones = oportunidad.condiciones,
                        evidencias = oportunidad.evidencias,
                        isGuardando = false
                    )
                }
            } else {
                _uiState.update { 
                    it.copy(
                        isGuardando = false,
                        mensajeError = "No se encontró la oportunidad con id $id"
                    ) 
                }
            }
        }
    }
    // LÓGICA DE NEGOCIO Y PERSISTENCIA Validación y Guardado


     // Valida la presencia de campos obligatorios  y guarda o actualiza
    fun guardarOportunidad() {
        val currentState = _uiState.value
        
        // Validación de campos obligatorios según reglas de negocio
        val esNombreValido = currentState.nombre.isNotBlank()
        val esTipoValido = currentState.tipo.isNotBlank()
        val esDescripcionValida = currentState.descripcion.isNotBlank()
        val esResponsableValido = currentState.responsableInterno.isNotBlank()

        // Si falta algún campo obligatorio, se detiene el proceso y se emiten mensajes de error
        if (!esNombreValido || !esTipoValido || !esDescripcionValida || !esResponsableValido) {
            _uiState.update { 
                it.copy(
                    nombreError = if (!esNombreValido) "El nombre es obligatorio" else null,
                    tipoError = if (!esTipoValido) "Selecciona o ingresa un tipo" else null,
                    descripcionError = if (!esDescripcionValida) "La descripción es obligatoria" else null,
                    responsableInternoError = if (!esResponsableValido) "El responsable interno es obligatorio" else null,
                    mensajeError = "Por favor complete todos los campos obligatorios (*)"
                ) 
            }
            return
        }

        // Ejecución en segundo plano mediante corrutinas
        viewModelScope.launch {
            _uiState.update { it.copy(isGuardando = true, mensajeError = null) }
            try {
                val fechaActual = obtenerFechaActual()
                // Creación de la entidad Room con los valores actuales del estado
                val entidad = OportunidadEntity(
                    id = currentState.id,
                    nombre = currentState.nombre.trim(),
                    tipo = currentState.tipo.trim(),
                    descripcion = currentState.descripcion.trim(),
                    fuente = currentState.fuente.trim(),
                    fechaDeteccion = currentState.fechaDeteccion.ifBlank { fechaActual },
                    responsableInterno = currentState.responsableInterno.trim(),
                    prioridad = currentState.prioridad,
                    potencial = currentState.potencial,
                    estado = currentState.estado,
                    fechaActualizacion = fechaActual,
                    observaciones = currentState.observaciones.trim(),
                    organizacion = currentState.organizacion.trim(),
                    contacto = currentState.contacto.trim(),
                    resultadoActivacion = currentState.resultadoActivacion.trim(),
                    proximasAcciones = currentState.proximasAcciones.trim(),
                    condiciones = currentState.condiciones.trim(),
                    evidencias = currentState.evidencias.trim()
                )
                
                // Guardado/Actualización en la base de datos a través del repositorio
                repository.guardar(entidad)

                // Notificación de éxito a la UI
                _uiState.update {
                    it.copy(
                        isGuardando = false,
                        isGuardadoExitoso = true,
                        mensajeExito = if (currentState.id == 0L) "¡Oportunidad registrada exitosamente!" else "¡Oportunidad actualizada exitosamente!"
                    )
                }
            } catch (e: Exception) {
                // Manejo de excepciones en la persistencia
                _uiState.update {
                    it.copy(
                        isGuardando = false,
                        mensajeError = "Error al guardar en la base de datos: ${e.localizedMessage ?: "Error desconocido"}"
                    )
                }
            }
        }
    }
    // RESET Y LIMPIEZA DE ESTADO

    /**
     * Reinicia el estado del formulario a sus valores por defecto.
     */
    fun resetEstadoFormulario() {
        _uiState.value = OportunidadFormState(
            fechaDeteccion = obtenerFechaActual()
        )
    }

    /**
     * Limpia el mensaje de error para evitar repetición en la UI.
     */
    fun consumirMensajeError() {
        _uiState.update { it.copy(mensajeError = null) }
    }

    /**
     * Elimina una oportunidad de la base de datos de Room.
     */
    fun eliminarOportunidad(oportunidad: OportunidadEntity) {
        viewModelScope.launch {
            try {
                repository.eliminar(oportunidad)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(mensajeError = "Error al eliminar: ${e.localizedMessage ?: "Desconocido"}")
                }
            }
        }
    }
    fun eliminarOportunidadActual(onEliminadoExitoso: () -> Unit) {
        val idActual = _uiState.value.id
        if (idActual <= 0L) return

        viewModelScope.launch {
            _uiState.update { it.copy(isGuardando = true, mensajeError = null) }
            try {
                repository.eliminarPorId(idActual)
                resetEstadoFormulario()
                onEliminadoExitoso()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isGuardando = false,
                        mensajeError = "Error al eliminar: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    /**
     * Puebla instantáneamente 10 oportunidades de prueba en la BD local.
     */
    fun poblarDatosPrueba() {
        viewModelScope.launch {
            val listaMock = listOf(
                OportunidadEntity(nombre = "Feria Tecnológica B2B", tipo = "Evento corporativo", descripcion = "Stand corporativo", prioridad = "Alta", potencial = "Alto", estado = "Participación confirmada", responsableInterno = "Supervisor", organizacion = "TechCorp", contacto = "Carlos Mena"),
                OportunidadEntity(nombre = "Seminario Municipal", tipo = "Actividad municipal", descripcion = "Soluciones móviles", prioridad = "Media", potencial = "Medio", estado = "Propuesta enviada", responsableInterno = "Juan", organizacion = "Municipalidad", contacto = "Ana Soto"),
                OportunidadEntity(nombre = "Expo Retail", tipo = "Feria empresarial", descripcion = "Sistema de gestión", prioridad = "Alta", potencial = "Alto", estado = "En evaluación", responsableInterno = "Supervisor", organizacion = "Retail Group", contacto = "Pedro Lira"),
                OportunidadEntity(nombre = "Jornada Beneficios", tipo = "Jornada de beneficios", descripcion = "Convenio de software", prioridad = "Baja", potencial = "Bajo", estado = "Contacto pendiente", responsableInterno = "Juan", organizacion = "Empresas ABC", contacto = "Lucía Pérez"),
                OportunidadEntity(nombre = "Convención Anual", tipo = "Evento corporativo", descripcion = "Patrocinio nacional", prioridad = "Alta", potencial = "Alto", estado = "Activación realizada", responsableInterno = "Supervisor", organizacion = "Ventas Pro", contacto = "Marcos Rivas"),
                OportunidadEntity(nombre = "Feria Emprendimiento", tipo = "Feria institucional", descripcion = "Stands y networking", prioridad = "Media", potencial = "Medio", estado = "Contacto realizado", responsableInterno = "Juan", organizacion = "Corfo", contacto = "Sofia Valdés"),
                OportunidadEntity(nombre = "Encuentro Directores TI", tipo = "Feria empresarial", descripcion = "Mesa redonda", prioridad = "Alta", potencial = "Alto", estado = "Propuesta enviada", responsableInterno = "Supervisor", organizacion = "IT Leaders", contacto = "Esteban Tapia"),
                OportunidadEntity(nombre = "Capacitación Interna", tipo = "Actividad de trabajadores", descripcion = "Workshop de productividad", prioridad = "Baja", potencial = "Bajo", estado = "Evento identificado", responsableInterno = "Juan", organizacion = "Duoc", contacto = "RRHH"),
                OportunidadEntity(nombre = "Activación Centro Plaza", tipo = "Activación comercial", descripcion = "Módulo de demostración", prioridad = "Media", potencial = "Medio", estado = "Participación confirmada", responsableInterno = "Supervisor", organizacion = "Centro Plaza", contacto = "Claudia Mora"),
                OportunidadEntity(nombre = "Feria Empleabilidad", tipo = "Feria institucional", descripcion = "Stand de talento", prioridad = "Baja", potencial = "Medio", estado = "Información incompleta", responsableInterno = "Juan", organizacion = "Univ Central", contacto = "Rodrigo Silva")
            )
            listaMock.forEach { repository.guardar(it) }
        }
    }
}
