<?php
if (session_status() === PHP_SESSION_NONE) {
    session_start([
        'cookie_lifetime' => 86400, // Duración de la cookie (1 día en segundos)
        'cookie_httponly' => true,  // Evita acceso a la cookie mediante JavaScript
        'cookie_samesite' => 'Lax', // Protección contra ataques CSRF
    ]);
}

require_once 'check_login.php';

init();

function init() {
    if ( esAutenticado() ) {
        $resultado = '';
        $esArriba = filter_has_var(INPUT_GET, 'arriba');
        $esAbajo = filter_has_var(INPUT_GET, 'abajo');
        if ( $esArriba || $esAbajo ) {
            if ( !esperar( $esArriba ) ) {
                $_SESSION[ getLugar( $esArriba ) ] = getTimestamp();
                $httpCode = abrirPuerta( $esArriba );
                $resultado = $httpCode === 200 ? "Abriendo puerta " . ($esArriba ? "arriba":"abajo") : "ERROR en la comunicación";
            } else {
                $resultado = 'Pulsación doble demasiado rápida';
            }
        }
        echo $resultado;
    } else {
        http_response_code(404);
        echo "Página no encontrada";
        exit();
    }
}

function getLugar( $esArriba ) {
    return $esArriba ? 'arriba':'abajo';
}

// entero en segundos
function getTimestamp() {
    return (int) round(microtime(true));
}

// hay que esperar si no han pasado 3 segundos desde la llamada anterior
function esperar( $esArriba ) {
    $SEGUNDOS_ESPERA = 3;
    return isset( $_SESSION[ getLugar( $esArriba ) ] ) && getTimestamp() < $_SESSION[ getLugar( $esArriba ) ] + 3;
}


function abrirPuerta( bool $esArriba ): int {
    // 1. Configuración de Flespi
    $flespiToken = "zAlVCmj4ZTHaTxkuqpPqcJPl4Oc7Hy7J6UQlxahtwnyBOxZg5L0w31nXbpo1rBC2"; 
    $topicArriba = "puerta_garaje/arriba/comando";
    $topicAbajo = "puerta_garaje/abajo/comando";

    $topic = $esArriba ? $topicArriba : $topicAbajo;

    // 2. Obtener fecha y hora actual
    date_default_timezone_set('Europe/Madrid');
    $payload = date("Y-m-d H:i:s");

    // 3. Estructura de la petición para la API REST de Flespi
    // Se elimina "qos" ya que la API REST de Flespi no lo acepta en el objeto del mensaje
    $data = array(
        array(
            "topic"   => $topic,
            "payload" => $payload
        )
    );

    // 4. Configurar la llamada cURL mediante HTTPS
    $ch = curl_init("https://flespi.io/mqtt/messages");

    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    curl_setopt($ch, CURLOPT_POST, true);
    curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($data));
    curl_setopt($ch, CURLOPT_HTTPHEADER, array(
        "Authorization: FlespiToken " . $flespiToken, // <- Se añade 'FlespiToken ' antes de la clave
        "Content-Type: application/json"
    ));

    // 5. Ejecutar y comprobar respuesta
    $response = curl_exec($ch);
    $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);

    /*
    if (curl_errno($ch)) {
        echo "Error en cURL: " . curl_error($ch);
    } else {
        if ($httpCode === 200) {
            echo "Publicado correctamente en flespi.<br>";
            echo "Respuesta del servidor: " . $response;
        } else {
            echo "Error al publicar (HTTP Code $httpCode):<br>";
            echo $response;
        }
    }
    */

    curl_close($ch);

    return $httpCode;
}