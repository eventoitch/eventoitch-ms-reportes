# Verificación de la entrega

Compilación Maven `package` correcta con JDK 21 y Spring Boot 4.1.2.

Nueve pruebas de integración HTTP con Tomcat embebido y base H2 en modo MySQL: cero fallos, cero errores.

- Generación global: inscritos, usuarios únicos, asistentes, ausencias, pendientes, porcentaje y detalle.
- Filtros de evento y fechas; exclusión de eventos/inscripciones inactivos y división entre cero.
- Rechazo de duplicados y referencias inválidas, campos obligatorios, parámetros y fechas incorrectos; las solicitudes inválidas no guardan reportes.
- Catálogo con nombres libres, actualización, duplicados y reactivación del mismo ID.
- Baja lógica, bloqueo de catálogo con reportes activos, preservación de fecha/resumen y reactivación condicionada al tipo activo.

Colección Postman: 34 solicitudes. JSON de cuerpos y sintaxis de scripts validados con Node. Las peticiones HTTP se comprobaron mediante JUnit; no se ejecutó el programa Postman del usuario.

No se conectó a tu MySQL ni a tus microservicios. La compatibilidad de la instalación local y la integración con sus API se comprobarán contigo. Datos de ejemplo ficticios y claramente identificados. La generación actual calcula sobre los datos proporcionados por solicitud.

Ampliación PDF/gráficas: filtros true/false y rango incluyente, contenido y cabeceras HTTP del PDF, descarga adjunta, imágenes PNG válidas, rechazo de página inexistente, bloqueo de exportación de bajas, generación directa 201 con ID y Location, exportación de reportes antiguos y paginación con 18 eventos/95 participantes. Se comprobaron PDFs vacíos y extensos.

Los PDF generados con la aplicación se renderizaron con Poppler para revisar tablas, gráficas, acentos y saltos de página. Las fuentes DejaVu se incluyen e incrustan en el documento.
