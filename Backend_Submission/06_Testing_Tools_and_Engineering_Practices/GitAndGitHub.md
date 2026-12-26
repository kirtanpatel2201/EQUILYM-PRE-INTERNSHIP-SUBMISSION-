# Git & GitHub Engineering Guide

> **Topic:** Version Control, Branching, Pull Requests, and Collaboration  
> **Stack Context:** CareTrack Backend (Java 21 / Spring Boot 3.3+ / Maven)

---

## 1. Core Git Workflow

```bash
# Inspect repository state and recent history
git status
git log --oneline --graph --decorate -n 15

# Create a focused feature branch from latest main
git checkout main
git pull --ff-only origin main
git checkout -b feat/patient-pagination

# Stage intentionally and commit
git add src/main/java/com/caretrack/springboot/PatientRegistrationCrudApi.java
git diff --staged
git commit -m "feat(patients): add pagination and sorting to list endpoint"

# Push branch and set upstream tracking
git push -u origin feat/patient-pagination
```

---

## 2. Branching Strategy & Naming

Use short-lived branches merged back to `main` via Pull Requests:

| Prefix | Purpose | Example |
|---|---|---|
| `feat/` | New feature or endpoint | `feat/kafka-dlt-handler` |
| `fix/` | Bug fix | `fix/patient-email-case-check` |
| `refactor/` | Internal cleanup without behavior change | `refactor/extract-patient-mapper` |
| `test/` | Adding or improving tests | `test/patient-controller-slices` |
| `docs/` | Documentation updates | `docs/openapi-diagnostics` |
| `chore/` | Build, dependency, or CI updates | `chore/bump-springdoc-2.6` |

---

## 3. Conventional Commits

Format: `<type>(<scope>): <imperative summary>`

- `feat(jpa): add EntityGraph to prevent N+1 appointment loading`
- `fix(security): permit /v3/api-docs and /swagger-ui endpoints`
- `test(service): cover duplicate email conflict with Mockito`
- `refactor(kafka): switch producer callbacks to CompletableFuture`

**Rules:**
- Keep subject lines concise (≤ 72 characters) in imperative mood.
- Commit one logical change per commit.
- Never commit secrets, `.env` files, API keys, or local IDE state.

---

## 4. Syncing, Stashing, Undoing & Conflicts

```bash
# Save uncommitted work temporarily
git stash push -m "wip: validation tweaks"
git stash list
git stash pop

# Rebase local feature branch onto updated main (never rebase shared main)
git fetch origin
git rebase origin/main

# After resolving conflict markers (<<<<<<< / ======= / >>>>>>>)
git add <resolved-file>
git rebase --continue

# Safely undo a commit already pushed to a shared branch
git revert <commit-sha>

# Undo last local commit while keeping changes staged (unpushed only)
git reset --soft HEAD~1
```

---

## 5. Pull Request & Code Review Checklist

Before opening a PR:
1. Branch is rebased cleanly on latest `main` and builds with `mvn clean verify`.
2. Diff is small, cohesive, and free of unrelated formatting changes.
3. PR description covers **What**, **Why**, **How Tested**, and **Risks/Rollout**.

Reviewer checklist:
- Correctness, edge cases, and null/validation handling.
- Transaction boundaries (`@Transactional`), N+1 queries, and error handling.
- Security hygiene (no secrets, parameterized queries, proper authorization).
- Meaningful unit/integration tests covering happy and failure paths.
- Clear logging without leaking PII.

---

## 6. Recommended `.gitignore` (Java / Maven / Spring Boot)

```gitignore
target/
*.class
*.jar
*.war
.idea/
*.iml
.vscode/
.env
application-local.yml
logs/
*.log
.DS_Store
Thumbs.db
```

---

## 7. Minimal GitHub Actions CI Workflow

```yaml
# .github/workflows/ci.yml
name: Backend CI
on:
  pull_request:
    branches: [ main ]
  push:
    branches: [ main ]

jobs:
  verify:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
          cache: maven
      - run: mvn -B clean verify
```
