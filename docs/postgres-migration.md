# H2 to RDS PostgreSQL migration

This runbook uses the stopped `backend/data/boogle.mv.db` as the source. Keep the source and its backup unchanged until the target has been verified. Do not make RDS publicly accessible to perform the copy.

## 1. Create the RDS target

- Create a PostgreSQL **Multi-AZ DB instance** (one writer and one standby), if the planned architecture requires standby failover. Select a supported PostgreSQL 17 minor version. A Single-AZ DB instance is enough for a low-cost rehearsal but does not match the standby architecture.
- Create a DB subnet group from `team10-db-a` and `team10-db-b` in the same VPC as the application EC2 instances. Set **Public access: No**.
- Attach `team10-db-sg`: inbound TCP 5432 **from `team10-app-sg` only**. The application EC2 security group needs outbound TCP 5432 to `team10-db-sg` if its egress is restricted.
- Set the initial database name to `boogle`. Keep the master password in Secrets Manager or another secret store, enable encryption, backups, and deletion protection. Never commit the password or paste it into CI logs.
- Record the RDS endpoint, port, database name, engine version, and security group IDs. The standby has no separate application endpoint.

## 2. Reach the private RDS from the migration computer

The migration task reads the local H2 backup. Use AWS Systems Manager port forwarding through a managed app EC2 instance that can reach RDS. The local machine needs AWS CLI and the Session Manager plugin; the EC2 instance needs SSM Agent and an instance role with Session Manager permissions. Keep this terminal open while creating the schema and copying data.

```powershell
aws ssm start-session --target <app-ec2-instance-id> --document-name AWS-StartPortForwardingSessionToRemoteHost --parameters host="<rds-endpoint>",portNumber="5432",localPortNumber="15432"
```

In a separate terminal, use `jdbc:postgresql://localhost:15432/boogle?sslmode=require` as the JDBC URL. Port forwarding changes the JDBC host to `localhost` only on the migration computer; the deployed application must use the actual RDS endpoint.

## 3. Create an empty PostgreSQL schema

Before creating the target schema, inspect the read-only H2 backup:

```powershell
$env:MIGRATION_SOURCE_URL = 'jdbc:h2:file:./data/migration-backups/boogle-before-postgres-2026-12-21;IFEXISTS=TRUE;ACCESS_MODE_DATA=r'
.\gradlew.bat inspectH2MigrationSource
```

The inspected backup has 13 tables: 54 members, 3 boards, 15 books, 216 book likes, 145 ratings, 2 notifications, and zero rows in the remaining tables.

From `backend`, run the Spring app **once** with the `postgres` profile and the target connection settings. The profile disables demo accounts, demo books, and `data.sql`, so the target stays empty except for Hibernate-created tables. The existing Google OAuth settings are still needed for Spring startup. Stop the app after it has started successfully.

```powershell
$env:SPRING_PROFILES_ACTIVE = 'postgres'
$env:DB_URL = 'jdbc:postgresql://localhost:15432/boogle?sslmode=require'
$env:DB_USERNAME = '<database-user>'
$env:DB_PASSWORD = '<password-from-secret-store>'
.\gradlew.bat bootRun
```

Use a separate, least-privilege application user after the initial schema and data load. The first schema creation and migration need table creation, insert, and identity sequence permissions.

## 4. Copy the stopped H2 data

The migration command requires all target tables to be empty and checks the exact source table list. It copies data in foreign-key order, including binary book covers and post images. It verifies row counts and moves PostgreSQL identity sequences past the copied IDs. Inserts are committed together; on failure the transaction is rolled back. Do not run the app against the PostgreSQL target while copying.

```powershell
$env:MIGRATION_SOURCE_URL = 'jdbc:h2:file:./data/migration-backups/boogle-before-postgres-2026-12-21;IFEXISTS=TRUE;ACCESS_MODE_DATA=r'
$env:MIGRATION_TARGET_URL = 'jdbc:postgresql://localhost:15432/boogle?sslmode=require'
$env:MIGRATION_TARGET_USER = '<database-user>'
$env:MIGRATION_TARGET_PASSWORD = '<password-from-secret-store>'
.\gradlew.bat migrateH2ToPostgres
```

`MIGRATION_SOURCE_URL` is relative to `backend`, because the Gradle task runs there. Do not put passwords in a tracked file. The source backup file is under `backend/data`, which is ignored by Git.

## 5. Validate before cutover

1. Compare row counts for all 13 tables with the migration output. Check selected members, books, posts, ratings, and comments.
2. Confirm that book covers and post images still load and their binary sizes match the source. Confirm that new inserts receive IDs above the imported maximum IDs.
3. Start the application against the RDS endpoint using `SPRING_PROFILES_ACTIVE=postgres`, `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`. Verify sign-in, book/post creation, and reads. Do not run the H2 and PostgreSQL production applications accepting writes at the same time.
4. Keep the H2 backup until the RDS-backed service has passed acceptance checks and an RDS snapshot has been taken.

The `postgres` profile currently uses `ddl-auto: update` to bootstrap the initial schema. Replace automatic schema changes with versioned migrations and `validate` before subsequent production schema releases.

For the two-EC2 CodeDeploy cutover, follow [EC2 backend cutover to RDS PostgreSQL](ec2-rds-deployment.md).
