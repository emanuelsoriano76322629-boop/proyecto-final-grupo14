USE stepmatch_db;

START TRANSACTION;

DELETE FROM zapatilla
WHERE usuario_id IN (
    SELECT id FROM usuario
    WHERE correo IN ('ana@stepmatch.pe', 'luis@stepmatch.pe')
)
OR comprador_id IN (
    SELECT id FROM usuario
    WHERE correo IN ('ana@stepmatch.pe', 'luis@stepmatch.pe')
);

DELETE FROM usuario
WHERE correo IN ('ana@stepmatch.pe', 'luis@stepmatch.pe');

COMMIT;
