-- Ejecutar con psql como administrador de PostgreSQL. Solo pide la clave al crear el rol.
\set ON_ERROR_STOP on
SELECT NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'pvap_dev') AS crear_rol \gset
\if :crear_rol
    CREATE ROLE pvap_dev LOGIN;
    \password pvap_dev
\endif

SELECT 'CREATE DATABASE pvap_dev OWNER pvap_dev ENCODING ''UTF8'''
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'pvap_dev')\gexec

GRANT ALL PRIVILEGES ON DATABASE pvap_dev TO pvap_dev;
