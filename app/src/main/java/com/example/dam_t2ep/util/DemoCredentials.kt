package com.example.dam_t2ep.util

/**
 * Credenciales del operador de prueba que se siembra en la primera instalación.
 *
 * Las leen dos lugares y nada más: el seeder, que construye el registro con el
 * hash derivado de [PASSWORD], y la pantalla de Login, que ofrece el atajo para
 * llenar los campos. Estar aquí evita que la contraseña quede repetida en dos
 * archivos y que el texto mostrado deje de coincidir con el hash sembrado.
 */
object DemoCredentials {
    const val USERNAME = "operador.demo"
    const val PASSWORD = "Demo1234"
    const val FULL_NAME = "Operador de Ruta Demo"
}
