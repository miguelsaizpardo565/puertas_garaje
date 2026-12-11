<?php
if (session_status() === PHP_SESSION_NONE) {
    session_start([
        'cookie_lifetime' => 86400, // Duración de la cookie (1 día en segundos)
        'cookie_httponly' => true,  // Evita acceso a la cookie mediante JavaScript
        'cookie_samesite' => 'Lax', // Protección contra ataques CSRF
    ]);
}

require_once 'check_login.php';

if ( esAutenticado() ) {
    header( 'Location: puertas_garaje.php' );
    exit();
}

?><!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Acceso Protegido</title>
  <style>
    * {
      box-sizing: border-box;
      margin: 0;
      padding: 0;
    }

    body {
      font-family: system-ui, -apple-system, sans-serif;
      background-color: #f1f5f9;
      display: flex;
      justify-content: center;
      align-items: center;
      min-height: 100vh;
    }

    .card {
      background: #ffffff;
      padding: 2.5rem;
      border-radius: 12px;
      box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1);
      width: 100%;
      max-width: 360px;
      text-align: center;
    }

    h2 {
      color: #0f172a;
      font-size: 1.5rem;
      margin-bottom: 0.5rem;
    }

    p {
      color: #64748b;
      font-size: 0.9rem;
      margin-bottom: 1.5rem;
    }

    .form-group {
      display: flex;
      flex-direction: column;
      gap: 1rem;
    }

    input[type="password"] {
      width: 100%;
      padding: 0.8rem 1rem;
      font-size: 1rem;
      border: 1px solid #cbd5e1;
      border-radius: 8px;
      outline: none;
      transition: border-color 0.2s, box-shadow 0.2s;
    }

    input[type="password"]:focus {
      border-color: #2563eb;
      box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.2);
    }

    button {
      padding: 0.8rem 1rem;
      font-size: 1rem;
      font-weight: 600;
      color: #ffffff;
      background-color: #2563eb;
      border: none;
      border-radius: 8px;
      cursor: pointer;
      transition: background-color 0.2s, transform 0.1s;
    }

    button:hover {
      background-color: #1d4ed8;
    }

    button:active {
      transform: scale(0.98);
    }

    .error-message {
      margin-top: 1rem;
      color: #ef4444;
      font-size: 0.85rem;
      display: none;
    }
  </style>
</head>
<body>

  <div class="card">
    <h2>Acceso</h2>
    <p>Introduce la clave para continuar</p>

    <form id="loginForm" action="index.php" method="POST">
      <div class="form-group">
        <input 
          type="password" 
          name="password" 
          id="password" 
          placeholder="Contraseña" 
          required 
          autofocus
        >
        <button type="submit">Entrar</button>
      </div>
    </form>

    <?php echo !esContrasenaEnviadaIncorrecta() ? '<div id="errorMessage" class="error-message">Contraseña incorrecta</div>':''; ?>
  </div>

</body>
</html>
