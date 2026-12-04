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
