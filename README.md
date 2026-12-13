<p align="center">
  <img src="assets/cabinet_dentaire.png" alt="DentalSoft logo" width="200">
</p>

<h1 align="center">DentalSoft</h1>

<p align="center">A Java 25 desktop application for managing a dental practice.</p>

---

## 1. Quick Start — Database (Docker / Podman)

Everyone on the team can spin up a pre-configured **MySQL 8.4** container with `schema.sql` and demo seed data in a single command (no `.env` edits needed):

```sh
# Using Docker Desktop (Windows / macOS / Linux):
docker compose up -d

# Or using Podman (Linux / NixOS):
podman compose up -d
```

Whenever `src/main/resources/db/schema.sql` changes and you want a fresh reset of all tables & demo data:

```sh
docker compose down -v && docker compose up -d
# (or: podman compose down -v && podman compose up -d)
```

> **Using your own local MySQL / XAMPP instead of a container?**
> Copy `.env.example` to `.env`, set `DENTALSOFT_DB_USER` / `DENTALSOFT_DB_PASSWORD`, and import `src/main/resources/db/schema.sql`.

---

## 2. Build, Test & Launch

Install **Java 25** and **Maven** (or run `nix develop` on Nix):

```sh
# Compile & run all unit + MySQL + UI launch tests:
mvn test

# Build the JAR and runtime dependencies:
mvn package org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib

# Launch the main console entrypoint:
java -cp "target/DentalSoft-1.0-SNAPSHOT.jar:target/lib/*" ma.dentalSoft.DentalSoftApp

# Launch the Medications Swing UI:
java -cp "target/DentalSoft-1.0-SNAPSHOT.jar:target/lib/*" ma.dentalSoft.MedicamentApp

# Run SpotBugs static analysis locally:
mvn compile spotbugs:spotbugs
```

---

## 3. Team Git Workflow (Fixed Per-Member Branches)

Each team member works exclusively on their permanent branch (branches cannot be deleted or force-pushed, and `master` only accepts Pull Requests that pass CI + review):

| Branch | GitHub User |
| :--- | :--- |
| `drissi-br` | `nyxar77` |
| `douae-br` | `douaebd00` |
| `omar-br` | `ajdiriomar-bot` |
| `ayman-br` | `bdrs-Ayman` |
| `ilyass-br` | `ilyassmanlaykhaf96-oss` |
| `taha-br` | `zaward-0` |

```sh
# 1. Switch to your assigned branch:
git fetch origin
git checkout <your-branch>

# 2. Sync latest master before starting new work:
git fetch origin
git merge origin/master
git push origin <your-branch>

# 3. Commit, push to your branch, and open a Pull Request into master:
git add .
git commit -m "feat: describe your change"
git push origin <your-branch>
```
