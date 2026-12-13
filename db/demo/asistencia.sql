WITH sesion AS (
    INSERT INTO tut_tutorias (tutor_id, asignatura_id, inicio, fin, modalidad, sala, capacidad)
    SELECT t.id, a.id, CURRENT_DATE - 1 + TIME '10:00', CURRENT_DATE - 1 + TIME '11:00',
           'PRESENCIAL', 'Y-104', 10
    FROM tut_tutores t
    JOIN tut_estudiantes e ON e.id = t.estudiante_id
    JOIN tut_tutor_asignaturas ta ON ta.tutor_id = t.id
    JOIN tut_asignaturas a ON a.id = ta.asignatura_id
    WHERE e.correo = 'ana.rojas@alumnos.ucn.cl' AND a.codigo = 'DCCB-101'
      AND NOT EXISTS (
          SELECT 1 FROM tut_tutorias tu
          WHERE tu.tutor_id = t.id AND tu.inicio < CURRENT_DATE - 1 + TIME '11:00'
            AND tu.fin > CURRENT_DATE - 1 + TIME '10:00'
      )
    RETURNING id, inicio, asignatura_id
)
INSERT INTO tut_inscripciones (tutoria_id, estudiante_id, fecha_inscripcion)
SELECT s.id, e.id, s.inicio - INTERVAL '1 day'
FROM sesion s
JOIN tut_estudiante_asignaturas ea ON ea.asignatura_id = s.asignatura_id
JOIN tut_estudiantes e ON e.id = ea.estudiante_id
WHERE e.correo IN ('bruno.castro@alumnos.ucn.cl', 'carla.munoz@alumnos.ucn.cl');
