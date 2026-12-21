# EC2 backend cutover to RDS PostgreSQL

The H2 backup has been copied to the `boogle` database on `team10-db`. The migration command committed 435 rows across 13 tables. Keep the original H2 file and backup until the deployed service has been checked.

## 1. Check backups

A manual snapshot is optional for this short deployment. Keep the original H2 backup. Confirm that the RDS automated backup retention period is greater than zero before cutover:

```bash
aws rds describe-db-instances --region ap-northeast-2 \
  --db-instance-identifier team10-db \
  --query 'DBInstances[0].BackupRetentionPeriod' --output text
```

## 2. Give both app EC2 instances access to the RDS-managed secret

The RDS-managed **Secrets Manager secret ARN** is `arn:aws:secretsmanager:ap-northeast-2:416225317325:secret:rds!db-d5ee80be-4a0d-4f35-b055-03a962cc4936-P6MlHn`. This ARN is an identifier, not the password. The DB instance ARN (`arn:aws:rds:...:db:team10-db`) is a different resource and will not work with `GetSecretValue`. The current ARN can also be retrieved with:

```bash
aws rds describe-db-instances --region ap-northeast-2 \
  --db-instance-identifier team10-db \
  --query 'DBInstances[0].MasterUserSecret.SecretArn' --output text
```

Attach an IAM policy to the **`team10-ec2-role` instance profile role** used by both app EC2 instances. Scope `secretsmanager:GetSecretValue` to that exact secret ARN. If the secret uses a customer-managed KMS key, also allow `kms:Decrypt` on that key. Keep the existing SSM permissions. The role, not an AWS access key in `.env`, supplies AWS credentials.

The exact inline policy is in [`team10-ec2-rds-secret-policy.json`](team10-ec2-rds-secret-policy.json). In the IAM console, open **Roles → team10-ec2-role → Add permissions → Create inline policy → JSON**, paste that file, and create a policy named `team10-rds-secret-read`. From a logged-in AWS CLI on the local computer, the same change can be applied from the repository root with:

```powershell
aws iam put-role-policy --role-name team10-ec2-role --policy-name team10-rds-secret-read --policy-document file://docs/team10-ec2-rds-secret-policy.json
```

Policy content:

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": "secretsmanager:GetSecretValue",
      "Resource": "arn:aws:secretsmanager:ap-northeast-2:416225317325:secret:rds!db-d5ee80be-4a0d-4f35-b055-03a962cc4936-P6MlHn"
    }
  ]
}
```

Check on **each** EC2 instance that `aws --version` and `python3 --version` work. The deployment hook uses the ARN above by default. `RDS_SECRET_ID` can override it if the secret changes; no per-instance configuration file is needed for the current RDS instance. Ensure replacement instances use the same IAM instance profile.

## 3. Check app settings and network

`scripts/start.sh` sets `SPRING_PROFILES_ACTIVE=postgres` and connects to:

```text
jdbc:postgresql://team10-db.czqb4x9zq3oq.ap-northeast-2.rds.amazonaws.com:5432/boogle?sslmode=require
```

The local SSM tunnel address `127.0.0.1:15432` must never be used on EC2. The RDS security group must allow inbound TCP 5432 from the app EC2 security group, and the app group must allow outbound traffic to RDS. The database can remain private.

Keep the existing `/opt/boogle/runtime/.env` with the Google OAuth credentials and other application secrets. Do not put the RDS password in it or in the CodePipeline artifact. The start hook reads the current `username` and `password` from Secrets Manager each time it starts the JAR. Its default `APP_FRONTEND_URL` is `https://d13sg3r1nds6q4.cloudfront.net` (no trailing slash). For Google sign-in, register `https://d13sg3r1nds6q4.cloudfront.net/api/login/oauth2/code/google` as an authorized redirect URI.

## 4. Deploy and validate

Commit and push the PostgreSQL code and deployment hooks when ready to run the existing pipeline. The local working tree alone is not in the GitHub pipeline artifact. Confirm CodeDeploy runs on both app EC2 instances. Its `ValidateService` hook now calls `/api/boards`, which reads RDS, instead of only the static `/api/health` endpoint.

On each EC2 instance, confirm `scripts/start.sh` started the app and check `/opt/boogle/runtime/app.log` for the `postgres` profile and successful connection. Do not print the DB password or the secret JSON. Test `curl -fsS http://localhost:8080/api/boards` and `curl -fsS http://localhost:8080/api/books`. Both ALB targets should be healthy; set the target group health check path to `/api/boards` if DB connectivity should affect target health.

Then test through CloudFront: board and book lists, a book cover, sign-in, and one controlled create/update/read flow. Compare RDS row counts with the migration output before accepting new writes. The deployed app uses local `HttpSession`; with two EC2 targets, configure ALB session stickiness for this short deployment or move sessions to a shared store. A target failure still loses sessions stored on that target.

For the CloudFront `/api/*` behavior, use the ALB origin, disable caching for dynamic API responses, and forward cookies and query strings. Session login depends on the `JSESSIONID` cookie. Verify that the behavior allows the API's HTTP methods, including POST, PATCH, PUT, and DELETE. Check the OAuth callback route through CloudFront as well.

The frontend has its own `buildspec-frontend.yml` and CloudFront/S3 delivery. The backend CodeDeploy artifact contains only the JAR and lifecycle hooks; this RDS cutover does not change the frontend pipeline.

The RDS-managed master password can rotate. This start hook reads the secret at process start, so restart both application processes after a rotation or use a database credential approach that refreshes without restarting.
