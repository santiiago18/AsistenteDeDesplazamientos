# Asistente de Desplazamientos

Aplicación de Spring Boot para guardar trayectos habituales, ordenar sus tramos de transporte y calcular una hora recomendada de salida. Cada análisis queda registrado en el historial del trayecto.

## Arranque en IntelliJ

1. Arranca MySQL desde XAMPP y abre `pom.xml` como proyecto Maven en IntelliJ. Usa Java 17 o superior.
2. Ejecuta `MovilidadApplication`. La conexión local predeterminada usa el puerto 3306 y el usuario `root`. Si tu instalación tiene otras credenciales, define `DB_USUARIO`, `DB_CONTRASENA` y, si cambia el servidor o el puerto, `DB_URL`.
3. Abre [http://localhost:8080](http://localhost:8080). Al arrancar con la tabla de usuarios vacía, se carga el trayecto Moncloa → UAX y el catálogo inicial.
4. Si tienes una clave de TomTom, añade `TOMTOM_API_KEY` en las variables de entorno de la configuración de ejecución de IntelliJ. El clima y los festivos se consultan sin clave.

La aplicación crea `movilidad_db` y sus tablas en el primer arranque si el usuario de MySQL tiene permiso. También puedes importar `sql/crear_base_de_datos.sql` desde phpMyAdmin.

## Estructura

| Paquete | Responsabilidad |
| --- | --- |
| `controller` | Rutas, formularios y vistas Thymeleaf |
| `service` | Validación, gestión de trayectos y cálculo de alertas |
| `repository` | Persistencia JPA y peticiones HTTP con `RestClient` |
| `model` | Entidades y relaciones de la base de datos |
| `dto` | Datos de formularios, del panel y de las respuestas externas |

El tiempo de TomTom que aparece en el historial corresponde a una estimación por carretera. El cálculo de salida usa la duración habitual del trayecto, el retraso disponible, los transbordos y un margen de cinco minutos cuando la precipitación supera 0,5 mm. Si falla una API, el análisis indica los datos que faltan.

El análisis se lanza desde el panel. El enlace iCalendar se guarda en el perfil y las contraseñas se guardan como hashes PBKDF2 con sal. La gestión de usuarios se ofrece como función administrativa local.

## Planificador de salida

1. En **Mis trayectos**, abre **Planificar salida**. Usa **Añadir alternativa** para crear otra ruta con el mismo usuario y puntos cercanos. La comparación usa la hora de llegada del trayecto habitual.
2. Desde **Editar paradas del trayecto**, indica las coordenadas de origen y destino, y también las de embarque de cada tramo si hay transbordos. El planificador busca las paradas publicadas cercanas y comprueba la línea, el sentido y el calendario.
3. Usa **Hora de salida simulada** y **Retraso simulado** para comprobar cómo reacciona el plan B. La simulación se limita a esa consulta.
4. Pulsa **He salido** y **He llegado** para registrar la duración del viaje. Con tres viajes comparables de los últimos 60 días, el planificador puede ajustar el margen con la mediana. Con cinco, muestra el percentil 80 y lo usa para el margen de fiabilidad.
5. Activa los días de interés en **Avisos en la aplicación**. Spring Boot revisa los trayectos configurados cada 15 minutos mientras está en marcha. Los avisos aparecen en **Mis trayectos**.

En **Datos de transporte** descarga o actualiza los ZIP oficiales de Interurbanos, EMT, Metro, Metro Ligero y Cercanías. Se guardan en `datos/gtfs` y cada equipo puede descargarlos desde la aplicación. Cuando solo hay frecuencias publicadas, el plan muestra un embarque orientativo. Si falta cobertura para esa fecha, informa en el itinerario. Las incidencias disponibles de Cercanías se consultan en Renfe, y la pantalla de transporte enlaza a los avisos del CRTM.

En **Agenda** crea una cita con un trayecto guardado y su fecha y hora de llegada. Al abrir la cita se calcula el plan para esa fecha. A las 20:00, con la aplicación en marcha, se revisan las citas del día siguiente.

## Rutas combinadas

En **Buscar ruta** selecciona el origen y el destino por nombre de parada o desde el mapa, e indica cuándo quieres llegar. Los trayectos guardados y las citas rellenan esos datos al pulsar **Buscar otras combinaciones**. El buscador prueba hasta cuatro vehículos, utiliza los calendarios de cada red y reserva un margen en los transbordos. Los tiempos a pie se estiman por distancia entre puntos.

En las consultas próximas a la hora del viaje la página se actualiza cada minuto y aplica los cambios de Renfe que coincidan con un viaje del GTFS. **Ya estoy en este vehículo** fija la parada de bajada prevista y calcula el resto desde allí. Si la actualización invalida un enlace, vuelve a buscarlo. Para los operadores sin tiempos en directo se usan sus horarios o frecuencias publicadas.

Al arrancar con una base existente, Hibernate añade las tablas y columnas del planificador y de la agenda. El mapa utiliza Leaflet y OpenStreetMap y puede mostrar un esquema local si la cartografía no carga.
