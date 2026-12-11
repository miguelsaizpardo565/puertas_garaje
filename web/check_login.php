<?php
if (session_status() === PHP_SESSION_NONE) {
    session_start([
        'cookie_lifetime' => 86400, // Duración de la cookie (1 día en segundos)
        'cookie_httponly' => true,  // Evita acceso a la cookie mediante JavaScript
        'cookie_samesite' => 'Lax', // Protección contra ataques CSRF
    ]);
}

function esAutenticado(): bool {
    if ( isset( $_POST['salir'] ) ) {
        unset( $_SESSION['autenticado'] );
    }

    $esAutenticado = isset( $_SESSION['autenticado']);

    if ( !$esAutenticado && esContrasenaCorrecta() ) {
        $_SESSION['autenticado'] = true;
        $esAutenticado = true;
    }

    return $esAutenticado;
}

function esContrasenaEnviadaIncorrecta() {
    return isset( $_POST['password'] ) && !esContrasenaCorrecta();
}

function esContrasenaCorrecta(): bool {
    $claveCorrecta = "ositomimoso"; 
    return isset($_POST['password']) && $_POST['password'] === $claveCorrecta;
}