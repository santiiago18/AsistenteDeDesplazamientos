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

La aplicación descarga al iniciar las redes que falten y revisa las copias cada seis horas. Si un fichero tiene más de un día, intenta actualizarlo conservando la copia anterior ante fallos. **Líneas** muestra el catálogo de los GTFS de autobuses interurbanos, EMT, autobuses urbanos municipales, Metro, Metro Ligero y Cercanías. Puedes consultar cada proveedor y solicitar una descarga manual en **Datos de transporte**. Los ZIP se guardan en `datos/gtfs`.

Si un operador publica frecuencias, el plan indica que la hora es orientativa. Si no hay datos para una fecha, indica qué red carece de horarios en esa consulta. Las incidencias disponibles de Cercanías se consultan en Renfe, y la pantalla de transporte enlaza a los avisos del CRTM.

En **Agenda** crea una cita con un trayecto guardado y su fecha y hora de llegada. Al abrir la cita se calcula el plan para esa fecha. A las 20:00, con la aplicación en marcha, se revisan las citas del día siguiente.

## Rutas combinadas

Cada alternativa muestra un nivel orientativo de riesgo según el pronóstico horario de lluvia, la referencia de tráfico por carretera de TomTom (si se configura `TOMTOM_API_KEY`), la certeza del horario publicado, los transbordos y las actualizaciones disponibles de Cercanías. El nivel no es una probabilidad estadística de llegar tarde. Las incidencias en directo integradas se limitan a Cercanías Renfe; Metro y autobuses usan horarios publicados.

En **Buscar ruta** escribe un lugar, una localidad o una dirección y elige una sugerencia. Puedes pulsar **Salir ahora** o indicar una hora objetivo. El buscador selecciona las paradas cercanas, consulta los calendarios de todas las redes cargadas y reserva un margen en los transbordos. Los tiempos a pie se estiman por distancia entre puntos. Los trayectos guardados y las citas rellenan los datos al pulsar **Buscar otras combinaciones**.

Las búsquedas geográficas usan CartoCiudad (IGN) y referencias locales. La UAX de Villanueva está referenciada por su [campus oficial](https://www.uax.com/campus-y-residencias/campus-villanueva-de-la-canada) y el centro de Sevilla la Nueva por [PARES](https://pares.cultura.gob.es/ParesBusquedas20/catalogo/autoridad/75055/imprimir).

En las consultas próximas a la hora del viaje la página se actualiza cada minuto y aplica los cambios de Renfe que coincidan con un viaje del GTFS. **Ya estoy en este vehículo** fija la parada de bajada prevista y calcula el resto desde allí. Si la actualización invalida un enlace, vuelve a buscarlo. Para los operadores sin tiempos en directo se usan sus horarios o frecuencias publicadas. El buscador compara alternativas de hasta cuatro vehículos y permite ordenarlas por duración, transbordos o distancia a pie. El mapa muestra el trazado esquemático entre las paradas de cada alternativa.

El GTFS de Metro incluye frecuencias orientativas, pero su calendario publicado puede caducar antes de que se publique una nueva versión. Para fechas posteriores, el planificador aplica el patrón semanal de esas frecuencias y muestra un aviso; comprueba los avisos oficiales, especialmente en festivos y durante obras.

## Conectar Google Calendar

1. En [Google Cloud Console](https://console.cloud.google.com/) crea o selecciona un proyecto del equipo y habilita **Google Calendar API**.
2. Configura la pantalla de consentimiento para vuestra prueba. Si usas un proyecto externo en pruebas, añade las cuentas de los tres miembros como usuarios de prueba.
3. Crea un cliente OAuth del tipo **Aplicación web**. En **URI de redireccionamiento autorizados**, registra `http://127.0.0.1:8080/agenda/google/callback`.
4. En la configuración de ejecución de IntelliJ añade `GOOGLE_CALENDAR_CLIENT_ID` y `GOOGLE_CALENDAR_CLIENT_SECRET` como variables de entorno. Si usas otro host o puerto, registra esa misma URI en Google y define también `GOOGLE_CALENDAR_REDIRECT_URI`. Abre la aplicación con el mismo host del callback.
5. Abre **Agenda → Google Calendar → Conectar Google Calendar** y autoriza la lectura del calendario principal y la creación de eventos. El permiso permite crear recordatorios de salida desde los resultados de rutas.

La aplicación consulta los próximos 14 días cada 15 minutos mientras está en marcha. Usa la ubicación de los eventos con hora para preparar el próximo viaje. Cuando el lugar es ambiguo, se puede seleccionar el destino en el buscador. En **Buscar ruta**, cada alternativa permite crear en el calendario principal un evento desde la salida hasta la llegada, con un aviso emergente 10 minutos antes. Los vínculos del navegador, credenciales de sincronización y datos del calendario se gestionan localmente con la base de datos. El secreto de cliente se configura fuera de Git. Las cuentas conectadas antes del permiso de escritura deben volver a autorizar Google Calendar.

Al arrancar con una base existente, Hibernate añade las tablas y columnas del planificador y de la agenda. El mapa utiliza Leaflet y teselas de OpenStreetMap sin clave de API, con selector entre el mapa de calles y el estilo Humanitario. Las líneas de Metro se dibujan con sus colores identificativos.
