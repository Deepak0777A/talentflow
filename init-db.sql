-- Initialize separate databases for each microservice
-- Run this once when setting up the PostgreSQL instance

CREATE DATABASE talentflow_auth_db;
CREATE DATABASE talentflow_user_db;
CREATE DATABASE talentflow_job_db;
CREATE DATABASE talentflow_company_db;
CREATE DATABASE talentflow_application_db;
CREATE DATABASE talentflow_notification_db;

-- Grant privileges
GRANT ALL PRIVILEGES ON DATABASE talentflow_auth_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE talentflow_user_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE talentflow_job_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE talentflow_company_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE talentflow_application_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE talentflow_notification_db TO postgres;
