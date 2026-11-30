package com.example.ui.cockpit.help

import com.example.model.CommandMap

enum class CockpitHelpTarget {
    VERTICAL_JOYSTICK,
    HORIZONTAL_JOYSTICK,
    ULTRASONIC_HUD,
    ULTRASONIC_TOGGLE,
    HORN,
    HAZARD,
    CONNECTION,
    SETTINGS,
    COMMAND_PILL,
    TERMINAL,
    TELEMETRY_DRAWER,
    HELP_BUTTON
}

data class CockpitHelpCopy(
    val shortTitle: String,
    val shortCaption: String,
    val detailTitle: String,
    val detailDescription: String,
    val protocolHint: String,
    val isCircularControl: Boolean = true,
    val overlaysControlCenter: Boolean = false
)

internal fun helpCopyFor(target: CockpitHelpTarget, map: CommandMap): CockpitHelpCopy = when (target) {
    CockpitHelpTarget.VERTICAL_JOYSTICK -> CockpitHelpCopy(
        shortTitle = "Avance / Retroceso",
        shortCaption = "Sube o baja · Frena al soltar",
        detailTitle = "Joystick de Avance y Retroceso",
        detailDescription = "Desliza arriba para avanzar o abajo para retroceder. Al soltar vuelve al centro y detiene el vehículo.",
        protocolHint = "TX: '${map.forward}' arriba · '${map.backward}' abajo · '${map.stop}' al soltar",
        isCircularControl = true,
        overlaysControlCenter = true
    )
    CockpitHelpTarget.HORIZONTAL_JOYSTICK -> CockpitHelpCopy(
        shortTitle = "Dirección",
        shortCaption = "Giro izq / der y diagonales",
        detailTitle = "Joystick de Dirección",
        detailDescription = "Desliza a izquierda o derecha para girar. Úsalo junto al joystick izquierdo para curvas en diagonal.",
        protocolHint = "TX: '${map.left}' izq · '${map.right}' der · Diag: '${map.forwardLeft}/${map.forwardRight}/${map.backwardLeft}/${map.backwardRight}'",
        isCircularControl = true,
        overlaysControlCenter = true
    )
    CockpitHelpTarget.ULTRASONIC_HUD -> CockpitHelpCopy(
        shortTitle = "Sensores frontales",
        shortCaption = "Distancia IZQ / DER (cm)",
        detailTitle = "Monitor de Sensores Ultrasónicos",
        detailDescription = "Muestra en tiempo real la distancia medida por los dos sensores ultrasónicos del frente (ámbar <40 cm, rojo <20 cm).",
        protocolHint = "RX esperado: 'US:izq,der' · 'L:25,R:40' · '25,40'",
        isCircularControl = false
    )
    CockpitHelpTarget.ULTRASONIC_TOGGLE -> CockpitHelpCopy(
        shortTitle = "Sensores ON/OFF",
        shortCaption = "Activa lectura frontal",
        detailTitle = "Interruptor de Sensores Ultrasónicos",
        detailDescription = "Activa o desactiva la lectura de los sensores ultrasónicos frontales en tu microcontrolador.",
        protocolHint = "TX: '${map.ultrasonicOn}' activar · '${map.ultrasonicOff}' desactivar"
    )
    CockpitHelpTarget.HORN -> CockpitHelpCopy(
        shortTitle = "Claxon",
        shortCaption = "Mantén para sonar",
        detailTitle = "Claxon del Vehículo",
        detailDescription = "Mantén pulsado este botón para activar la bocina. Al soltar se apaga automáticamente.",
        protocolHint = "TX: '${map.hornOn}' al pulsar · '${map.hornOff}' al soltar"
    )
    CockpitHelpTarget.HAZARD -> CockpitHelpCopy(
        shortTitle = "Balizas",
        shortCaption = "Luces de emergencia",
        detailTitle = "Balizas de Emergencia",
        detailDescription = "Enciende o apaga las luces intermitentes de emergencia. Puedes ocultarlo en Ajustes si no lo usas.",
        protocolHint = "TX: '${map.hazardOn}' encender · '${map.hazardOff}' apagar"
    )
    CockpitHelpTarget.CONNECTION -> CockpitHelpCopy(
        shortTitle = "Conexión",
        shortCaption = "Enlace BT o Wi-Fi",
        detailTitle = "Conexión Bluetooth / Wi-Fi",
        detailDescription = "Busca y conecta tu módulo Bluetooth Classic (HC-05/ESP32) o enlaza por Wi-Fi (TCP, UDP o HTTP).",
        protocolHint = "Rojo (✕): desconectado · Verde (✓): conectado"
    )
    CockpitHelpTarget.SETTINGS -> CockpitHelpCopy(
        shortTitle = "Ajustes",
        shortCaption = "Mapeo y opciones",
        detailTitle = "Ajustes y Mapeo de Comandos",
        detailDescription = "Configura controles visibles en cabina, personaliza cada comando TX/RX y ajusta vibración o repetición.",
        protocolHint = "Los cambios se guardan automáticamente"
    )
    CockpitHelpTarget.COMMAND_PILL -> CockpitHelpCopy(
        shortTitle = "Comando activo",
        shortCaption = "Última señal TX",
        detailTitle = "Monitor de Comando Activo",
        detailDescription = "Muestra en vivo el carácter de dirección enviado al vehículo y abre la consola serial al tocarlo.",
        protocolHint = "Opcional · Activable o desactivable en Ajustes",
        isCircularControl = false
    )
    CockpitHelpTarget.TERMINAL -> CockpitHelpCopy(
        shortTitle = "Terminal",
        shortCaption = "Consola TX / RX",
        detailTitle = "Terminal Serial TX / RX",
        detailDescription = "Abre el monitor en tiempo real para inspeccionar paquetes enviados y recibidos del hardware.",
        protocolHint = "También disponible desde el panel rápido (^)"
    )
    CockpitHelpTarget.TELEMETRY_DRAWER -> CockpitHelpCopy(
        shortTitle = "Panel rápido",
        shortCaption = "Telemetría y terminal",
        detailTitle = "Panel Rápido de Telemetría",
        detailDescription = "Despliega el estado del enlace, distancias de ambos sensores, contadores TX/RX y acceso al Terminal.",
        protocolHint = "Toca la pestaña (^) cuando necesites el resumen",
        isCircularControl = false
    )
    CockpitHelpTarget.HELP_BUTTON -> CockpitHelpCopy(
        shortTitle = "Salir de ayuda",
        shortCaption = "Cerrar guía",
        detailTitle = "Modo Ayuda",
        detailDescription = "Toca nuevamente para volver al control normal del vehículo.",
        protocolHint = "Los controles permanecen bloqueados durante la ayuda"
    )
}
