<?php
require_once 'check_login.php';

if ( !esAutenticado() ) {
  header( 'Location: index.php');
  exit();
}
?><!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Control de Puertas de Garaje</title>
  <style>
    body {
      font-family: system-ui, -apple-system, sans-serif;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      min-height: 100vh;
      margin: 0;
      background-color: #f4f6f8;
    }
    .container {
      background: #ffffff;
      padding: 2rem;
      border-radius: 12px;
      box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1);
      text-align: center;
    }
    h1 {
      margin-top: 0;
      color: #1e293b;
    }
    .button-group {
      display: flex;
      gap: 1rem;
      margin-top: 1.5rem;
    }
    button {
      flex: 1;
      padding: 0.8rem 1.5rem;
      font-size: 1rem;
      font-weight: 600;
      border: none;
      border-radius: 8px;
      cursor: pointer;
      transition: background-color 0.2s, transform 0.1s;
    }
    button:active {
      transform: scale(0.98);
    }
    .btn-up {
      background-color: #22c55e;
      color: white;
    }
    .btn-up:hover {
      background-color: #16a34a;
    }
    .btn-down {
      background-color: #ef4444;
      color: white;
    }
    .btn-down:hover {
      background-color: #dc2626;
    }
    #status {
      margin-top: 1rem;
      font-size: 0.9rem;
      color: #64748b;
      min-height: 1.2em;
    }
  </style>
</head>
<body>

  <div class="container" style="position:relative">
    <form style="position: absolute; right: 1em; top: 1em" action="index.php" method="POST">
      <img src="salir.png" style="cursor:pointer" onclick="document.forms[0].submit();" alt="salir" title="salir" />
      <input type="hidden" name="salir" value="1" />
    </form>

    <h1>Puerta del Garaje</h1>
    
    <div class="button-group">
      <button class="btn-up" onclick="enviarAccion('arriba')">▲ Pulsar Arriba</button>
      <button class="btn-down" onclick="enviarAccion('abajo')">▼ Pulsar Abajo</button>
    </div>

    <div id="status"></div>
  </div>

  <script>
    const BASE_URL = 'puertas_garaje_funciones.php';

    // Equivalente moderno a $.get() de jQuery
    function enviarAccion(comando) {
      const statusDiv = document.getElementById('status');
      statusDiv.textContent = 'Enviando petición...';

      fetch(`${BASE_URL}?${comando}`)
        .then(response => {
          if (!response.ok) {
            throw new Error(`Error en la petición: ${response.status}`);
          }
          return response.text(); // o response.json() si el PHP devuelve JSON
        })
        .then(data => {
          
          statusDiv.textContent = `Respuesta: ${data || 'Petición enviada correctamente'}`;
        })
        .catch(error => {
          console.error('Error:', error);
          statusDiv.textContent = 'Error al comunicar con la puerta.';
        });
    }
  </script>

</body>
</html>