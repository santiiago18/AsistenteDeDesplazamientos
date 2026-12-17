# Asistente de Desplazamientos

Aplicación de Spring Boot para guardar trayectos habituales, ordenar sus tramos de transporte y calcular una hora recomendada de salida. Cada análisis queda registrado en el historial del trayecto.

## Arranque en IntelliJ

1. Arranca MySQL desde XAMPP y abre `pom.xml` como proyecto Maven en IntelliJ. Usa Java 17 o superior.
2. Ejecuta `MovilidadApplication`. La conexión local predeterminada usa el puerto 3306 y el usuario `root`. Si tu instalación tiene otras credenciales, define `DB_USUARIO`, `DB_CONTRASENA` y, si cambia el servidor o el puerto, `DB_URL`.
3. Configura el acceso con Google siguiendo el apartado siguiente y abre [http://127.0.0.1:8080](http://127.0.0.1:8080). Sin credenciales, la página de login informa de que falta configuración y el resto de la aplicación permanece protegido. Al arrancar con la tabla de usuarios vacía se carga el ejemplo Moncloa → UAX; este perfil de demostración no se asigna automáticamente a ninguna cuenta de Google.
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

El análisis se lanza desde el panel. El enlace iCalendar se guarda en el perfil y las contraseñas se guardan como hashes PBKDF2 con sal. La gestión de usuarios y la modificación del catálogo común requieren el rol de administrador. El acceso a los trayectos, citas, avisos e historial se limita a su propietario.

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

## Iniciar sesión con Google y conectar Calendar

El login usa OpenID Connect mediante Spring Security. Solo solicita identidad, nombre y correo verificado. Calendar se autoriza después, de forma opcional, con la misma cuenta. Las contraseñas de Google nunca se reciben ni se almacenan.

1. En [Google Cloud Console](https://console.cloud.google.com/) crea o selecciona el proyecto del equipo, habilita **Google Calendar API** y configura la pantalla de consentimiento. Si la aplicación está en pruebas, añade las cuentas del equipo como usuarios de prueba.
2. Crea un cliente OAuth del tipo **Aplicación web**. Registra estas dos URI de redireccionamiento autorizadas exactamente:
   - `http://127.0.0.1:8080/login/oauth2/code/google` (inicio de sesión).
   - `http://127.0.0.1:8080/agenda/google/callback` (permiso opcional de Calendar).
3. En las variables de entorno de IntelliJ configura `GOOGLE_CALENDAR_CLIENT_ID` y `GOOGLE_CALENDAR_CLIENT_SECRET`. Se utiliza el mismo cliente para ambos flujos. No guardes el secreto en Git.
4. Abre la app con **127.0.0.1**, pulsa **Continuar con Google** y selecciona tu cuenta. En el primer acceso se crea tu perfil privado. Después aparecerá la pantalla de Calendar: puedes conectarlo o seguir directamente a **Buscar ruta**.
5. Al conectar Calendar, elige la misma cuenta que en el login. La app verifica su identificador antes de guardar las credenciales. Se autoriza la lectura de eventos y la creación de recordatorios en el calendario principal.

Si cambias el host o puerto, registra ambas URI nuevas en Google y define `GOOGLE_LOGIN_REDIRECT_URI` y `GOOGLE_CALENDAR_REDIRECT_URI` con los mismos valores. En despliegues públicos utiliza HTTPS y `SERVER_SERVLET_SESSION_COOKIE_SECURE=true`.

La sesión caduca tras 30 minutos de inactividad. **Cerrar sesión** invalida la sesión local; no cierra tu cuenta en Google. **Desconectar** en Calendar elimina el vínculo local y detiene su sincronización; puedes retirar también el permiso desde tu cuenta de Google. Cerrar sesión mantiene el vínculo de Calendar para el próximo acceso.

### Administración y datos anteriores

- Cada usuario ve únicamente sus datos, también cuando se accede directamente a una URL con un identificador. Los formularios tienen protección CSRF.
- Para habilitar administración, configura `APP_ADMIN_GOOGLE_SUBS` con los identificadores Google autorizados, separados por comas. Tras un primer login, el responsable de la base puede consultarlos mediante `SELECT id, email, google_sub FROM usuario`. Reinicia y vuelve a iniciar sesión para aplicar el rol. No hay administradores por defecto.
- Las cuentas locales anteriores y el perfil de demostración se conservan. No se vinculan por coincidencia de correo, porque permitiría apropiarse de datos. Si existe ese conflicto, el login informa de que el administrador debe revisar la vinculación. Una migración de datos antiguos requiere verificar al propietario antes de asignar su `google_sub`.
- Hibernate añade `usuario.google_sub` y `vinculo_google_calendar.usuario_id`, ambos únicos cuando tienen valor. El SQL incluido refleja el esquema para instalaciones nuevas. Los vínculos antiguos sin propietario no se consultan ni sincronizan: cada persona debe volver a conectar Calendar desde su sesión.
- Los permisos de administración permiten gestionar usuarios y catálogo, pero no omiten los controles de propietario de los trayectos y agendas.

La aplicación consulta los próximos 14 días de Calendar cada 15 minutos mientras está en marcha. Usa la ubicación de los eventos para preparar el próximo viaje. Cuando el lugar es ambiguo, se puede seleccionar el destino en el buscador. En **Buscar ruta**, cada alternativa permite crear un evento desde la salida hasta la llegada, con un aviso emergente 10 minutos antes. Los tokens y los datos del calendario se guardan cifrados en la base de datos, asociados al usuario; una cookie antigua no concede acceso a ellos.

### Verificación

Con Java 17 y Maven, ejecuta `mvn test`. Las pruebas usan H2 en memoria, identidades OIDC simuladas y respuestas de Google simuladas; no necesitan MySQL, credenciales reales ni modifican un calendario. Comprueban aislamiento entre cuentas, formularios CSRF, permisos administrativos, callbacks inválidos, registro por `sub` y vinculación de Calendar. La aceptación real de Google requiere las credenciales y URI anteriores y una autorización interactiva del usuario.

Referencias: [OpenID Connect de Google](https://developers.google.com/identity/openid-connect/openid-connect) y [OAuth2 Login de Spring Security](https://docs.spring.io/spring-security/reference/servlet/oauth2/login/core.html).

Las funcionalidades acordadas y pendientes se conservan en [ROADMAP.md](ROADMAP.md).

Al arrancar con una base existente, Hibernate añade las tablas y columnas del planificador y de la agenda. El mapa utiliza Leaflet y teselas de OpenStreetMap sin clave de API, con selector entre el mapa de calles y el estilo Humanitario. Las líneas de Metro se dibujan con sus colores identificativos.

## Laboratorio de movilidad

En **Laboratorio de movilidad** (/laboratorio) se pueden explorar las ideas adicionales del equipo: escenarios de puntualidad, lluvia y retrasos; diario, gastos, CO2, favoritos, accesibilidad, encuentros y demostracion guiada. Los calculos de demostracion estan identificados como simulados. Consulta [alcance y API](docs/LABORATORIO.md) para distinguir funciones operativas y simuladas. El buscador GTFS existente continua en **Buscar ruta**.

La portada **Hoy** (/hoy) combina un resumen de hasta tres citas de la agenda local del día con el buscador de rutas completo. Inicio y acceso con Google llevan a esta portada. Los eventos de Google sin incorporar a la agenda local siguen disponibles desde Calendar.
