
BEGIN;

INSERT INTO roles (nombre)
VALUES ('ENCARGADO_ESTACIONAMIENTO')
ON CONFLICT (nombre) DO NOTHING;

CREATE TABLE autorizaciones_ingreso (
    id BIGSERIAL PRIMARY KEY,
    vehiculo_id BIGINT NOT NULL REFERENCES vehiculos(id),
    estacionamiento_id BIGINT NOT NULL REFERENCES estacionamientos(id),
    autorizado_por BIGINT NOT NULL REFERENCES usuarios(id),

    fecha_hora_autorizacion TIMESTAMP NOT NULL,
    fecha_hora_vencimiento TIMESTAMP NOT NULL,
    motivo VARCHAR(255) NOT NULL,

    CONSTRAINT chk_autorizacion_vigencia
        CHECK (fecha_hora_vencimiento > fecha_hora_autorizacion),

    CONSTRAINT chk_autorizacion_motivo
        CHECK (length(trim(motivo)) > 0),

    CONSTRAINT uq_autorizacion_datos
        UNIQUE (id, vehiculo_id, estacionamiento_id)
);

ALTER TABLE reservas_estacionamiento
    ADD CONSTRAINT uq_reserva_ingreso_datos
    UNIQUE (id, vehiculo_id, estacionamiento_id);

CREATE TABLE ocupaciones_estacionamiento (
    id BIGSERIAL PRIMARY KEY,

    vehiculo_id BIGINT NOT NULL REFERENCES vehiculos(id),
    estacionamiento_id BIGINT NOT NULL REFERENCES estacionamientos(id),
    registrado_por BIGINT NOT NULL REFERENCES usuarios(id),

    reserva_id BIGINT,
    autorizacion_id BIGINT UNIQUE,

    fecha_hora_ingreso TIMESTAMP NOT NULL,
    fecha_hora_salida TIMESTAMP,

    CONSTRAINT fk_ocupacion_reserva
        FOREIGN KEY (reserva_id, vehiculo_id, estacionamiento_id)
        REFERENCES reservas_estacionamiento
            (id, vehiculo_id, estacionamiento_id),

    CONSTRAINT fk_ocupacion_autorizacion
        FOREIGN KEY (autorizacion_id, vehiculo_id, estacionamiento_id)
        REFERENCES autorizaciones_ingreso
            (id, vehiculo_id, estacionamiento_id),

    CONSTRAINT chk_ocupacion_origen
        CHECK ((reserva_id IS NULL) <> (autorizacion_id IS NULL)),

    CONSTRAINT chk_ocupacion_salida
        CHECK (
            fecha_hora_salida IS NULL
            OR fecha_hora_salida >= fecha_hora_ingreso
        )
);

CREATE UNIQUE INDEX uq_ocupacion_espacio_activo
ON ocupaciones_estacionamiento(estacionamiento_id)
WHERE fecha_hora_salida IS NULL;

CREATE UNIQUE INDEX uq_ocupacion_vehiculo_activo
ON ocupaciones_estacionamiento(vehiculo_id)
WHERE fecha_hora_salida IS NULL;

COMMIT;
