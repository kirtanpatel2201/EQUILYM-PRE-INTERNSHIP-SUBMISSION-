# Git Fundamentals

- **Sub-topics covered:** Clone, commit, push, pull, fetch, merge, and conflict resolution
- **Reference:** https://www.geeksforgeeks.org/git/useful-github-commands/
- **Duration:** 1 Day

---

## 1. One-Time Setup & Cloning

Configure your identity so every commit shows your real name and email:

```bash
git config --global user.name "Kirtan Shah"
git config --global user.email "kirtan@campus.edu"
git config --list
```

Clone a remote repository onto your machine:

```bash
git clone https://github.com/username/campusdesk-frontend.git
cd campusdesk-frontend
```

---

## 2. Daily Workflow: Status, Stage, and Commit

Git tracks changes across three areas: **Working Directory → Staging Area (Index) → Local Repository**.

```bash
git status                  # Check modified, staged, and untracked files
git diff                    # Preview unstaged line-by-line changes
git add 01_html.html        # Stage a specific file
git add .                   # Stage all changes in the current directory
git commit -m "feat: add semantic HTML portal page"
```

Useful history inspection commands:

```bash
git log --oneline --graph -n 10
git show HEAD               # Inspect the latest commit and its diff
```

---

## 3. Syncing with the Remote (`fetch`, `pull`, `push`)

```bash
git remote -v               # Show configured remote URLs (usually 'origin')

git fetch origin            # Downloads remote commits safely WITHOUT modifying your working files
git status                  # See if your local branch is ahead or behind

git pull origin main        # Equivalent to git fetch + git merge origin/main
git push origin main        # Upload local commits to the remote repository
```

> Key difference: **`git fetch`** only updates remote-tracking refs so you can inspect changes first. **`git pull`** downloads *and* merges them into your current branch right away.

---

## 4. Merging Branches

To bring changes from a finished feature branch into `main`:

```bash
git checkout main
git pull origin main
git merge feat/signals-planner
```

- **Fast-forward merge:** happens when `main` had no new commits; Git simply moves the pointer forward.
- **Three-way merge:** happens when both branches diverged; Git creates a merge commit combining both histories.

---

## 5. Resolving Merge Conflicts

When two branches edit the same lines of the same file, Git pauses the merge and marks the file like this:

```typescript
<<<<<<< HEAD
readonly pageTitle = 'CampusDesk Portal';
=======
readonly pageTitle = 'CampusDesk Student Hub';
>>>>>>> feat/update-title
```

Step-by-step conflict resolution:
1. Run `git status` to list every conflicted file.
2. Open each conflicted file and decide whether to keep `HEAD`, keep the incoming branch, or combine both cleanly.
3. Delete all conflict markers (`<<<<<<<`, `=======`, `>>>>>>>`).
4. Review the file and save it.
5. Stage the resolved file and complete the merge:

```bash
git add path/to/resolved-file.ts
git commit -m "merge: resolve pageTitle conflict in header"
```

If you need to cancel an in-progress merge and go back to how things were before:

```bash
git merge --abort
```

---

## 6. Helpful Undo Commands (Safe Everyday Ones)

```bash
git restore path/to/file.ts          # Discard unstaged edits in a file
git restore --staged path/to/file.ts # Unstage a file without losing edits
git revert <commit-hash>             # Safely undo a pushed commit by creating a new inverse commit
```
