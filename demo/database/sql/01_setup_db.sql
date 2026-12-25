-- Ejecutar conectado como superusuario (ej. psql -d postgres -f 01_setup_db.sql)
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'pvap_dev') THEN
        CREATE ROLE pvap_dev WITH LOGIN PASSWORD 'pvap_dev_pass';
    END IF;
END
$$;

SELECT 'CREATE DATABASE pvap_dev OWNER pvap_dev ENCODING ''UTF8'''
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'pvap_dev')\gexec

GRANT ALL PRIVILEGES ON DATABASE pvap_dev TO pvap_dev;
