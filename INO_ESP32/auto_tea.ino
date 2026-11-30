#include <Arduino.h>
#include "BluetoothSerial.h"

BluetoothSerial SerialBT;

// L298N

const int IN1 = 26;
const int IN2 = 27;
const int IN3 = 14;
const int IN4 = 25;

// SENSORES DELANTEROS

const int TRIG_IZQ = 32;
const int ECHO_IZQ = 33;

const int TRIG_DER = 18;
const int ECHO_DER = 19;

// BUZZER

const int BUZZER_PIN = 23;

const bool BUZZER_PASIVO = true;
const bool BUZZER_ACTIVO_NIVEL_ALTO = true;

const int FRECUENCIA_BUZZER = 2200;

// CONFIGURACION

const float DISTANCIA_ALERTA = 100.0;
const float DISTANCIA_PARADA = 15.0;

// Tiempo minimo de retencion de la alerta (1 segundo)
const uint32_t BUZZER_HOLD_MS = 1000;

// Intervalos de lectura
const uint32_t INTERVALO_SENSOR = 65;
const uint32_t TIMEOUT_SENSOR = 500;

// ESTADO COMPARTIDO

struct EstadoCompartido {

  float izquierda = -1;
  float derecha = -1;

  uint32_t tiempoIzq = 0;
  uint32_t tiempoDer = 0;

  // Ultima deteccion de obstaculo
  uint32_t tiempoUltimaAlerta = 0;

  float ultimaDistanciaAlerta = -1;

  char comando = 'S';
  char movimiento = 'S';

  bool conectado = false;
  bool bloqueado = false;
  bool buzzerActivo = false;

  uint32_t secuenciaStop = 0;
};

EstadoCompartido estado;

portMUX_TYPE mutexEstado =
  portMUX_INITIALIZER_UNLOCKED;

// MEDICION ULTRASONICA

float medirDistancia(int trig, int echo) {

  digitalWrite(trig, LOW);
  delayMicroseconds(2);

  digitalWrite(trig, HIGH);
  delayMicroseconds(10);

  digitalWrite(trig, LOW);

  uint32_t duracion =
    pulseIn(echo, HIGH, 25000UL);

  if (duracion == 0) {
    return -1;
  }

  return duracion * 0.0343f / 2.0f;
}

// DISTANCIA MINIMA

float distanciaMasCercana(
  const EstadoCompartido &datos,
  uint32_t ahora
) {

  float menor = -1;

  bool izqReciente =
    datos.tiempoIzq != 0 &&
    ahora - datos.tiempoIzq <= TIMEOUT_SENSOR;

  bool derReciente =
    datos.tiempoDer != 0 &&
    ahora - datos.tiempoDer <= TIMEOUT_SENSOR;

  if (izqReciente && datos.izquierda > 0) {
    menor = datos.izquierda;
  }

  if (derReciente && datos.derecha > 0) {

    if (menor < 0 || datos.derecha < menor) {
      menor = datos.derecha;
    }
  }

  return menor;
}

// ACTUALIZAR LECTURA DEL SENSOR

void actualizarSensor(
  bool izquierdo,
  float distancia,
  uint32_t tiempo
) {

  portENTER_CRITICAL(&mutexEstado);

  if (izquierdo) {

    estado.izquierda = distancia;
    estado.tiempoIzq = tiempo;

  } else {

    estado.derecha = distancia;
    estado.tiempoDer = tiempo;
  }

  // Registrar alerta mientras se solicita avanzar

  if (estado.comando == 'F') {

    float menor = -1;

    bool izqReciente =
      tiempo - estado.tiempoIzq <= TIMEOUT_SENSOR;

    bool derReciente =
      tiempo - estado.tiempoDer <= TIMEOUT_SENSOR;

    if (izqReciente && estado.izquierda > 0) {
      menor = estado.izquierda;
    }

    if (derReciente && estado.derecha > 0) {

      if (menor < 0 || estado.derecha < menor) {
        menor = estado.derecha;
      }
    }

    if (menor > 0 &&
        menor <= DISTANCIA_ALERTA) {

      estado.tiempoUltimaAlerta = tiempo;
      estado.ultimaDistanciaAlerta = menor;
    }
  }

  portEXIT_CRITICAL(&mutexEstado);
}

// FRENADO ELECTRICO

void aplicarFreno() {

  // Ambos terminales de cada motor
  // quedan al mismo potencial.

  digitalWrite(IN1, LOW);
  digitalWrite(IN2, LOW);

  digitalWrite(IN3, LOW);
  digitalWrite(IN4, LOW);
}

// CONTROL DE MOTORES

void aplicarMovimiento(char dir) {

  switch (dir) {

    case 'F':

      digitalWrite(IN1, HIGH);
      digitalWrite(IN2, LOW);

      digitalWrite(IN3, HIGH);
      digitalWrite(IN4, LOW);

      break;

    case 'B':

      digitalWrite(IN1, LOW);
      digitalWrite(IN2, HIGH);

      digitalWrite(IN3, LOW);
      digitalWrite(IN4, HIGH);

      break;

    case 'L':

      digitalWrite(IN1, LOW);
      digitalWrite(IN2, HIGH);

      digitalWrite(IN3, HIGH);
      digitalWrite(IN4, LOW);

      break;

    case 'R':

      digitalWrite(IN1, HIGH);
      digitalWrite(IN2, LOW);

      digitalWrite(IN3, LOW);
      digitalWrite(IN4, HIGH);

      break;

    default:

      aplicarFreno();
      break;
  }
}

// TAREA 1 - BLUETOOTH

void tareaBluetooth(void *parametro) {

  for (;;) {

    bool conectado = SerialBT.hasClient();

    portENTER_CRITICAL(&mutexEstado);

    estado.conectado = conectado;

    if (!conectado) {
      estado.comando = 'S';
    }

    portEXIT_CRITICAL(&mutexEstado);

    if (conectado) {

      for (int i = 0;
           i < 32 && SerialBT.available();
           i++) {

        char c = SerialBT.read();

        if (c == 'F' || c == 'B' ||
            c == 'L' || c == 'R' ||
            c == 'S') {

          portENTER_CRITICAL(&mutexEstado);

          estado.comando = c;

          if (c == 'S') {
            estado.secuenciaStop++;
          }

          portEXIT_CRITICAL(&mutexEstado);
        }
      }
    }

    vTaskDelay(pdMS_TO_TICKS(10));
  }
}

// TAREA 2 - SENSORES

void tareaSensores(void *parametro) {

  for (;;) {

    // Sensor izquierdo

    float izquierda = medirDistancia(
      TRIG_IZQ, ECHO_IZQ
    );

    actualizarSensor(
      true, izquierda, millis()
    );

    vTaskDelay(
      pdMS_TO_TICKS(INTERVALO_SENSOR)
    );

    // Sensor derecho

    float derecha = medirDistancia(
      TRIG_DER, ECHO_DER
    );

    actualizarSensor(
      false, derecha, millis()
    );

    vTaskDelay(
      pdMS_TO_TICKS(INTERVALO_SENSOR)
    );
  }
}

// TAREA 3 - MOTORES

void tareaMotores(void *parametro) {

  bool bloqueoLocal = false;

  uint32_t ultimoStop = 0;

  char salidaAnterior = 'S';

  for (;;) {

    EstadoCompartido datos;

    portENTER_CRITICAL(&mutexEstado);
    datos = estado;
    portEXIT_CRITICAL(&mutexEstado);

    uint32_t ahora = millis();

    // Liberar bloqueo al recibir S

    if (datos.secuenciaStop != ultimoStop) {

      bloqueoLocal = false;
      ultimoStop = datos.secuenciaStop;
    }

    if (!datos.conectado) {
      bloqueoLocal = false;
    }

    // Permitir maniobras distintas al avance

    if (datos.comando != 'F') {
      bloqueoLocal = false;
    }

    char salida = 'S';

    bool izqReciente =
      datos.tiempoIzq != 0 &&
      ahora - datos.tiempoIzq <= TIMEOUT_SENSOR;

    bool derReciente =
      datos.tiempoDer != 0 &&
      ahora - datos.tiempoDer <= TIMEOUT_SENSOR;

    float distancia =
      distanciaMasCercana(datos, ahora);

    if (datos.conectado) {

      if (datos.comando == 'F') {

        if (bloqueoLocal) {

          // Mantener bloqueo hasta soltar avance
          salida = 'S';

        } else if (!izqReciente || !derReciente) {

          // Esperar lecturas recientes de ambos sensores
          salida = 'S';

        } else if (distancia > 0 &&
                   distancia <= DISTANCIA_PARADA) {

          // Obstaculo detectado
          bloqueoLocal = true;
          salida = 'S';

        } else {

          salida = 'F';
        }
      }

      else if (datos.comando == 'B') {
        salida = 'B';
      }

      else if (datos.comando == 'L') {
        salida = 'L';
      }

      else if (datos.comando == 'R') {
        salida = 'R';
      }
    }

    // Aplicar salida fisica

    if (salida != salidaAnterior) {

      aplicarMovimiento(salida);
      salidaAnterior = salida;
    }

    portENTER_CRITICAL(&mutexEstado);

    estado.movimiento = salida;
    estado.bloqueado = bloqueoLocal;

    portEXIT_CRITICAL(&mutexEstado);

    vTaskDelay(pdMS_TO_TICKS(20));
  }
}

// BUZZER

void apagarBuzzer() {

  if (BUZZER_PASIVO) {

    ledcWrite(BUZZER_PIN, 0);

  } else {

    digitalWrite(
      BUZZER_PIN,
      BUZZER_ACTIVO_NIVEL_ALTO ? LOW : HIGH
    );
  }
}

// TAREA 4 - BUZZER

void tareaBuzzer(void *parametro) {

  for (;;) {

    EstadoCompartido datos;

    portENTER_CRITICAL(&mutexEstado);
    datos = estado;
    portEXIT_CRITICAL(&mutexEstado);

    uint32_t ahora = millis();

    // No depende del movimiento actual.
    // Solo depende del tiempo de la ultima alerta.

    bool alarma =
      datos.tiempoUltimaAlerta != 0 &&
      ahora - datos.tiempoUltimaAlerta
        <= BUZZER_HOLD_MS;

    if (alarma) {

      float distancia =
        datos.ultimaDistanciaAlerta;

      if (distancia < 0) {
        distancia = DISTANCIA_ALERTA;
      }

      float proximidad =
        (DISTANCIA_ALERTA - distancia) /
        (DISTANCIA_ALERTA - DISTANCIA_PARADA);

      proximidad = constrain(
        proximidad, 0.0f, 1.0f
      );

      if (BUZZER_PASIVO) {

        // Sonido continuo con PWM (volumen reducido)

        int intensidad =
          2 + (int)(proximidad * 30);

        ledcWrite(
          BUZZER_PIN, intensidad
        );

      } else {

        // Buzzer activo:
        // pitidos progresivamente mas frecuentes

        uint32_t periodo =
          900 - (uint32_t)(
            proximidad * 750
          );

        uint32_t duracion =
          70 + (uint32_t)(
            proximidad * 50
          );

        bool encendido =
          (ahora % periodo) < duracion;

        if (!BUZZER_ACTIVO_NIVEL_ALTO) {
          encendido = !encendido;
        }

        digitalWrite(
          BUZZER_PIN, encendido
        );
      }

    } else {

      apagarBuzzer();
    }

    portENTER_CRITICAL(&mutexEstado);

    estado.buzzerActivo = alarma;

    portEXIT_CRITICAL(&mutexEstado);

    vTaskDelay(pdMS_TO_TICKS(10));
  }
}

// DEBUG SENSORES

void imprimirSensor(
  const char *nombre,
  float distancia,
  uint32_t tiempo
) {

  Serial.print(nombre);
  Serial.print(": ");

  if (tiempo == 0 ||
      millis() - tiempo > TIMEOUT_SENSOR) {

    Serial.println("SIN DATOS RECIENTES");
    return;
  }

  if (distancia <= 0) {

    Serial.println("SIN ECO");
    return;
  }

  Serial.print(distancia, 1);
  Serial.print(" cm ");

  if (distancia <= DISTANCIA_PARADA) {

    Serial.println("[PARADA]");

  } else if (distancia <= DISTANCIA_ALERTA) {

    Serial.println("[ALERTA]");

  } else {

    Serial.println("[LIBRE]");
  }
}

// TAREA 5 - DEBUG

void tareaDebug(void *parametro) {

  for (;;) {

    EstadoCompartido datos;

    portENTER_CRITICAL(&mutexEstado);
    datos = estado;
    portEXIT_CRITICAL(&mutexEstado);

    Serial.println();
    Serial.println("======= AUTO RC =======");

    imprimirSensor(
      "IZQUIERDO",
      datos.izquierda,
      datos.tiempoIzq
    );

    imprimirSensor(
      "DERECHO  ",
      datos.derecha,
      datos.tiempoDer
    );

    Serial.print("Distancia minima: ");

    Serial.println(
      distanciaMasCercana(datos, millis())
    );

    Serial.print("Comando: ");
    Serial.println(datos.comando);

    Serial.print("Movimiento: ");
    Serial.println(datos.movimiento);

    Serial.print("Bloqueo avance: ");
    Serial.println(
      datos.bloqueado ? "ACTIVO" : "NO"
    );

    Serial.print("Buzzer: ");
    Serial.println(
      datos.buzzerActivo ? "ACTIVO" : "APAGADO"
    );

    Serial.println("=======================");

    vTaskDelay(pdMS_TO_TICKS(500));
  }
}

// SETUP

void setup() {

  Serial.begin(115200);

  // Motores

  pinMode(IN1, OUTPUT);
  pinMode(IN2, OUTPUT);
  pinMode(IN3, OUTPUT);
  pinMode(IN4, OUTPUT);

  aplicarFreno();

  // Sensores

  pinMode(TRIG_IZQ, OUTPUT);
  pinMode(ECHO_IZQ, INPUT);

  pinMode(TRIG_DER, OUTPUT);
  pinMode(ECHO_DER, INPUT);

  digitalWrite(TRIG_IZQ, LOW);
  digitalWrite(TRIG_DER, LOW);

  // Buzzer

  if (BUZZER_PASIVO) {

    if (!ledcAttach(
      BUZZER_PIN,
      FRECUENCIA_BUZZER,
      8
    )) {

      Serial.println("ERROR PWM BUZZER");
    }

  } else {

    pinMode(BUZZER_PIN, OUTPUT);
  }

  apagarBuzzer();

  // Bluetooth

  SerialBT.begin("ESP32_CAR");

  // ===================================
  // TAREAS FREERTOS
  // ===================================

  xTaskCreatePinnedToCore(
    tareaBluetooth,
    "Bluetooth",
    4096,
    NULL,
    3,
    NULL,
    1
  );

  xTaskCreatePinnedToCore(
    tareaSensores,
    "Sensores",
    3072,
    NULL,
    2,
    NULL,
    1
  );

  xTaskCreatePinnedToCore(
    tareaMotores,
    "Motores",
    3072,
    NULL,
    4,
    NULL,
    1
  );

  xTaskCreatePinnedToCore(
    tareaBuzzer,
    "Buzzer",
    3072,
    NULL,
    3,
    NULL,
    1
  );

  xTaskCreatePinnedToCore(
    tareaDebug,
    "Debug",
    3072,
    NULL,
    1,
    NULL,
    1
  );

  Serial.println("Sistema FreeRTOS iniciado");
}


void loop() {

  vTaskDelay(pdMS_TO_TICKS(1000));
}