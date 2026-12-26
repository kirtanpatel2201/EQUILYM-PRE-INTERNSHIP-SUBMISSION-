# Git Branching

- **Sub-topics covered:** Feature branches, local/remote branches, branch naming, and merging
- **Duration:** 1 Day (paired with Git fundamentals / GitHub PRs)

---

## 1. Why Use Branches?

A branch is a lightweight movable pointer to a commit. Keeping work on separate branches lets you:
- Keep `main` always clean and working.
- Build features or fix bugs in isolation without breaking teammates' work.
- Submit small, focused pull requests for easier review.

---

## 2. Branch Naming Conventions

Use lowercase, hyphen-separated names with a short type prefix:

| Prefix | Purpose | Example |
| :--- | :--- | :--- |
| `feat/` | New feature | `feat/signals-credit-planner` |
| `fix/` | Bug fix | `fix/dropdown-clear-button` |
| `refactor/` | Code cleanup without behavior change | `refactor/extract-api-service` |
| `test/` | Adding or updating tests | `test/vitest-grade-calculator` |
| `docs/` | Documentation or README updates | `docs/add-debugging-notes` |
| `hotfix/` | Urgent production fix | `hotfix/auth-header-missing` |

Avoid vague names like `my-branch`, `temp`, or `final-final-v2`.

---

## 3. Working with Local Branches

```bash
# List local branches (* marks the active branch)
git branch

# Create and switch to a new feature branch (modern git switch syntax)
git switch -c feat/primeng-submissions-table

# Equivalent older syntax
git checkout -b feat/primeng-submissions-table

# Switch back to main
git switch main

# Rename the current branch
git branch -m feat/submissions-table

# Delete a branch safely after it has been merged
git branch -d feat/submissions-table

# Force-delete an unmerged local branch (use carefully)
git branch -D feat/abandoned-experiment
```

---

## 4. Working with Remote Branches

```bash
# Push a new local branch and set upstream tracking (-u)
git push -u origin feat/primeng-submissions-table

# List both local and remote-tracking branches
git branch -a

# Fetch new remote branches and prune deleted ones
git fetch --prune

# Create a local tracking branch for a teammate's remote branch
git switch --track origin/feat/course-routing

# Delete a remote branch after its PR is merged
git push origin --delete feat/primeng-submissions-table
```

---

## 5. Typical Feature Branch Lifecycle & Merging

```bash
# 1. Start from an up-to-date main branch
git switch main
git pull origin main

# 2. Create a focused feature branch
git switch -c feat/reactive-mentor-form

# 3. Make small, clear commits
git add 10_forms_and_validation.ts
git commit -m "feat: add reactive mentor signup form with validators"

# 4. Sync main into your feature branch before opening a PR (prevents stale conflicts)
git fetch origin
git merge origin/main

# 5. Push your feature branch to GitHub
git push -u origin feat/reactive-mentor-form
```

After review and approval on GitHub, the feature branch is merged into `main` (via merge commit, squash merge, or rebase merge) and the temporary feature branch is deleted.

---

## 6. Quick Best Practices

- Keep one feature or fix per branch so reviews stay fast.
- Never commit directly to `main` on shared team repositories.
- Pull `main` regularly so you catch small conflicts early instead of at the end of the week.
- Delete merged branches locally and remotely to keep the repository tidy.
