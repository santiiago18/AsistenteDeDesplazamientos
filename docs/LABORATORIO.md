# Laboratorio de movilidad

Entrada: /laboratorio. La portada /hoy muestra las citas de hoy y el buscador de rutas. Conserva el planificador real en /rutas y los planes privados en /trayectos/{id}/plan.

## Alcance implementado

- Puntualidad, voy tarde, lluvia, ahorro y sostenibilidad: comparación interactiva de escenarios ficticios con tiempos introducidos. No consulta tarifas ni disponibilidad de taxis o bicicletas.
- Costes: registro real manual de abonos, billetes y gastos; totales semanales y mensuales. CO₂: calculadora con factores editables de ejemplo, no inventa ahorro histórico.
- Diario: calendario de registros, puntualidad, valoraciones, saturación, racha y comparación exploratoria lluvia/seco. No atribuye causalidad ni tiempos ahorrados no medidos.
- Favoritos: trayectos propios guardados con enlace directo al planificador real.
- Simulador: retrasos, cancelación, lluvia, pérdida de enlace y cambio de destino ejemplificado. Demostración guiada en cinco pasos y explicación antes/después.
- Accesibilidad: preferencias persistidas; contraste, texto y vista sencilla operativos. Infraestructura física no verificada, no se promete accesibilidad.
- Social: copia de mensajes simulados y coordinación de encuentro/recogida por duraciones manuales. No envío automático ni optimización geográfica.
- PWA: manifiesto, icono, instalación según navegador; fallback offline y copia de resumen con consentimiento. No se cachean páginas privadas ni tokens. Notificaciones locales de prueba con página abierta, no push.
- Arquitectura: API privada persistida, caché de escenarios por sesión y bitácora de eventos de laboratorio. No es un bus distribuido; las cachés y monitorización de todas las APIs siguen pendientes de integración real.
- Privacidad: exportar laboratorio, borrar su diario, desconectar Calendar desde su pantalla, borrar cuenta completa con confirmación. El borrado de cuenta elimina relaciones JPA y vínculo local, no revoca permisos en Google ni borra eventos ya creados allí.

## API interna (sesión Google y CSRF en escrituras)

GET /api/personal: estado del laboratorio de la cuenta actual.
POST /api/personal: sustituye el estado JSON (objeto, máximo 150000 caracteres). Un único editor por cuenta; última escritura prevalece.
GET /api/personal/trayectos: resumen de trayectos del propietario, sin identidades ajenas.
POST /api/personal/eliminar: {"confirmacion":"ELIMINAR"}; borra cuenta y cierra sesión.

Los módulos nuevos son un prototipo, no deben confundirse con mediciones GTFS o de APIs reales. La navegación del menú mantiene el acceso al catálogo y datos de transporte originales. No se ha modificado la configuración de Google ya operativa.

GET /api/personal/proximo-viaje y /ruta-recomendada devuelven el último escenario guardado, marcado simulado, no una próxima cita real. /historial, /preferencias e /incidencias exponen diario, preferencias y bitácora del laboratorio respectivamente. Ausencia de datos produce null.

GET /api/personal/sistema: disponibilidad, fecha de modificación y tamaño de los archivos GTFS locales. No certifica vigencia del horario ni disponibilidad de proveedores externos.
