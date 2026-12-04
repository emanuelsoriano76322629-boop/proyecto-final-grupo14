USE stepmatch_db;

UPDATE usuario SET rol = 'USUARIO' WHERE rol IS NULL OR rol = '';

UPDATE usuario
SET correo = 'admin',
    contrasena = '$2a$10$mrLUANkU1Ot9v6Q9iKiFX./0f/EP6wJ3Em3MqpUdQ/95lzfOJMQju',
    rol = 'ADMIN'
WHERE correo IN ('admin@ejemplo.com', 'admin');

INSERT INTO usuario (nombre, correo, contrasena, rol, fecha_registro)
SELECT 'admin', 'admin', '$2a$10$mrLUANkU1Ot9v6Q9iKiFX./0f/EP6wJ3Em3MqpUdQ/95lzfOJMQju', 'ADMIN', NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE correo = 'admin');

SELECT id, nombre, correo, rol FROM usuario;
