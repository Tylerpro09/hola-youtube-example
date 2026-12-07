# Rayo Browser Android
Navegador Android nativo con WebView, barra de URL/búsqueda, pestañas, historial, descargas, caché y bloqueo básico de rastreadores. Android 10+.
El proyecto se ha creado en la rama rayo-browser-apk-20261026 de manera aislada del código principal.
Compilar con GitHub Actions: .github/workflows/rayo-browser-apk.yml.
Render fallback: crear Static Site sobre esta rama, Build Command: bash render-build.sh, Publish Directory: dist.
Este build es una primera versión funcional. No se ha demostrado que sea el navegador más rápido del mundo.

## Privacy 0.2
Permite navegación HTTP y HTTPS; no fuerza HTTPS ni bloquea páginas HTTP.
El motor WebView conserva MIXED_CONTENT_NEVER_ALLOW para no mezclar recursos HTTP dentro de páginas HTTPS.
Inicio local en blanco (sin conexión automática al buscador), cookies de terceros desactivadas, rechazo de permisos de cámara/micrófono/ubicación, bloqueo básico de rastreadores y limpieza manual de datos.
Sin telemetría propia agregada por Rayo. No hay garantía de anonimato: WebView, Android y los sitios siguen pudiendo comunicarse y recopilar datos.

## Seguridad 0.3
- HTTP y HTTPS permitidos (no forzar HTTPS). HTTP muestra una advertencia, pero no se bloquea.
- Android WebView Safe Browsing habilitado: amenaza detectada = volver a lugar seguro, sin continuar.
- Certificados HTTPS inválidos: conexión cancelada sin botón para ignorar el error.
- Acceso a archivos locales y contenido Android deshabilitado; sin puente JavaScript nativo.
- Enlaces para abrir llamadas y correo piden confirmación; esquemas desconocidos se rechazan.
- Descargas HTTP/HTTPS piden confirmación, muestran el servidor, marcan ejecutables y conexiones HTTP. No incluye antivirus propio.
- Permisos sensibles de sitios denegados; cookies de terceros deshabilitadas y popups JavaScript restringidos.
- WebView debugging desactivado; build Android debug con debuggable=false (todavía firmado para desarrollo).
- Sin telemetría agregada por Rayo. Actualizar Android System WebView sigue siendo indispensable para los parches del motor.
- Compatible con Android 10+. Prueba funcional en un dispositivo real todavía pendiente.
