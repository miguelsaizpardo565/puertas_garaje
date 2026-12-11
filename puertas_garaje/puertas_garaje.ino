#include <ESP8266WiFi.h>
#include <PubSubClient.h>

// --- Configuración WiFi con IP Estática ---
const char* WIFI_SSID = "casa";
const char* WIFI_PASS = "lavidaessueno";

IPAddress local_IP(192, 168, 1, 141);
IPAddress gateway(192, 168, 1, 1);       // Ajusta si tu router usa otra IP (ej. 192.168.1.254)
IPAddress subnet(255, 255, 255, 0);
IPAddress primaryDNS(1, 1, 1, 1);        // DNS opcional (Cloudflare)
IPAddress secondaryDNS(8, 8, 8, 8);      // DNS secundario opcional (Google)

// --- Configuración Flespi.io ---
const char* MQTT_SERVER   = "mqtt.flespi.io";
const int   MQTT_PORT     = 1883; 
const char* FLESPI_TOKEN  = "zAlVCmj4ZTHaTxkuqpPqcJPl4Oc7Hy7J6UQlxahtwnyBOxZg5L0w31nXbpo1rBC2";

// --- Topics MQTT ---
const char* TOPIC_ARRIBA = "puerta_garaje/arriba/comando";
const char* TOPIC_ABAJO  = "puerta_garaje/abajo/comando";

// --- Asignación de Pines ---
const int PIN_RELE_ARRIBA = 0; // GPIO0 -> Relé 1
const int PIN_RELE_ABAJO  = 2; // GPIO2 -> Relé 2

// Lógica de relés: Nivel BAJO activa, nivel ALTO desactiva
const int RELE_ON  = LOW;
const int RELE_OFF = HIGH;

const unsigned long DURACION_PULSO_MS = 500;

WiFiClient espClient;
PubSubClient client(espClient);

void setup_wifi() {
  if ( WiFi.status() != WL_CONNECTED ) {
    delay(10);
    WiFi.mode(WIFI_STA);

    // Configuración de la IP Fija
    if (!WiFi.config(local_IP, gateway, subnet, primaryDNS, secondaryDNS)) {
      // Si falla la configuración de IP estática, el ESP continuará pero lo notificará si hay puerto serie
    }

    WiFi.begin(WIFI_SSID, WIFI_PASS);

    while (WiFi.status() != WL_CONNECTED) {
      delay(500);
      Serial.println("no conectado wifi");
    }
    Serial.println("conectado wifi");
  }
}

void activarRele(int pin) {
  digitalWrite(pin, RELE_ON);
  delay(DURACION_PULSO_MS);
  digitalWrite(pin, RELE_OFF);
}

void callback(char* topic, byte* payload, unsigned int length) {
  String topicStr = String(topic);

  Serial.println("MQTT topic " + String(topic));
  if (topicStr == TOPIC_ARRIBA) {
    activarRele(PIN_RELE_ARRIBA);
  } else if (topicStr == TOPIC_ABAJO) {
    activarRele(PIN_RELE_ABAJO);
  }
}

void reconnect() {
  while (!client.connected()) {
    String clientId = "ESP01_Garaje_" + String(ESP.getChipId(), HEX);
    
    if (client.connect(clientId.c_str(), FLESPI_TOKEN, "")) {
      client.subscribe(TOPIC_ARRIBA);
      client.subscribe(TOPIC_ABAJO);
    } else {
      delay(5000);
    }
  }
}

void setup() {
  Serial.begin(115200);
  delay(100);

  // Estado inactivo antes de definir el pin como salida
  digitalWrite(PIN_RELE_ARRIBA, RELE_OFF);
  digitalWrite(PIN_RELE_ABAJO, RELE_OFF);
  pinMode(PIN_RELE_ARRIBA, OUTPUT);
  pinMode(PIN_RELE_ABAJO, OUTPUT);

  setup_wifi();

  client.setServer(MQTT_SERVER, MQTT_PORT);
  client.setCallback(callback);
}

void setup_mqtt_connection() {
  if (!client.connected()) {
    Serial.println("reconenctando MQTT");
    reconnect();
    Serial.println("conectado MQTT");
  }
}

void loop() {
  setup_wifi();
  setup_mqtt_connection();

  client.loop();
}