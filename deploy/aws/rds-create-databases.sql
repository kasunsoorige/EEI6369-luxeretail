-- =====================================================================
--  ONE Amazon RDS instance, FIVE separate databases (DEPLOY-AWS.md, Option B)
--
--  Run this once, connected to the RDS instance as the master user, e.g.:
--    psql "host=<rds-endpoint> port=5432 dbname=postgres user=luxeadmin sslmode=require" -f rds-create-databases.sql
--
--  Each service gets its own database AND its own user. A user can only
--  use its own database, so "database per service" is enforced by
--  PostgreSQL itself, even though they share one server.
--
--  Replace every CHANGE_ME_... password first. Use the same passwords
--  in the Secrets Manager secrets (luxeretail/<service>-db).
-- =====================================================================

CREATE USER product_user      WITH PASSWORD 'CHANGE_ME_product';
CREATE USER inventory_user    WITH PASSWORD 'CHANGE_ME_inventory';
CREATE USER order_user        WITH PASSWORD 'CHANGE_ME_order';
CREATE USER payment_user      WITH PASSWORD 'CHANGE_ME_payment';
CREATE USER notification_user WITH PASSWORD 'CHANGE_ME_notification';

-- On RDS the master user must be a member of a role to create a database owned by it
GRANT product_user, inventory_user, order_user, payment_user, notification_user TO CURRENT_USER;

CREATE DATABASE product_db      OWNER product_user;
CREATE DATABASE inventory_db    OWNER inventory_user;
CREATE DATABASE order_db        OWNER order_user;
CREATE DATABASE payment_db      OWNER payment_user;
CREATE DATABASE notification_db OWNER notification_user;

-- Nobody except the owner may connect to each database
REVOKE CONNECT ON DATABASE product_db      FROM PUBLIC;
REVOKE CONNECT ON DATABASE inventory_db    FROM PUBLIC;
REVOKE CONNECT ON DATABASE order_db        FROM PUBLIC;
REVOKE CONNECT ON DATABASE payment_db      FROM PUBLIC;
REVOKE CONNECT ON DATABASE notification_db FROM PUBLIC;

-- The tables are NOT created here: each service's Flyway does that on first start.
