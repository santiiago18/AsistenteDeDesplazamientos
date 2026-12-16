CREATE DATABASE IF NOT EXISTS movilidad_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE movilidad_db;

CREATE TABLE IF NOT EXISTS usuario (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    google_sub VARCHAR(255),
    contrasena VARCHAR(255) NOT NULL,
    url_calendario_ics VARCHAR(1000),
    CONSTRAINT uk_usuario_email UNIQUE (email),
    CONSTRAINT uk_usuario_google_sub UNIQUE (google_sub)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS trayecto (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    origen_nombre VARCHAR(120) NOT NULL,
    origen_lat DOUBLE NOT NULL,
    origen_lon DOUBLE NOT NULL,
    destino_nombre VARCHAR(120) NOT NULL,
    destino_lat DOUBLE NOT NULL,
    destino_lon DOUBLE NOT NULL,
    hora_objetivo TIME(6) NOT NULL,
    minutos_base INT NOT NULL,
    dias_aviso INT,
    umbral_aviso INT,
    usuario_id BIGINT NOT NULL,
    CONSTRAINT fk_trayecto_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS linea_transporte (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo VARCHAR(40) NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    descripcion VARCHAR(160) NOT NULL,
    CONSTRAINT uk_linea_codigo_tipo UNIQUE (codigo, tipo)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS tramo_trayecto (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    trayecto_id BIGINT NOT NULL,
    linea_id BIGINT NOT NULL,
    orden INT NOT NULL,
    minutos_transbordo INT NOT NULL,
    duracion_minutos INT,
    salidas VARCHAR(240),
    parada_nombre VARCHAR(120),
    parada_lat DOUBLE,
    parada_lon DOUBLE,
    CONSTRAINT uk_tramo_trayecto_orden UNIQUE (trayecto_id, orden),
    CONSTRAINT fk_tramo_trayecto FOREIGN KEY (trayecto_id) REFERENCES trayecto(id),
    CONSTRAINT fk_tramo_linea FOREIGN KEY (linea_id) REFERENCES linea_transporte(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ejecucion_monitoreo (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    fecha_hora DATETIME(6) NOT NULL,
    tiempo_real_minutos INT,
    retraso_minutos INT,
    temperatura DOUBLE,
    lluvia_mm DOUBLE,
    es_dia_no_lectivo BIT(1),
    alerta_generada BIT(1) NOT NULL,
    mensaje_recomendacion VARCHAR(500) NOT NULL,
    trayecto_id BIGINT NOT NULL,
    INDEX ix_monitoreo_trayecto_fecha (trayecto_id, fecha_hora, id),
    CONSTRAINT fk_monitoreo_trayecto FOREIGN KEY (trayecto_id) REFERENCES trayecto(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS viaje_real (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    trayecto_id BIGINT NOT NULL,
    salida DATETIME(6) NOT NULL,
    llegada DATETIME(6),
    duracion_minutos INT,
    INDEX idx_viaje_trayecto_salida (trayecto_id, salida),
    CONSTRAINT fk_viaje_real_trayecto FOREIGN KEY (trayecto_id) REFERENCES trayecto(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS aviso_trayecto (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    trayecto_id BIGINT NOT NULL,
    fecha_objetivo DATE NOT NULL,
    actualizado DATETIME(6) NOT NULL,
    mensaje VARCHAR(400) NOT NULL,
    leido BIT(1) NOT NULL,
    resuelto BIT(1) NOT NULL,
    CONSTRAINT uk_aviso_trayecto_fecha UNIQUE (trayecto_id, fecha_objetivo),
    CONSTRAINT fk_aviso_trayecto FOREIGN KEY (trayecto_id) REFERENCES trayecto(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cita_movilidad (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    trayecto_id BIGINT NOT NULL,
    titulo VARCHAR(120) NOT NULL,
    inicio DATETIME(6) NOT NULL,
    resumen VARCHAR(350),
    INDEX idx_cita_inicio (inicio),
    CONSTRAINT fk_cita_trayecto FOREIGN KEY (trayecto_id) REFERENCES trayecto(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vinculo_google_calendar (
    id VARCHAR(43) PRIMARY KEY,
    usuario_id BIGINT,
    credencial VARCHAR(2048) NOT NULL,
    agenda LONGTEXT,
    origen VARCHAR(2048),
    vence DATETIME(6) NOT NULL,
    proxima DATETIME(6) NOT NULL,
    sincronizada DATETIME(6),
    reautorizar BOOLEAN NOT NULL,
    permiso_escritura BOOLEAN NOT NULL DEFAULT FALSE,
    aviso VARCHAR(180),
    version BIGINT NOT NULL,
    INDEX idx_google_proxima (proxima),
    CONSTRAINT uk_google_usuario UNIQUE (usuario_id)
) ENGINE=InnoDB;

-- Amplía la columna en bases existentes, donde pudo haberse creado con un tipo más pequeño.
ALTER TABLE vinculo_google_calendar
    MODIFY COLUMN agenda LONGTEXT NULL;
