
-- =====================================================
-- Proyecto: CampusTech-Hub
-- Motor: MySQL 8.0.46
-- Responsable de documentación: Juliana
-- Esquema obtenido mediante SHOW CREATE TABLE
-- Fecha: 01/12/2026
-- =====================================================

CREATE DATABASE IF NOT EXISTS campustech_hub
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE campustech_hub;

-- =====================================================
-- TABLA USERS
-- Módulo de Sebastián
-- =====================================================

CREATE TABLE IF NOT EXISTS `users` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `active` bit(1) NOT NULL,
    `created_at` datetime(6) NOT NULL,
    `email` varchar(150) NOT NULL,
    `name` varchar(100) NOT NULL,
    `password` varchar(100) NOT NULL,
    `role` enum('ADMIN','USER') NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `UK6dotkott2kjsp8vw4d0m25fb7` (`email`)
) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_0900_ai_ci;


-- =====================================================
-- TABLA WORKSHOPS
-- Módulo de Julieth
-- =====================================================

CREATE TABLE IF NOT EXISTS `workshops` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `category` varchar(80) NOT NULL,
    `created_at` datetime(6) NOT NULL,
    `date_time` datetime(6) NOT NULL,
    `description` varchar(2000) NOT NULL,
    `max_capacity` int NOT NULL,
    `mentor_name` varchar(100) NOT NULL,
    `occupied_slots` int NOT NULL,
    `status` enum(
        'CANCELADO',
        'EN_CURSO',
        'FINALIZADO',
        'PROGRAMADO'
    ) NOT NULL,
    `title` varchar(150) NOT NULL,
    `updated_at` datetime(6) NOT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `workshops_chk_1`
        CHECK (
            (`occupied_slots` >= 0)
            AND (`occupied_slots` <= `max_capacity`)
        )
) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_0900_ai_ci;


-- =====================================================
-- TABLA ENROLLMENTS
-- Módulo de Juliana
-- =====================================================

CREATE TABLE IF NOT EXISTS `enrollments` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `enrolled_at` datetime(6) NOT NULL,
    `user_id` bigint NOT NULL,
    `workshop_id` bigint NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_enrollment_user_workshop`
        (`user_id`,`workshop_id`),
    KEY `FKb0x4xja5mlaen75xgmttil6r0`
        (`workshop_id`),
    CONSTRAINT `FK3hjx6rcnbmfw368sxigrpfpx0`
        FOREIGN KEY (`user_id`)
        REFERENCES `users` (`id`),
    CONSTRAINT `FKb0x4xja5mlaen75xgmttil6r0`
        FOREIGN KEY (`workshop_id`)
        REFERENCES `workshops` (`id`)
) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `workshop_resources` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `title` varchar(100) NOT NULL,
    `resource_url` varchar(255) NOT NULL,
    `workshop_id` bigint NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_workshop_resources_workshop` (`workshop_id`),
    CONSTRAINT `fk_workshop_resources_workshop`
        FOREIGN KEY (`workshop_id`) REFERENCES `workshops` (`id`)
) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_0900_ai_ci;
