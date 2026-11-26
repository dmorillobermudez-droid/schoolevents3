-- Preguntas del cliente resueltas con SQL (base de las consultas nativas Q3)

-- 1) ¿Qué eventos hay cada día de un mes y de qué categoría son? (calendario)
SELECT DATE_TRUNC('day', e.fecha_inicio)::date AS dia, e.titulo, c.nombre AS categoria, c.icono, c.color, l.nombre AS lugar
FROM eventos e
JOIN categorias c ON c.id = e.categoria_id
JOIN lugares l ON l.id = e.lugar_id
WHERE e.estado IN ('PUBLICADO','FINALIZADO')
  AND EXTRACT(YEAR FROM e.fecha_inicio) = 2026 AND EXTRACT(MONTH FROM e.fecha_inicio) = 11
ORDER BY e.fecha_inicio;

-- 2) ¿Cuánta participación real hay por categoría y curso? (solo asistencia confirmada en eventos finalizados)
SELECT c.nombre AS categoria, cu.nombre AS curso, COUNT(*) AS asistentes
FROM inscripciones i
JOIN eventos e ON e.id = i.evento_id
JOIN categorias c ON c.id = e.categoria_id
JOIN usuarios u ON u.id = i.usuario_id
JOIN cursos cu ON cu.id = u.curso_id
WHERE e.estado = 'FINALIZADO' AND i.asistencia = 'CONFIRMADA'
GROUP BY c.nombre, cu.nombre
ORDER BY c.nombre, cu.nombre;

-- 3) ¿Qué eventos tienen el aforo completo y cuántas personas esperan?
SELECT e.titulo, e.aforo,
       COUNT(*) FILTER (WHERE i.tipo = 'ASISTIRE' AND i.estado = 'ACTIVA')    AS con_plaza,
       COUNT(*) FILTER (WHERE i.estado = 'EN_ESPERA')                          AS en_espera
FROM eventos e
JOIN inscripciones i ON i.evento_id = e.id
WHERE e.aforo IS NOT NULL
GROUP BY e.id, e.titulo, e.aforo
HAVING COUNT(*) FILTER (WHERE i.tipo = 'ASISTIRE' AND i.estado = 'ACTIVA') >= e.aforo;
