package com.cesar.appnotas

import android.annotation.SuppressLint
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.android.volley.Request
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONObject
import java.util.concurrent.Executor

class MainActivity : AppCompatActivity() {

    private lateinit var etTitulo: EditText
    private lateinit var etContenido: EditText
    private lateinit var btnGuardar: Button

    private lateinit var etTarea: EditText
    private lateinit var btnAgregarTarea: Button

    private lateinit var btnVerNotas: Button
    private lateinit var btnEliminarNota: Button
    private lateinit var btnVerTareas: Button
    private lateinit var btnEliminarTarea: Button

    private lateinit var executor: Executor
    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo

    private val BASE_URL = "https://backend-appnotas.onrender.com"

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etTitulo = findViewById(R.id.etTitulo)
        etContenido = findViewById(R.id.etContenido)
        btnGuardar = findViewById(R.id.btnGuardar)

        etTarea = findViewById(R.id.etTarea)
        btnAgregarTarea = findViewById(R.id.btnAgregarTarea)

        btnVerNotas = findViewById(R.id.btnVerNotas)
        btnEliminarNota = findViewById(R.id.btnEliminarNota)
        btnVerTareas = findViewById(R.id.btnVerTareas)
        btnEliminarTarea = findViewById(R.id.btnEliminarTarea)

        configurarHuella()

        btnGuardar.setOnClickListener {
            val titulo = etTitulo.text.toString().trim()
            val contenido = etContenido.text.toString().trim()

            if (titulo.isNotEmpty() && contenido.isNotEmpty()) {
                guardarNotaEnLaNube(titulo, contenido)
            } else {
                Toast.makeText(this, "Por favor llena todos los campos de la nota", Toast.LENGTH_SHORT).show()
            }
        }

        btnAgregarTarea.setOnClickListener {
            val tituloTarea = etTarea.text.toString().trim()

            if (tituloTarea.isNotEmpty()) {
                agregarTareaALaNube(tituloTarea)
            } else {
                Toast.makeText(this, "Por favor escribe el título de la tarea", Toast.LENGTH_SHORT).show()
            }
        }

        btnVerNotas.setOnClickListener {
            obtenerNotasDeLaNube()
        }

        btnVerTareas.setOnClickListener {
            obtenerTareasDeLaNube()
        }

        btnEliminarNota.setOnClickListener {
            obtenerNotasDeLaNube()
        }

        btnEliminarTarea.setOnClickListener {
            obtenerTareasDeLaNube()
        }
    }

    private fun configurarHuella() {
        executor = ContextCompat.getMainExecutor(this)

        biometricPrompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                Toast.makeText(applicationContext, "Error de acceso: $errString", Toast.LENGTH_SHORT).show()
            }

            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                Toast.makeText(applicationContext, "¡Acceso concedido, Julio Cesar! 🔓", Toast.LENGTH_SHORT).show()
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                Toast.makeText(applicationContext, "Huella no reconocida. Intenta de nuevo.", Toast.LENGTH_SHORT).show()
            }
        })

        promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Inicio de Sesión Biométrico")
            .setSubtitle("Coloca tu huella en el lector para desbloquear el panel")
            .setNegativeButtonText("Cancelar")
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    fun guardarNotaEnLaNube(titulo: String, contenido: String) {
        val url = "$BASE_URL/api/notes"

        val jsonBody = JSONObject()
        jsonBody.put("titulo", titulo)
        jsonBody.put("contenido", contenido)

        val queue = Volley.newRequestQueue(this)
        val request = JsonObjectRequest(
            Request.Method.POST, url, jsonBody,
            {
                Toast.makeText(this, "¡Nota guardada en la nube! 🚀", Toast.LENGTH_SHORT).show()
                etTitulo.text.clear()
                etContenido.text.clear()
            },
            { error ->
                val mensaje = error.networkResponse?.statusCode?.toString() ?: "Sin respuesta del servidor"
                Toast.makeText(this, "Error de conexión: $mensaje", Toast.LENGTH_LONG).show()
            }
        )

        queue.add(request)
    }

    fun obtenerNotasDeLaNube() {
        val url = "$BASE_URL/api/notes"
        val queue = Volley.newRequestQueue(this)

        val request = JsonArrayRequest(
            Request.Method.GET, url, null,
            { response ->
                if (response.length() == 0) {
                    Toast.makeText(this, "No hay notas guardadas", Toast.LENGTH_SHORT).show()
                    return@JsonArrayRequest
                }

                val titulos = ArrayList<String>()
                val ids = ArrayList<String>()

                for (i in 0 until response.length()) {
                    val nota = response.getJSONObject(i)
                    val id = nota.optString("_id")
                    val titulo = nota.optString("titulo", "Sin título")
                    val contenido = nota.optString("contenido", "Sin contenido")

                    ids.add(id)
                    titulos.add("$titulo\n$contenido")
                }

                AlertDialog.Builder(this)
                    .setTitle("Selecciona una nota")
                    .setItems(titulos.toTypedArray()) { _, which ->
                        val idSeleccionado = ids[which]
                        val notaSeleccionada = titulos[which]

                        AlertDialog.Builder(this)
                            .setTitle("¿Eliminar nota?")
                            .setMessage(notaSeleccionada)
                            .setPositiveButton("Eliminar") { _, _ ->
                                eliminarElementoDeLaNube(idSeleccionado, esNota = true)
                            }
                            .setNegativeButton("Cancelar", null)
                            .show()
                    }
                    .setNegativeButton("Cerrar", null)
                    .show()
            },
            {
                Toast.makeText(this, "Error al sincronizar notas", Toast.LENGTH_SHORT).show()
            }
        )

        queue.add(request)
    }

    fun agregarTareaALaNube(tituloTarea: String) {
        val url = "$BASE_URL/api/tareas"

        val jsonBody = JSONObject()
        jsonBody.put("titulo", tituloTarea)
        jsonBody.put("completada", false)

        val queue = Volley.newRequestQueue(this)
        val request = JsonObjectRequest(
            Request.Method.POST, url, jsonBody,
            {
                Toast.makeText(this, "¡Tarea guardada en la nube! 📝", Toast.LENGTH_SHORT).show()
                etTarea.text.clear()
            },
            {
                Toast.makeText(this, "Error al guardar tarea", Toast.LENGTH_SHORT).show()
            }
        )

        queue.add(request)
    }

    fun obtenerTareasDeLaNube() {
        val url = "$BASE_URL/api/tareas"
        val queue = Volley.newRequestQueue(this)

        val request = JsonArrayRequest(
            Request.Method.GET, url, null,
            { response ->
                if (response.length() == 0) {
                    Toast.makeText(this, "No hay tareas guardadas", Toast.LENGTH_SHORT).show()
                    return@JsonArrayRequest
                }

                val titulos = ArrayList<String>()
                val ids = ArrayList<String>()

                for (i in 0 until response.length()) {
                    val tarea = response.getJSONObject(i)
                    val id = tarea.optString("_id")
                    val titulo = tarea.optString("titulo", "Sin título")
                    val completada = tarea.optBoolean("completada", false)
                    val estado = if (completada) "Completada" else "Pendiente"

                    ids.add(id)
                    titulos.add("$titulo\nEstado: $estado")
                }

                AlertDialog.Builder(this)
                    .setTitle("Selecciona una tarea")
                    .setItems(titulos.toTypedArray()) { _, which ->
                        val idSeleccionado = ids[which]
                        val tareaSeleccionada = titulos[which]

                        AlertDialog.Builder(this)
                            .setTitle("¿Eliminar tarea?")
                            .setMessage(tareaSeleccionada)
                            .setPositiveButton("Eliminar") { _, _ ->
                                eliminarElementoDeLaNube(idSeleccionado, esNota = false)
                            }
                            .setNegativeButton("Cancelar", null)
                            .show()
                    }
                    .setNegativeButton("Cerrar", null)
                    .show()
            },
            {
                Toast.makeText(this, "Error al obtener tareas", Toast.LENGTH_SHORT).show()
            }
        )

        queue.add(request)
    }

    fun eliminarElementoDeLaNube(idElemento: String, esNota: Boolean) {
        val ruta = if (esNota) "notes" else "tareas"
        val url = "$BASE_URL/api/$ruta/$idElemento"

        val queue = Volley.newRequestQueue(this)
        val request = StringRequest(
            Request.Method.DELETE, url,
            {
                Toast.makeText(this, "Eliminado con éxito 🗑️", Toast.LENGTH_SHORT).show()
            },
            {
                Toast.makeText(this, "Error al eliminar", Toast.LENGTH_SHORT).show()
            }
        )

        request.setShouldCache(false)
        queue.add(request)
    }
}