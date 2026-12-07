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
