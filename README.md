# DAM_T2EP — Sistema de Control y Custodia de Distribución de Insumos Médicos Críticos

Aplicación Android (Kotlin + Jetpack Compose) para registrar la entrega de insumos médicos críticos verificando, antes de completarla, temperatura, caducidad, geolocalización, evidencia fotográfica/video, datos del receptor y firma digital. Funciona sin conexión: toda la información se guarda en Room.

## Funcionalidades

- Login con credenciales demo y registro de operadores (contraseñas con PBKDF2).
- Dashboard con tarjetas, estados visuales y filtros en memoria.
- Escáner de QR/código de barras (CameraX + ML Kit, modelo embebido).
- Asistente de entrega de 8 pasos con reglas de negocio bloqueantes.
- Evidencia: fotos del paquete y la etiqueta, video de hasta 15 segundos.
- Firma digital con `FLAG_SECURE` y almacenamiento privado (no va a galería).
- Reportes PDF (individual, por producto, día, semana, mes y año).
- 40 paquetes de prueba y 6 destinos sembrados en la primera instalación.

## Credenciales de prueba

| Usuario | Contraseña |
|---|---|
| `operador.demo` | `Demo1234` |

En la pantalla de Login hay un botón **"Usar credenciales demo"** que llena ambos campos.

## Compilación

Requiere Android Studio con SDK 37 instalado (compileSdk 37, minSdk 26) y JDK 17 o superior.

```bash
./gradlew assembleDebug
./gradlew test
```

## Clave de Google Maps

La clave se inyecta en el manifest desde `local.properties`, archivo ignorado por git. Agregá esta línea con tu propia clave:

```properties
google.maps.api.key=TU_CLAVE_AQUI
```

Sin clave, la app muestra un panel "mapa no disponible" en el paso de GPS; la geovalidación sigue funcionando porque la distancia se calcula en el dispositivo.

## Arquitectura

- `domain`: modelos, casos de uso y contratos de repositorio.
- `data`: entidades Room, DAOs, mappers, seed y repositorios.
- `ui`: pantallas Compose, componentes, navegación y ViewModels.
- `util`: PDF, firma, ubicación, almacenamiento y constantes compartidas.

`DeliveryGateEvaluator` es la única autoridad de las reglas de bloqueo; el resumen, los botones y el submit consultan el mismo evaluador.

## Pruebas

86 unit tests cubren las reglas de negocio, los gates reales, el límite de video, el dataset sembrado y las credenciales demo.

```
gradlew test   # BUILD SUCCESSFUL
```
