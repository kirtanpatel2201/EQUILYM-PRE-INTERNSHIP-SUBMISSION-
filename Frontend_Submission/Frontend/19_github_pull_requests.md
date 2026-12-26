# GitHub Pull Requests

- **Sub-topics covered:** Creating PRs, selecting a base branch, reviewing changes, approvals, and merging
- **Reference:** https://docs.github.com/en/pull-requests/get-started/about-pull-requests
- **Duration:** 1 Day

---

## 1. What a Pull Request (PR) Does

A Pull Request asks teammates to inspect the commits on your feature branch (`compare` branch) and approve merging them into a target branch (`base` branch, usually `main` or `develop`). It creates a single place for diff review, discussion, automated checks, and approval history.

---

## 2. Creating a PR & Selecting the Base Branch

1. Push your feature branch to GitHub:
   ```bash
   git push -u origin feat/primeng-submissions-table
   ```
2. Open the repository on GitHub and click **Compare & pull request** (or go to **Pull requests → New pull request**).
3. Carefully check the two branch dropdowns at the top:
   - **base:** the destination branch receiving the changes (e.g., `main` or `develop`)
   - **compare:** your feature branch containing the new commits (e.g., `feat/primeng-submissions-table`)
4. Write a clear **Title** (e.g., `feat: add PrimeNG 17 submissions table with pagination and dialog`).
5. Fill out a short, helpful **Description**:

```markdown
## Summary
- Added PrimeNG 17 table with pagination, sorting, and status dropdown filter
- Added modal dialog and toast notifications for creating/updating submissions

## How to verify
1. Open the submissions view and filter by "Pending"
2. Click "New Submission", save a record, and confirm the success toast appears

## Notes
- Kept MessageService severity as 'warn' to match PrimeNG 17 API
```

6. Choose **Create draft pull request** if work is still in progress, or **Create pull request** when it is ready for review.
7. Assign **Reviewers** and link any related issue (e.g., `Closes #14`).

---

## 3. Reviewing Changes

Open the **Files changed** tab to inspect every modified line:
- Check correctness, edge cases, types, and error handling.
- Confirm there are no stray `console.log` statements, hardcoded secrets, or unrelated formatting edits.
- Click the `+` icon next to any line to leave an inline comment or suggest a small code change directly.
- Mark files as **Viewed** as you finish checking them.

When submitting your review (**Review changes** button), pick one of three statuses:
- **Comment:** leave feedback or questions without formally approving or blocking.
- **Approve:** confirms the changes look good and meet team standards.
- **Request changes:** blocks merging until specific feedback is addressed.

---

## 4. Addressing Feedback & Approvals

When a reviewer asks for changes:
1. Update the code locally on the same feature branch.
2. Commit and push the follow-up fix:
   ```bash
   git add 14_primeng_17.ts
   git commit -m "fix: handle empty title validation before closing dialog"
   git push
   ```
3. GitHub updates the open PR automatically—no need to close and open a new PR.
4. Reply to each resolved comment thread and request a re-review if needed.

---

## 5. Merging Strategies

Once required checks pass and reviewers approve the PR, pick the repository's preferred merge option:

| Option | Result in `main` | When to use |
| :--- | :--- | :--- |
| **Create a merge commit** | Keeps every feature commit + adds a merge commit | When you want full branch history preserved |
| **Squash and merge** | Combines all PR commits into 1 clean commit on `main` | Great for tidy history when a PR has small WIP commits |
| **Rebase and merge** | Replays PR commits linearly on top of `main` | When each commit is already clean and atomic |

After merging:
- Click **Delete branch** on GitHub.
- Clean up locally:
  ```bash
  git switch main
  git pull origin main
  git branch -d feat/primeng-submissions-table
  ```
