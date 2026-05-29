# Running without Docker

You saw `zsh: command not found: docker` because **Docker is not installed** (or not on your PATH). Pick one path below.

---

## Path 1 — Install Docker (easiest for this project)

1. Install **Docker Desktop for Mac**: https://www.docker.com/products/docker-desktop/

   Or with Homebrew:

   ```bash
   brew install --cask docker
   ```

2. **Open the Docker Desktop app** from Applications and wait until it says “Docker is running”.

3. In a terminal:

   ```bash
   cd /Users/varayush007/IdeaProjects/Demo
   docker compose up --build
   ```

   **If you see `unknown flag: --build` or `unknown command: docker compose`**, your Docker CLI was installed without Compose. Fix with either:

   - **Recommended:** Install full Docker Desktop (includes Compose):
     ```bash
     brew install --cask docker
     ```
     Open **Docker Desktop** from Applications, then retry.

   - **Or** install the Compose CLI separately:
     ```bash
     brew install docker-compose
     docker-compose up --build
     ```
     (note the **hyphen**: `docker-compose`, not `docker compose`)

4. Run the demo (second terminal):

   ```bash
   curl -s -X POST http://localhost:8081/api/v1/urls \
     -H 'Content-Type: application/json' \
     -d '{"longUrl":"https://example.com"}'
   ```

---

## Path 2 — No Docker: Homebrew + Maven (`local` profile)

Uses **one MySQL** on port `3306` instead of two shards. Good for learning and debugging.

### Step 1 — Install dependencies

```bash
brew install mysql redis kafka
```

### Step 2 — Start MySQL, Redis, Kafka

```bash
brew services start mysql
brew services start redis
brew services start kafka
```

Create the database (MySQL root with **no password** is the Homebrew default):

```bash
mysql -u root -e "CREATE DATABASE IF NOT EXISTS urlshortener;"
```

If your MySQL root has a password, set the same value in the `local` profile in each service’s `application.yml` under `password:`.

### Step 3 — Build the project

```bash
cd /Users/varayush007/IdeaProjects/Demo
mvn clean install -DskipTests
```

### Step 4 — Start the three services (three terminals)

**Terminal 1 — API**

```bash
cd /Users/varayush007/IdeaProjects/Demo
mvn -pl api-service spring-boot:run -Dspring-boot.run.profiles=local
```

**Terminal 2 — Redirect**

```bash
cd /Users/varayush007/IdeaProjects/Demo
mvn -pl redirect-service spring-boot:run -Dspring-boot.run.profiles=local
```

**Terminal 3 — Analytics**

```bash
cd /Users/varayush007/IdeaProjects/Demo
mvn -pl analytics-service spring-boot:run -Dspring-boot.run.profiles=local
```

Wait until each logs `Started ...Application`.

### Step 5 — Demo

```bash
# Create short URL
curl -s -X POST http://localhost:8081/api/v1/urls \
  -H 'Content-Type: application/json' \
  -d '{"longUrl":"https://example.com"}'

# Use shortCode from the JSON response, e.g. abc12X
curl -I http://localhost:8082/SHORT_CODE_HERE

# Stats (wait ~2 seconds for Kafka)
curl -s http://localhost:8081/api/v1/urls/SHORT_CODE_HERE/stats
```

Or run the helper script (after services are up):

```bash
./scripts/demo.sh
```

---

## IntelliJ IDEA

Run each main class with **Active profiles**: `local`

| Main class | Module |
|------------|--------|
| `org.example.api.ApiApplication` | api-service |
| `org.example.redirect.RedirectApplication` | redirect-service |
| `org.example.analytics.AnalyticsApplication` | analytics-service |

Start **MySQL, Redis, and Kafka** before launching the apps.

---

## Troubleshooting

| Error | Fix |
|-------|-----|
| `command not found: docker` | Install Docker Desktop (Path 1) or use Path 2 |
| `Communications link failure` (MySQL) | `brew services start mysql` |
| `Connection refused` (6379) | `brew services start redis` |
| `Connection refused` (9092) | `brew services start kafka` |
| Stats always 0 | Ensure **analytics-service** is running; wait 2–3s after redirects |

---

## Stop Homebrew services

```bash
brew services stop mysql redis kafka
```
