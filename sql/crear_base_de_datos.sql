CREATE DATABASE IF NOT EXISTS movilidad_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE movilidad_db;

CREATE TABLE IF NOT EXISTS usuario (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    contrasena VARCHAR(255) NOT NULL,
    url_calendario_ics VARCHAR(1000),
    CONSTRAINT uk_usuario_email UNIQUE (email)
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
