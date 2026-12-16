# Hoja de ruta del Asistente de Desplazamientos

Ideas acordadas con el equipo el 16 de diciembre de 2026. Las fases expresan un orden propuesto, no fechas de entrega.

## Primera entrega: cuentas y uso diario

- [x] Implementar inicio de sesión con Google, cierre de sesión y página de cuenta.
- [x] Separar trayectos, citas, avisos e historial por usuario.
- [x] Vincular Google Calendar a la cuenta y solicitar su autorización de forma opcional.
- [ ] Validar el recorrido real de autorización con el cliente de Google Cloud del equipo.
- [ ] Guardar favoritos y búsquedas recientes para repetir rutas con un clic.
- [ ] Guardar lugares habituales: casa, universidad y trabajo.
- [ ] Explicar las recomendaciones: puntualidad, duración y margen de transbordo.
- [ ] Corregir la selección de rutas para priorizar llegar a tiempo cuando exista hora objetivo.

## Segunda entrega: personalización y agenda

- [ ] Aplicar preferencias durante la búsqueda: máximo de caminata, máximo de transbordos, líneas u operadores excluidos y antelación deseada.
- [ ] Adaptar la preferencia de caminata a la lluvia.
- [ ] Crear citas recurrentes para clases y trabajo, con excepciones por vacaciones.
- [ ] Mostrar «Mi próximo desplazamiento»: próxima cita, salida, ruta, incidencias y alternativa en una pantalla.

## Tercera entrega: acompañamiento durante el viaje

- [ ] Implementar modo viaje paso a paso: etapa actual, próxima parada, tiempo restante y siguiente transbordo.
- [ ] Reunir las acciones «Empezar viaje», «Ya he subido», «He perdido el transporte» y «He llegado».
- [ ] Recalcular desde la ubicación actual, con permiso del usuario.
- [ ] Enviar notificaciones «Sal ahora» con margen hasta la parada; requiere infraestructura de envío y permisos del dispositivo.
- [ ] Permitir instalar la aplicación en el móvil y consultar el último itinerario sin conexión, mostrando su fecha de actualización.

## Cuarta entrega: aprendizaje y calidad de datos

- [ ] Comparar puntualidad de rutas usando los viajes reales y mostrando el tamaño de la muestra.
- [ ] Mejorar los márgenes personales con ese historial, sin presentar una estimación como garantía.
- [ ] Añadir un panel de vigencia de horarios, última actualización y datos faltantes por operador.
- [ ] Unificar reglas de los dos planificadores y reducir peticiones externas repetidas.

La accesibilidad física necesita fuentes específicas (ascensores, accesos, estaciones y vehículos). Una ruta con poca caminata no debe etiquetarse como accesible sin esos datos.
