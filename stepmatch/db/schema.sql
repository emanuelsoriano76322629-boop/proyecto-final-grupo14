CREATE DATABASE IF NOT EXISTS stepmatch_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE stepmatch_db;

CREATE TABLE IF NOT EXISTS usuario (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    correo VARCHAR(150) NOT NULL,
    contrasena VARCHAR(255) NOT NULL,
    rol VARCHAR(20) NOT NULL DEFAULT 'USUARIO',
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_usuario_correo UNIQUE (correo),
    CONSTRAINT chk_usuario_rol CHECK (rol IN ('USUARIO', 'ADMIN'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS zapatilla (
    id BIGINT NOT NULL AUTO_INCREMENT,
    marca VARCHAR(100) NOT NULL,
    modelo VARCHAR(100) NOT NULL,
    talla DECIMAL(3,1) NOT NULL,
    pie VARCHAR(10) NOT NULL,
    precio DECIMAL(10,2) NOT NULL,
    descripcion TEXT,
    imagen_url VARCHAR(255),
    estado VARCHAR(20) NOT NULL DEFAULT 'DISPONIBLE',
    fecha_publicacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_id BIGINT,
    modalidad VARCHAR(20),
    comprador_id BIGINT,
    precio_final DECIMAL(10,2),
    fecha_reserva DATETIME,
    PRIMARY KEY (id),
    KEY idx_zapatilla_matching (talla, pie, estado),
    CONSTRAINT chk_zapatilla_pie CHECK (pie IN ('DERECHO', 'IZQUIERDO')),
    CONSTRAINT chk_zapatilla_estado CHECK (estado IN ('DISPONIBLE', 'EN_ESPERA', 'VENDIDO')),
    CONSTRAINT chk_zapatilla_modalidad CHECK (modalidad IS NULL OR modalidad IN ('INMEDIATA', 'ESPERA', 'GARANTIA')),
    CONSTRAINT chk_zapatilla_talla CHECK (talla BETWEEN 30.0 AND 50.0),
    CONSTRAINT chk_zapatilla_precio CHECK (precio > 0),
    CONSTRAINT fk_zapatilla_comprador FOREIGN KEY (comprador_id)
        REFERENCES usuario (id) ON DELETE SET NULL,
    CONSTRAINT fk_zapatilla_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuario (id) ON DELETE CASCADE
) ENGINE=InnoDB;
