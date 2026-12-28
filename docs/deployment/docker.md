# Docker deployment

The Compose setup builds the Spring Boot backend and uni-app H5 frontend, and runs MySQL and Redis. The frontend is exposed on port 80 by default; nginx serves the H5 app and proxies `/core/` API requests to the backend. MySQL and Redis are only reachable on the Compose network.

## Configure and start

From the repository root on the Linux server:

```sh
cp .env.docker.example .env.docker
```

Edit `.env.docker` and replace the example database and Redis passwords and JWT signing secret with strong, unique values. Keep this file private and do not commit it. Set optional WeChat or AI credentials there if those integrations are needed. The default `VITE_API_BASE_URL=/core` keeps browser API calls on the same public origin; use a full URL only when the API is intentionally hosted elsewhere.

Create the persistent resource directory and allow the backend container's non-root UID to write to it:

```sh
mkdir -p resource
sudo chown -R 10001:10001 resource
```

Uploaded materials and database backup files are stored in the host's `./resource` directory. MySQL and Redis data use named Docker volumes.

## Initialize the database

Compose creates an empty `class_core` database; it does not automatically import the repository's `schema.sql`. That script starts by dropping and recreating `class_core`. Only run it for a brand-new, empty deployment after confirming there is no data to preserve:

```sh
docker compose --env-file .env.docker up -d mysql redis

docker compose --env-file .env.docker exec -T mysql \
  sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD"' \
  < Class-Core-backend-boot/src/main/resources/db/schema.sql

docker compose --env-file .env.docker exec -T mysql \
  sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD"' \
  < Class-Core-backend-boot/src/main/resources/db/manual/create_admin.sql

docker compose --env-file .env.docker up -d --build
```

The first script creates the schema and seeds the built-in permissions and role grants. The second creates the initial administrator and assigns all permissions. Run both only for a brand-new, empty deployment. Never run the destructive schema bootstrap against an existing database. Back up and migrate existing installations using a reviewed, non-destructive migration instead.

The bootstrap SQL is a full schema snapshot, so Compose configures Flyway's initial baseline to version `23` to avoid replaying migrations already represented in that snapshot. When updating the bootstrap schema to include newer migrations, update `CLASSCORE_FLYWAY_BASELINE_VERSION` in `.env.docker` to the matching latest version as well. Existing databases with Flyway history keep their recorded migration state.

After startup, open `http://<server-address>/`. To use another host port, change `HTTP_PORT` in `.env.docker`.

## Operations

```sh
docker compose --env-file .env.docker ps
docker compose --env-file .env.docker logs -f backend
docker compose --env-file .env.docker down
```

`down` keeps the database volumes and the host `resource` directory. Do not add `--volumes` unless intentionally deleting the MySQL and Redis data.
