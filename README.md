# RoverLink

Controlador Android en formato horizontal (`sensorLandscape`) para vehículos RC basados en Arduino, ESP32 y módulos compatibles mediante **Bluetooth Classic (SPP / RFCOMM)** y **Wi-Fi (TCP, UDP y HTTP)**.

## Características principales

- **Cabina de conducción limpia (OLED Emerald / Claro)**: Joysticks analógicos duales independientes (aceleración vertical y dirección horizontal) con háptica progresiva de 4 etapas, claxon táctil y controles opcionales (balizas, píldora de comando, radar ultrasónico frontal y logs en vivo).
- **Dos sensores ultrasónicos frontales**: Lectura y visualización en tiempo real (izquierdo y derecho en cm) con alertas de proximidad y botón dedicado para alternar el módulo en el vehículo.
- **Modo Ayuda interactivo (`?`)**: Superposición visual que resalta simultáneamente cada control visible en la cabina con líneas guía y tarjetas detalladas de comandos TX/RX.
- **Menú lateral de configuración**: Selector de modo `BÁSICO` / `AVANZADO`, vibración, háptica, modo oscuro, idioma, tamaño de joysticks, límites de ejes (`Máx F/B`, `Máx L/R`), visibilidad de controles, visor rápido de logs y restablecimiento de fábrica.
- **Terminal en vivo**: Consola de dos paneles con filtros (`Todo`, `RX`, `TX`, `SYS`), vista hexadecimal (`HEX`), desplazamiento automático, copiado al portapapeles, envío manual sanitizado y acceso rápido a comandos.

## Estructura del proyecto

Todos los archivos fuente Kotlin en `app/src/main/java/com/example/` están modularizados por responsabilidad y se mantienen por debajo de las **200 líneas de código**:

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Punto de entrada y navegación Compose
├── config/
│   └── RoverDefaults.kt             # Constantes técnicas, límites, puertos y rutas
├── model/                           # Modelos de dominio e interfaces de estado
│   ├── ConnectionModels.kt
│   ├── ControlSettingsModels.kt
│   └── UltrasonicTelemetry.kt
├── security/
│   └── SecurityValidators.kt        # Validación de red, sanitización TX/RX y redacción de logs
├── data/
│   ├── bluetooth/                   # Permisos, broadcast monitor, catálogo, sesión RFCOMM
│   ├── wifi/                        # Cliente HTTP (sin redirecciones), transporte TCP/UDP
│   └── settings/                    # Claves DataStore, serializador JSON de perfiles y repositorio
├── viewmodel/                       # Estado MVVM, coordinador de enlace, ejes, sesión y logs
└── ui/
    ├── theme/                       # Paleta, tipografía y tema Material 3 claro/oscuro
    ├── components/                  # Barra superior, íconos vectoriales, joysticks y radar ultrasónico
    ├── cockpit/                     # Cabina principal, controles, logs en vivo, ayuda y cajón lateral
    ├── connection/                  # Gestión Bluetooth Classic y perfiles Wi-Fi
    ├── terminal/                    # Consola de telemetría TX/RX y envío manual
    └── settings/                    # Mapeo de comandos y guía de protocolo
```

## Convenciones de nombres

- **Paquetes y carpetas**: agrupados por capa técnica (`config`, `model`, `security`, `data`, `viewmodel`) y por funcionalidad en UI (`ui/cockpit`, `ui/connection`, `ui/terminal`, `ui/settings`).
- **Archivos**: `PascalCase` descriptivo por responsabilidad (`WifiHttpClient.kt`, `DriveAxisController.kt`, `CockpitHelpCanvas.kt`).
- **Identificadores UI**: `snake_case` consistente en `Modifier.testTag(...)` y recursos `strings.xml`.

## Protocolo de hardware

### Enlace de transporte
- **Bluetooth Classic SPP**: UUID estándar `00001101-0000-1000-8000-00805F9B34FB`.
- **Wi-Fi**: TCP (puerto por defecto `8080`), UDP (`4210`) o HTTP GET (`80`, plantilla `/cmd?c={cmd}`).

### Comandos salientes (TX por defecto)
- Dirección: `F` (avanzar), `B` (retroceder), `L` (izquierda), `R` (derecha), `G` / `I` / `H` / `J` (diagonales), `S` (detener).
- Accesorios: `V` / `v` (claxon activado/desactivado), `X` / `x` (balizas), `U` / `u` (sensores ultrasónicos).

### Telemetría ultrasónica entrante (RX)
La app analiza automáticamente tramas con lecturas en centímetros (`0..400 cm`) en cualquiera de estos formatos:
- `US:25,40`
- `L:25,R:40` o `FL:25,FR:40`
- `25,40`

## Controles de seguridad implementados

- **Validación estricta de objetivos Wi-Fi**: bloquea direcciones de enlace local/metadatos (`169.254.x.x`), `0.0.0.0`, esquemas inyectados, credenciales embebidas y saltos de ruta (`..`, `//`, CRLF).
- **HTTP endurecido**: redirecciones deshabilitadas (`instanceFollowRedirects = false`) y lectura acotada en bytes.
- **Sanitización de entradas y salidas**: limpieza de caracteres de control en tokens de comando, nombres de dispositivos y payloads manuales; redacción automática de credenciales (`password`, `token`, `Bearer`) y neutralización de inyección de saltos de línea en logs.
- **Protección de memoria y almacenamiento**: búfer circular acotado a `250` entradas de telemetría, límites de tamaño en flujos RX y `android:allowBackup="false"` en el manifiesto.

## Pruebas unitarias

Ejecuta la batería completa de pruebas JVM y Robolectric con:

```bash
gradle :app:testDebugUnitTest
```
