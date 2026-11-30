# RoverLink

## 1. Datos del proyecto

| | |
|---|---|
| Integrantes | Jean Pierre · Alan Francisco |
| Sección | [Sección TI3042] |
| Problema que resuelve | Los vehículos RC caseros con Arduino/ESP32 suelen depender de controles genéricos sin validación de enlace, sin telemetría visible ni alertas de obstáculos, dificultando su operación segura y depuración en campo. |
| Qué hace el sistema | RoverLink controla un vehículo RC desde Android en modo horizontal mediante joysticks duales (aceleración y dirección), claxon y balizas, mientras recibe distancias en tiempo real de dos sensores ultrasónicos frontales y registra todo el tráfico TX/RX en una terminal integrada. |
| Placa | ESP32-WROOM-32 (DevKit v1) [ajustar si usan otra variante] |
| Sensores | 2× ultrasónicos frontales HC-SR04 (izquierdo y derecho, 0–400 cm) |
| Actuadores | 2× motores DC con puente H L298N, 1× buzzer activo (claxon), LEDs de balizas (opcional) |
| Enlace | Bluetooth Classic (SPP/RFCOMM) y Wi-Fi (TCP, UDP y HTTP) |
| Quién hizo qué | Jean Pierre: [tareas] · Alan Francisco: [tareas] |

## 2. Esquema de conexiones

| Pin ESP32 | Componente | Observación |
|---|---|---|
| GPIO 26 / 27 | L298N IN1 / IN2 (Motor Izq.) | Salidas digitales 3,3 V |
| GPIO 14 / 12 | L298N IN3 / IN4 (Motor Der.) | Salidas digitales 3,3 V |
| GPIO 25 / 33 | L298N ENA / ENB (PWM) | Control de velocidad PWM |
| GPIO 18 / 19 | HC-SR04 Izq. TRIG / ECHO | Divisor resistivo (1 kΩ / 2 kΩ) en ECHO a 3,3 V |
| GPIO 22 / 23 | HC-SR04 Der. TRIG / ECHO | Divisor resistivo (1 kΩ / 2 kΩ) en ECHO a 3,3 V |
| GPIO 4 | Buzzer activo (Claxon) | Transistor NPN + resistencia 1 kΩ |
| GPIO 2 | LED Balizas (opcional) | Resistencia limitadora 220 Ω |
| VIN / GND | Fuente 5 V (desde regulador/batería) | Masa común (GND) entre ESP32, L298N y sensores |

## 3. Protocolo de comunicación

**Formato de trama:** Comandos ASCII cortos terminados en `\n` (configurable en la app: ninguno, `\n`, `\r` o `\r\n`) sobre Bluetooth SPP (`UUID 00001101-0000-1000-8000-00805F9B34FB`), Wi-Fi TCP (`8080`), UDP (`4210`) o HTTP GET (`/cmd?c={cmd}` en puerto `80`). **Largo máximo:** `16` bytes por token de comando mapeado, `256` bytes en envío manual de terminal y `240` caracteres por línea de log (`RoverDefaults.kt`). **Qué pasa con una trama incompleta o corrupta:** En el ESP32 se descarta y responde `ERR:UNKNOWN_CMD` o `ERR:OUT_OF_RANGE`; en la app, `UltrasonicTelemetryParser.parse` descarta líneas malformadas o fuera de `0..400 cm` sin romper la UI, y `SecurityValidators.sanitizeLogMessage` elimina caracteres de control y saltos CRLF.

| Dirección | Comando / Trama | Parámetros | Rango válido | Respuesta |
|---|---|---|---|---|
| App → ESP32 | `F`, `B`, `L`, `R`, `G`, `I`, `H`, `J`, `S` | Movimiento / Detener | Token ASCII imprimible (1–16 bytes) | `ACK:MOVE` o `ERR:UNKNOWN_CMD` |
| App → ESP32 | `V` / `v` | Claxon ON / OFF | Carácter único | `ACK:HORN` |
| App → ESP32 | `X` / `x` | Balizas ON / OFF | Carácter único | `ACK:HAZARD` |
| App → ESP32 | `M` / `m` | Ultrasónicos ON / OFF | Carácter único | `ACK:US` |
| ESP32 → App | `US:<izq>,<der>\n` (o `FL:<izq>,FR:<der>`) | Distancias en cm | `0..400` cm (entero) | Actualiza HUD radar (peligro ≤20 cm, alerta ≤40 cm) y log RX |

**Códigos de error:** `ERR:UNKNOWN_CMD` (comando no reconocido), `ERR:OUT_OF_RANGE` (parámetro inválido), `ERR:TIMEOUT_STOP` (parada automática por pérdida de señal).

## 4. Seguridad

| # | Control | Cómo está aplicado (archivo/línea) | Cómo lo comprobaron |
|---|---|---|---|
| 1 | Autenticación exclusiva con Google Sign-In y aislamiento por usuario | `MainActivity.kt:63-105` bloquea la cabina hasta autenticar con Google Sign-In vía Jetpack Credential Manager (`GoogleAuthController.kt:48-165`, `AuthScreen.kt:37-143`, `AuthSignInCard.kt:40-158`); `firestore.rules:46-65` restringe `/users/{userId}` solo al dueño (`allow list: if false`). | Pruebas de reglas contra emulador Firestore (`firestore.test.js`, 3/3 aprobadas: bloqueo sin sesión, bloqueo cruzado y escritura válida del propietario). |
| 2 | Validación estricta de objetivos Wi-Fi y rutas HTTP | `SecurityValidators.kt:38-91` bloquea `0.0.0.0`, `169.254.169.254`, caracteres prohibidos, saltos de ruta (`..`, `//`) y puertos fuera de `1..65535`; `WifiHttpClient.kt` deshabilita redirecciones (`instanceFollowRedirects = false`) y limita la respuesta a `2048` bytes. | Pruebas unitarias en `SecurityValidatorsTest.kt` con IPs bloqueadas, puertos inválidos y rutas con traversal. |
| 3 | Sanitización TX/RX y redacción de secretos en logs | `SecurityValidators.kt:95-146` limpia caracteres de control, neutraliza inyección CRLF y redacta patrones `password`, `token` y `Bearer` antes de mostrar en Terminal. | Pruebas unitarias en `SecurityValidatorsTest.kt` y `TelemetryLogManagerTest.kt` (límite de 250 entradas). |

**Qué quedaría expuesto sin estos controles:** Un tercero en la misma red Wi-Fi o al alcance de Bluetooth podría inyectar destinos no deseados (SSRF/redirecciones), enviar comandos corruptos o inyectar trazas falsas en los logs; sin autenticación federada de Google ni reglas por propietario, cualquier usuario podría leer o sobrescribir perfiles de otros operadores en Firestore.

**Manejo de credenciales:** Ningún secreto, llave o certificado vive en Git: `.gitignore` excluye `*.jks`, `*.keystore`, `*.keystore.base64`, `.env`, `google-services.json`, `secrets.h` y `secrets.properties`. Las variables de entorno usan `.env.example` como plantilla y el firmware mantiene sus credenciales Wi-Fi/BT en `secrets.h` (creado localmente a partir de `secrets.example.h`).

**Alineación con ISO 27000:** Se aplicó mínimo privilegio (reglas Firestore denegadas por defecto, `allow list: if false`, permisos Android mínimos Bluetooth/Red sin almacenamiento amplio), reducción de superficie (acceso exclusivo con identidad verificada de Google sin contraseñas locales, `android:allowBackup="false"`, redirecciones HTTP bloqueadas, búferes acotados) y trazabilidad segura (logs sanitizados).

## 5. Datos personales

| Dato | ¿Viaja por el enlace? | ¿Se guarda? ¿Dónde? | Cómo se protege |
|---|---|---|---|
| Nombre visible, correo y foto de la cuenta Google (`uid`, `displayName`, `email`, `photoUrl`) | No (solo hacia Firebase Auth/Firestore por HTTPS/TLS) | Sí, en Cloud Firestore `/users/{uid}` | Acceso exclusivo del propietario (`request.auth.uid == userId`), `allow list: if false`, validación de esquema y TLS en tránsito |
| Distancias ultrasónicas y perfiles Wi-Fi locales | Sí (telemetría anónima del vehículo, sin datos personales) | Preferencias y perfiles Wi-Fi en DataStore local; telemetría solo en RAM (250 líneas) | Sin PII asociada; `android:allowBackup="false"` en `AndroidManifest.xml` |

## 6. Reconexión y plan de contingencia

**Reconexión en la app:** Ante una caída de socket BT/TCP/HTTP, `ConnectionCoordinator.handleConnectionLost` detiene el bucle de repetición de comandos, restablece los joysticks a reposo (`0f, 0f`), limpia las lecturas ultrasónicas y notifica el motivo en la barra superior y Terminal para reconectar en un toque (para el firmware y evolución futura se define espera exponencial: inicio `2 s`, crecimiento `×2` hasta tope de `30 s`, reiniciando al enlazar). **Estados visibles en la pantalla:** `DESCONECTADO`, `CONECTANDO…`, `ENLAZADO` y `ERROR DE ENLACE` (con banner contextual y trazas `SYS`/`ERR`).

**Plan de contingencia:**

| Falla | Qué detecta el sistema y cómo | Qué hace | Cómo se recupera |
|---|---|---|---|
| Se pierde el enlace app–ESP32 | Excepción de lectura/escritura en `BluetoothRfcommSession` o `WifiSocketTransport`; timeout watchdog en ESP32 (500 ms sin trama). | App detiene el bucle TX, pasa a `ERROR DE ENLACE` y alerta al usuario; ESP32 ejecuta parada de motores (`S`). | El usuario reconecta desde Conexión; al enlazar se reanuda el envío y telemetría. |
| El ESP32 se apaga o reinicia | Cierre abrupto del socket RFCOMM/TCP (EOF). | Motores quedan detenidos al arrancar en estado seguro; app limpia lecturas ultrasónicas (`--`). | Al volver a encender el ESP32, se selecciona nuevamente el módulo/perfil guardado. |
| La app se cierra o se cae | `onCleared()` libera sockets; el ESP32 deja de recibir comandos periódicos (`100 ms`). | Watchdog del ESP32 detiene motores tras `500 ms` sin señal. | Al reabrir la app, se restauran preferencias desde DataStore y el usuario vuelve a enlazar. |
| Sensor entrega datos inválidos | `UltrasonicTelemetryParser.parse` detecta formato corrupto o valor fuera de `0..400 cm`. | Descarta la muestra inválida y registra la línea sanitizada en Terminal sin bloquear la app. | La siguiente lectura válida actualiza automáticamente el radar frontal. |
| Intento de envío sin enlace activo | `ConnectionCoordinator.transmit` verifica `activeTransport == null`. | Registra vista previa local sin lanzar excepciones ni colgar la interfaz. | Se habilita la transmisión real apenas se establece enlace BT o Wi-Fi. |

**Estado seguro del actuador:** Motores completamente detenidos (`S`, PWM = `0`, pines IN1–IN4 en `LOW`), claxon apagado (`v`) y balizas desactivadas (`x`), aplicado al arrancar el ESP32, al desconectar desde la app o tras `500 ms` sin señal (watchdog).

## 7. Almacenamiento temporal sin conexión

**En la app (DataStore Preferences + Firestore):** RoverLink almacena de forma persistente y offline en Jetpack DataStore (`SettingsRepository.kt`, `WifiProfileSerializer.kt`) el mapeo de comandos, configuración de cabina, modo oscuro, límites de ejes y perfiles Wi-Fi guardados. La telemetría TX/RX se mantiene en memoria en un búfer circular de `250` entradas (`TelemetryLogManager.kt`) sin usar Room/SQLite porque las distancias instantáneas del vehículo no requieren cola histórica offline. El perfil del operador (`/users/{uid}`) se sincroniza con Cloud Firestore al iniciar sesión con Google (`UserProfileRepository.kt`).

**En el ESP32 (flash — diseño recomendado para firmware):**

| Dato | Valor |
|---|---|
| Mecanismo | NVS (`Preferences`) en partición flash del ESP32 |
| Tamaño de cada lectura | `16` bytes (timestamp + dist. izq. + dist. der. + estado/checksum) |
| Espacio asignado | `16 KB` en partición NVS |
| Lecturas que caben | ~`1000` registros (con metadatos NVS) |
| Qué pasa cuando se llena | Buffer circular: sobrescribe el registro más antiguo |
| Cómo se protege la flash del desgaste | Acumulación en RAM y escritura por lotes cada `20` eventos o solo ante alertas críticas |
| Cómo se vacía al reconectar | Al recibir confirmación de enlace desde la app, vuelca pendientes y reinicia índices |

## 8. Consumo de energía

**Alimentación del prototipo:** Batería Li-Ion 2S (`2× 18650`) — capacidad: `2200 mAh` a `7,4 V` (regulada a `5 V` para ESP32/sensores).

| Componente | Estado | Corriente (mA) | Fuente del dato | % del tiempo en ese estado | Corriente promedio (mA) |
|---|---|---:|---|---:|---:|
| ESP32-WROOM-32 | Activo TX/RX Wi-Fi o BT | 160 | Espressif ESP32 Datasheet v4.5, sec. 5.2 | 80 % | 128,0 |
| ESP32-WROOM-32 | Modem-sleep / espera | 20 | Espressif ESP32 Datasheet v4.5, sec. 5.2 | 20 % | 4,0 |
| 2× HC-SR04 | Medición periódica (15 mA c/u) | 30 | HC-SR04 Datasheet (ElecFreaks) | 50 % | 15,0 |
| 2× Motores DC + L298N | Conducción activa promedio | 450 | L298N Datasheet (ST) + motor TT 6 V típico | 40 % | 180,0 |
| Buzzer + LEDs | Uso intermitente | 35 | Hoja típica buzzer activo 5 V + LED 5 mm | 10 % | 3,5 |
| **Total** | | | | | **330,5 mA** |

**Autonomía estimada** = `2200 mAh × 0,8 ÷ 330,5 mA` = **5,3 horas** de operación mixta (el factor `0,8` contempla pérdidas del regulador y descarga útil real).

**Consumo de la app en el móvil:** Los principales consumidores son el radio Bluetooth/Wi-Fi activo, el mantenimiento de pantalla encendida y el envío repetido de comandos. Para reducirlo, la app permite desactivar `Mantener pantalla encendida`, solo repite tramas cada `100 ms` mientras el joystick está desplazado, detiene el escaneo Bluetooth al salir/conectar y limita el historial de terminal a `250` líneas en memoria.

**Decisiones para ahorrar energía:** Muestreo ultrasónico acotado (5–10 Hz, suficiente para reacción manual), apagado opcional de sensores con botón dedicado (`M`/`m`), suspensión de envíos cuando los ejes vuelven al centro (`STOP`) y modo oscuro OLED nativo en la app.

## 9. Compatibilidad

| | |
|---|---|
| `minSdk` | `24` (Android 7.0 Nougat) — compatibilidad amplia con teléfonos reales y soporte nativo para Jetpack Compose, Credential Manager y APIs Bluetooth/Wi-Fi modernas |
| `targetSdk` | `36` (Android 16, `compileSdk = 36.1`) |
| Arquitecturas / ABIs | Universal (Kotlin/Compose puro sin librerías nativas propias: `arm64-v8a`, `armeabi-v7a`, `x86_64`) |

| Dispositivo | Android | Arquitectura | Resultado |
|---|---|---|---|
| Emulador Android Studio (Streaming) | Android 16 (API 36) | `x86_64` / `arm64-v8a` | Compila y ejecuta interfaz, Google Sign-In, terminal y pruebas |
| [Marca y modelo físico 1] | [Versión Android] | [arm64-v8a] | [Pendiente prueba con ESP32 físico] |

## 10. Cómo compilar y ejecutar

**Firmware:** Arduino IDE `2.3+` (o PlatformIO), placa `ESP32 Dev Module` (`esp32` by Espressif `v3.x`), librerías `BluetoothSerial` / `WiFi` incluidas en el core ESP32. Crear `secrets.h` a partir de `secrets.example.h` (fuera de Git) con SSID/clave Wi-Fi o PIN propios antes de flashear.

**App:** Android Studio Ladybug/Meerkat+ con JDK 11+ y Gradle Kotlin DSL. Colocar `app/google-services.json` del proyecto Firebase (con Google Sign-In habilitado y huellas SHA-1/SHA-256 registradas). Compilar APK de depuración con `gradle :app:assembleDebug` y ejecutar pruebas unitarias con `gradle :app:testDebugUnitTest`. El APK compilado para entrega se publica en la sección **Releases** del repositorio (no versionado en Git).

**Orden de arranque para la demostración:**
1. Encender la batería del vehículo ESP32 y verificar que los motores permanecen en reposo (`STOP`).
2. Abrir **RoverLink** en Android e iniciar sesión con una cuenta de Google.
3. Ir a **Conexión**, elegir **Bluetooth** (módulo vinculado) o **Wi-Fi** (perfil IP/puerto del ESP32) y pulsar **Conectar**.
4. Confirmar estado `ENLAZADO`, probar joysticks, claxon, lectura de sensores ultrasónicos y monitoreo en vivo en **Terminal**.

## 11. Qué no funcionó y qué mejoraríamos

- **Registro con correo y contraseña reemplazado por alta con Google:** El proyecto Firebase aprovisionado opera exclusivamente con Google Sign-In, por lo que el formulario clásico de correo/contraseña fallaba en ejecución. Ahora tanto **Continuar con Google** como **Crear cuenta nueva con Google** utilizan Jetpack Credential Manager + Google Identity (con selección de cuenta limpia para registrar cuentas nuevas).
- **Reconexión automática con backoff exponencial:** Actualmente la pérdida de enlace detiene los controles de forma segura y avisa al usuario para reconectar manualmente; como mejora inmediata implementaríamos reconexión automática con espera exponencial (`2 s` a `30 s`).
- **Calibración física HC-SR04:** Las pruebas unitarias JVM validan seguridad, ejes y parser ultrasónico, pero en físico la precisión depende del ángulo de montaje y ruido eléctrico de los motores, por lo que convendría agregar filtro de mediana en el ESP32.
