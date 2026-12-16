-- =====================================================================
-- Archivo Claro - Servicio de digitalización
-- Script de creación de la base de datos (MySQL 8)
-- Todos los datos son ficticios (C8).
-- =====================================================================

SET NAMES utf8mb4;

DROP DATABASE IF EXISTS archivo_claro;
CREATE DATABASE archivo_claro
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE archivo_claro;

-- ---------------------------------------------------------------------
-- Entidad relacionada (C4): institución solicitante
-- ---------------------------------------------------------------------
CREATE TABLE institucion (
    codigo  CHAR(7)      NOT NULL,
    nombre  VARCHAR(100) NOT NULL,
    CONSTRAINT pk_institucion PRIMARY KEY (codigo),
    CONSTRAINT uq_institucion_nombre UNIQUE (nombre),
    CONSTRAINT ck_institucion_codigo CHECK (codigo REGEXP '^INS-[0-9]{3}$')
);

-- ---------------------------------------------------------------------
-- Lista cerrada de estados (C6). id_estado coincide con el orden.
-- ---------------------------------------------------------------------
CREATE TABLE estado (
    id_estado TINYINT     NOT NULL,
    nombre    VARCHAR(20) NOT NULL,
    CONSTRAINT pk_estado PRIMARY KEY (id_estado),
    CONSTRAINT uq_estado_nombre UNIQUE (nombre)
);

-- ---------------------------------------------------------------------
-- Elemento principal (C1): datos comunes de todo trabajo
-- Relación 1 a N: una institución tiene muchos trabajos
-- ---------------------------------------------------------------------
CREATE TABLE trabajo (
    codigo             CHAR(8)      NOT NULL,
    descripcion        VARCHAR(200) NOT NULL,
    fecha_registro     DATE         NOT NULL,
    id_estado          TINYINT      NOT NULL DEFAULT 1,
    codigo_institucion CHAR(7)      NOT NULL,
    CONSTRAINT pk_trabajo PRIMARY KEY (codigo),
    CONSTRAINT ck_trabajo_codigo CHECK (codigo REGEXP '^ARC-[0-9]{4}$'),
    CONSTRAINT fk_trabajo_estado FOREIGN KEY (id_estado)
        REFERENCES estado (id_estado),
    CONSTRAINT fk_trabajo_institucion FOREIGN KEY (codigo_institucion)
        REFERENCES institucion (codigo)
        ON UPDATE CASCADE ON DELETE RESTRICT
);

-- ---------------------------------------------------------------------
-- Subtipo Fotografía (1 a 1 con trabajo)
-- ---------------------------------------------------------------------
CREATE TABLE fotografia (
    codigo_trabajo    CHAR(8)  NOT NULL,
    cantidad_imagenes SMALLINT NOT NULL,
    resolucion_dpi    SMALLINT NOT NULL,
    color             BOOLEAN  NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_fotografia PRIMARY KEY (codigo_trabajo),
    CONSTRAINT fk_fotografia_trabajo FOREIGN KEY (codigo_trabajo)
        REFERENCES trabajo (codigo) ON DELETE CASCADE,
    CONSTRAINT ck_fotografia_imagenes CHECK (cantidad_imagenes BETWEEN 1 AND 500),
    CONSTRAINT ck_fotografia_resolucion CHECK (resolucion_dpi IN (300, 600, 1200))
);

-- ---------------------------------------------------------------------
-- Subtipo Documento encuadernado (1 a 1 con trabajo)
-- ---------------------------------------------------------------------
CREATE TABLE documento_encuadernado (
    codigo_trabajo CHAR(8)     NOT NULL,
    paginas        SMALLINT    NOT NULL,
    conservacion   VARCHAR(10) NOT NULL,
    CONSTRAINT pk_documento PRIMARY KEY (codigo_trabajo),
    CONSTRAINT fk_documento_trabajo FOREIGN KEY (codigo_trabajo)
        REFERENCES trabajo (codigo) ON DELETE CASCADE,
    CONSTRAINT ck_documento_paginas CHECK (paginas BETWEEN 1 AND 500),
    CONSTRAINT ck_documento_conservacion CHECK (conservacion IN ('Normal', 'Delicada'))
);

-- =====================================================================
-- Datos iniciales
-- =====================================================================
INSERT INTO estado (id_estado, nombre) VALUES
    (1, 'Registrado'),
    (2, 'En proceso'),
    (3, 'Listo'),
    (4, 'Cerrado');

INSERT INTO institucion (codigo, nombre) VALUES
    ('INS-001', 'Biblioteca Municipal Los Aromos'),
    ('INS-002', 'Museo Histórico Valle Sereno'),
    ('INS-003', 'Liceo Bicentenario Cerro Azul');

INSERT INTO trabajo (codigo, descripcion, fecha_registro, id_estado, codigo_institucion) VALUES
    ('ARC-0001', 'Álbum fotográfico de la fundación de la biblioteca', '2026-11-03', 4, 'INS-001'),
    ('ARC-0002', 'Actas del consejo comunal 1950-1960',                '2026-11-10', 3, 'INS-001'),
    ('ARC-0003', 'Retratos de la colección permanente',                '2026-11-18', 2, 'INS-002'),
    ('ARC-0004', 'Libro de visitas del museo',                          '2026-11-25', 1, 'INS-002'),
    ('ARC-0005', 'Fotografías de generaciones egresadas',              '2026-12-01', 1, 'INS-003'),
    ('ARC-0006', 'Mapas encuadernados del archivo local',              '2026-12-05', 2, 'INS-001');

INSERT INTO fotografia (codigo_trabajo, cantidad_imagenes, resolucion_dpi, color) VALUES
    ('ARC-0001', 120,  600, FALSE),
    ('ARC-0003',  45, 1200, TRUE),
    ('ARC-0005', 300,  300, FALSE);

INSERT INTO documento_encuadernado (codigo_trabajo, paginas, conservacion) VALUES
    ('ARC-0002', 340, 'Delicada'),
    ('ARC-0004', 180, 'Normal'),
    ('ARC-0006',  60, 'Delicada');

-- Consulta de verificación: trabajos con su institución y estado
-- SELECT t.codigo, i.nombre, e.nombre AS estado
-- FROM trabajo t
-- JOIN institucion i ON i.codigo = t.codigo_institucion
-- JOIN estado e ON e.id_estado = t.id_estado;
