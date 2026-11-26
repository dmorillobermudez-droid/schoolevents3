-- ============================================================
-- SchoolEvents · datos de prueba (idempotentes: ON CONFLICT DO NOTHING)
-- Las fechas son relativas al PRIMER arranque. Para reiniciar: docker compose down -v
-- Contraseñas:  admin -> Admin1234!   organizadores -> Organizador1234!   estudiantes -> Estudiante1234!
-- ============================================================

INSERT INTO cursos (id, nombre) VALUES
 (1,'1º ESO'),(2,'2º ESO'),(3,'3º ESO'),(4,'4º ESO'),(5,'1º Bachillerato'),(6,'2º Bachillerato')
ON CONFLICT DO NOTHING;

INSERT INTO categorias (id, nombre, icono, color) VALUES
 (1,'Ciencia','flask-conical','#3B82F6'),
 (2,'Cultura','palette','#A855F7'),
 (3,'Deporte','trophy','#22C55E'),
 (4,'Académico','graduation-cap','#F59E0B'),
 (5,'Solidario','heart-handshake','#EF4444'),
 (6,'Ocio','party-popper','#EC4899')
ON CONFLICT DO NOTHING;

INSERT INTO lugares (id, nombre, aforo) VALUES
 (1,'Salón de actos',200),(2,'Gimnasio',150),(3,'Biblioteca',40),(4,'Patio',300),(5,'Laboratorio de ciencias',30)
ON CONFLICT DO NOTHING;

-- Usuarios: 1 admin · 2-3 organizadores · 4-14 estudiantes (BCrypt generado con pgcrypto)
INSERT INTO usuarios (id, nombre, apellidos, username, email, password, rol, curso_id) VALUES
 (1,'Dirección','Centro','admin','admin@schoolevents.es', crypt('Admin1234!', gen_salt('bf',10)),'ADMIN',NULL),
 (2,'Lucía','Fernández Ruiz','lucia','lucia@schoolevents.es', crypt('Organizador1234!', gen_salt('bf',10)),'ORGANIZADOR',NULL),
 (3,'Marcos','Soler Vidal','profe.marcos','marcos@schoolevents.es', crypt('Organizador1234!', gen_salt('bf',10)),'ORGANIZADOR',NULL),
 (4,'Ana','García López','ana.garcia','ana@alumnos.es', crypt('Estudiante1234!', gen_salt('bf',10)),'ESTUDIANTE',6),
 (5,'Pablo','Martín Gil','pablo.martin','pablo@alumnos.es', crypt('Estudiante1234!', gen_salt('bf',10)),'ESTUDIANTE',6),
 (6,'Sara','Navarro Díaz','sara.navarro','sara@alumnos.es', crypt('Estudiante1234!', gen_salt('bf',10)),'ESTUDIANTE',6),
 (7,'Diego','Ortiz Prieto','diego.ortiz','diego@alumnos.es', crypt('Estudiante1234!', gen_salt('bf',10)),'ESTUDIANTE',6),
 (8,'Marta','Romero Cano','marta.romero','marta@alumnos.es', crypt('Estudiante1234!', gen_salt('bf',10)),'ESTUDIANTE',6),
 (9,'Hugo','Santos Mora','hugo.santos','hugo@alumnos.es', crypt('Estudiante1234!', gen_salt('bf',10)),'ESTUDIANTE',5),
 (10,'Elena','Vega Ramos','elena.vega','elena@alumnos.es', crypt('Estudiante1234!', gen_salt('bf',10)),'ESTUDIANTE',5),
 (11,'Iván','Castro Rey','ivan.castro','ivan@alumnos.es', crypt('Estudiante1234!', gen_salt('bf',10)),'ESTUDIANTE',4),
 (12,'Noa','Delgado Pino','noa.delgado','noa@alumnos.es', crypt('Estudiante1234!', gen_salt('bf',10)),'ESTUDIANTE',4),
 (13,'Leo','Iglesias Peña','leo.iglesias','leo@alumnos.es', crypt('Estudiante1234!', gen_salt('bf',10)),'ESTUDIANTE',3),
 (14,'Carla','Molina Sanz','carla.molina','carla@alumnos.es', crypt('Estudiante1234!', gen_salt('bf',10)),'ESTUDIANTE',1)
ON CONFLICT DO NOTHING;

INSERT INTO eventos (id, titulo, descripcion, requisitos, fecha_inicio, fecha_fin, fecha_limite_inscripcion, aforo, estado, categoria_id, lugar_id, organizador_id) VALUES
 -- 1: empieza dentro de ~23 h -> recordatorio de 24 h
 (1,'Feria de Ciencias','Exposición de proyectos científicos de todo el centro.','Traer bata de laboratorio',
    date_trunc('hour',NOW()) + INTERVAL '23 hours', date_trunc('hour',NOW()) + INTERVAL '26 hours', NULL, 120,'PUBLICADO',1,1,2),
 -- 2: empieza dentro de ~50 min -> recordatorio de 1 h
 (2,'Torneo de fútbol sala','Torneo interclases de fútbol sala.','Equipación deportiva y autorización firmada',
    NOW() + INTERVAL '50 minutes', NOW() + INTERVAL '3 hours', NULL, 12,'PUBLICADO',3,2,3),
 -- 3: aforo 3 completo con lista de espera, solo 2º Bachillerato
 (3,'Charla de orientación universitaria','Orientación sobre grados y notas de corte.','Ninguno',
    date_trunc('day',NOW()) + INTERVAL '3 days 10 hours', date_trunc('day',NOW()) + INTERVAL '3 days 11 hours 30 minutes', NULL, 3,'PUBLICADO',4,3,2),
 -- 4: fecha límite de inscripción ya pasada
 (4,'Semana cultural: noche de teatro','Obras de teatro del alumnado.','Ninguno',
    date_trunc('day',NOW()) + INTERVAL '5 days 18 hours', date_trunc('day',NOW()) + INTERVAL '5 days 21 hours', NOW() - INTERVAL '1 day', 100,'PUBLICADO',2,1,2),
 -- 5: cancelado, con inscritos
 (5,'Taller de robótica','Introducción a la robótica con Arduino.','Portátil propio',
    date_trunc('day',NOW()) + INTERVAL '4 days 16 hours', date_trunc('day',NOW()) + INTERVAL '4 days 18 hours', NULL, 20,'CANCELADO',1,5,3),
 -- 6: borrador (no visible para estudiantes)
 (6,'Festival de música','Conciertos de las bandas del instituto.','Ninguno',
    date_trunc('day',NOW()) + INTERVAL '10 days 19 hours', date_trunc('day',NOW()) + INTERVAL '10 days 22 hours', NULL, 180,'BORRADOR',2,1,2),
 -- 7 y 8: finalizados con resultados publicados
 (7,'Olimpiada de matemáticas','Competición individual de problemas.','Calculadora no programable',
    date_trunc('day',NOW()) - INTERVAL '10 days' + INTERVAL '10 hours', date_trunc('day',NOW()) - INTERVAL '10 days' + INTERVAL '13 hours', NULL, 30,'FINALIZADO',4,3,2),
 (8,'Jornada solidaria','Recogida de alimentos y juegos para la comunidad.','Ropa cómoda',
    date_trunc('day',NOW()) - INTERVAL '20 days' + INTERVAL '9 hours', date_trunc('day',NOW()) - INTERVAL '20 days' + INTERVAL '14 hours', NULL, NULL,'FINALIZADO',5,4,3),
 -- 9: PUBLICADO pero ya terminado -> la tarea programada lo pasará a FINALIZADO
 (9,'Torneo de baloncesto','Final del torneo de baloncesto.','Equipación deportiva',
    NOW() - INTERVAL '5 hours', NOW() - INTERVAL '2 hours', NULL, 40,'PUBLICADO',3,2,3),
 (10,'Concierto benéfico','Concierto a favor de una ONG local.','Entrada solidaria 2 €',
    date_trunc('day',NOW()) + INTERVAL '7 days 19 hours', date_trunc('day',NOW()) + INTERVAL '7 days 21 hours', NULL, 150,'PUBLICADO',5,1,2),
 -- 11: solo ESO
 (11,'Cinefórum de la ESO','Película y debate para la ESO.','Ninguno',
    date_trunc('day',NOW()) + INTERVAL '6 days 17 hours', date_trunc('day',NOW()) + INTERVAL '6 days 19 hours', NULL, 35,'PUBLICADO',6,3,3),
 -- 12: sin aforo (ilimitado)
 (12,'Mercadillo solidario','Venta de objetos de segunda mano.','Ninguno',
    date_trunc('day',NOW()) + INTERVAL '14 days 11 hours', date_trunc('day',NOW()) + INTERVAL '14 days 14 hours', date_trunc('day',NOW()) + INTERVAL '13 days', NULL,'PUBLICADO',5,4,2)
ON CONFLICT DO NOTHING;

INSERT INTO eventos_cursos (evento_id, curso_id) VALUES (3,6),(11,1),(11,2),(11,3),(11,4) ON CONFLICT DO NOTHING;

INSERT INTO inscripciones (id, evento_id, usuario_id, tipo, estado, asistencia, fecha_solicitud) VALUES
 (1,1,9,'ASISTIRE','ACTIVA','PENDIENTE',NOW() - INTERVAL '2 days'),
 (2,1,10,'ME_INTERESA','ACTIVA','PENDIENTE',NOW() - INTERVAL '2 days'),
 (3,1,13,'ASISTIRE','ACTIVA','PENDIENTE',NOW() - INTERVAL '1 day'),
 (4,1,14,'ASISTIRE','ACTIVA','PENDIENTE',NOW() - INTERVAL '1 day'),
 (5,2,11,'ASISTIRE','ACTIVA','PENDIENTE',NOW() - INTERVAL '3 days'),
 (6,2,12,'ASISTIRE','ACTIVA','PENDIENTE',NOW() - INTERVAL '3 days'),
 (7,2,9,'ME_INTERESA','ACTIVA','PENDIENTE',NOW() - INTERVAL '2 days'),
 (8,3,4,'ASISTIRE','ACTIVA','PENDIENTE',NOW() - INTERVAL '5 hours'),
 (9,3,5,'ASISTIRE','ACTIVA','PENDIENTE',NOW() - INTERVAL '4 hours'),
 (10,3,6,'ASISTIRE','ACTIVA','PENDIENTE',NOW() - INTERVAL '3 hours'),
 (11,3,7,'ASISTIRE','EN_ESPERA','PENDIENTE',NOW() - INTERVAL '2 hours'),
 (12,3,8,'ASISTIRE','EN_ESPERA','PENDIENTE',NOW() - INTERVAL '1 hour'),
 (13,4,13,'ME_INTERESA','ACTIVA','PENDIENTE',NOW() - INTERVAL '3 days'),
 (14,5,11,'ASISTIRE','ACTIVA','PENDIENTE',NOW() - INTERVAL '6 days'),
 (15,5,12,'ME_INTERESA','ACTIVA','PENDIENTE',NOW() - INTERVAL '6 days'),
 (16,7,4,'ASISTIRE','ACTIVA','CONFIRMADA',NOW() - INTERVAL '15 days'),
 (17,7,5,'ASISTIRE','ACTIVA','CONFIRMADA',NOW() - INTERVAL '15 days'),
 (18,7,9,'ASISTIRE','ACTIVA','AUSENTE',NOW() - INTERVAL '15 days'),
 (19,7,10,'ASISTIRE','ACTIVA','CONFIRMADA',NOW() - INTERVAL '15 days'),
 (20,8,13,'ASISTIRE','ACTIVA','CONFIRMADA',NOW() - INTERVAL '25 days'),
 (21,8,14,'ASISTIRE','ACTIVA','CONFIRMADA',NOW() - INTERVAL '25 days'),
 (22,8,11,'ASISTIRE','ACTIVA','CONFIRMADA',NOW() - INTERVAL '25 days'),
 (23,8,12,'ASISTIRE','ACTIVA','AUSENTE',NOW() - INTERVAL '25 days'),
 (24,9,11,'ASISTIRE','ACTIVA','PENDIENTE',NOW() - INTERVAL '4 days'),
 (25,10,4,'ASISTIRE','ACTIVA','PENDIENTE',NOW() - INTERVAL '1 day'),
 (26,10,9,'ME_INTERESA','ACTIVA','PENDIENTE',NOW() - INTERVAL '1 day')
ON CONFLICT DO NOTHING;

INSERT INTO cambios_evento (id, evento_id, campo, valor_anterior, valor_nuevo, fecha, autor_id) VALUES
 (1,7,'lugar','Salón de actos','Biblioteca', NOW() - INTERVAL '14 days', 2),
 (2,3,'fechaInicio','2026-01-01T09:00','2026-01-01T10:00', NOW() - INTERVAL '1 day', 2)
ON CONFLICT DO NOTHING;

INSERT INTO publicaciones (id, evento_id, autor_id, texto, creada_en) VALUES
 (1,7,2,'Resultados de la Olimpiada: 1.º Ana García, 2.º Pablo Martín, 3.º Elena Vega. ¡Enhorabuena a todos!', NOW() - INTERVAL '9 days'),
 (2,7,4,'Gran ambiente y problemas muy ingeniosos. ¡Repetimos el año que viene!', NOW() - INTERVAL '9 days'),
 (3,8,3,'Recogimos más de 300 kg de alimentos. Gracias a todo el alumnado voluntario.', NOW() - INTERVAL '19 days')
ON CONFLICT DO NOTHING;

INSERT INTO notificaciones (id, destinatario_id, tipo, mensaje, recurso, recurso_id, leida, creada_en) VALUES
 (1,4,'NUEVOS_RESULTADOS','Nuevos resultados publicados en «Olimpiada de matemáticas»','PUBLICACION',1,TRUE, NOW() - INTERVAL '9 days'),
 (2,5,'NUEVOS_RESULTADOS','Nuevos resultados publicados en «Olimpiada de matemáticas»','PUBLICACION',1,FALSE, NOW() - INTERVAL '9 days'),
 (3,11,'EVENTO_CANCELADO','El evento «Taller de robótica» ha sido cancelado','EVENTO',5,FALSE, NOW() - INTERVAL '2 days'),
 (4,12,'EVENTO_CANCELADO','El evento «Taller de robótica» ha sido cancelado','EVENTO',5,FALSE, NOW() - INTERVAL '2 days'),
 (5,4,'EVENTO_MODIFICADO','El evento «Charla de orientación universitaria» ha cambiado: fechaInicio','EVENTO',3,FALSE, NOW() - INTERVAL '1 day'),
 (6,9,'RECORDATORIO_24H','Mañana: Feria de Ciencias','EVENTO',1,FALSE, NOW() - INTERVAL '3 hours')
ON CONFLICT DO NOTHING;

-- Reajuste de las secuencias tras insertar ids explícitos
SELECT setval(pg_get_serial_sequence('cursos','id'),          (SELECT MAX(id) FROM cursos));
SELECT setval(pg_get_serial_sequence('categorias','id'),      (SELECT MAX(id) FROM categorias));
SELECT setval(pg_get_serial_sequence('lugares','id'),         (SELECT MAX(id) FROM lugares));
SELECT setval(pg_get_serial_sequence('usuarios','id'),        (SELECT MAX(id) FROM usuarios));
SELECT setval(pg_get_serial_sequence('eventos','id'),         (SELECT MAX(id) FROM eventos));
SELECT setval(pg_get_serial_sequence('inscripciones','id'),   (SELECT MAX(id) FROM inscripciones));
SELECT setval(pg_get_serial_sequence('cambios_evento','id'),  (SELECT MAX(id) FROM cambios_evento));
SELECT setval(pg_get_serial_sequence('publicaciones','id'),   (SELECT MAX(id) FROM publicaciones));
SELECT setval(pg_get_serial_sequence('notificaciones','id'),  (SELECT MAX(id) FROM notificaciones));
