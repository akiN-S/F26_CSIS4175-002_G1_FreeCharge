# Contributing Guide

This document defines how we use Git and GitHub in this project.
Both team members are expected to follow these rules.

---

## 1. Branch Strategy

| Branch       | Purpose                                                        | Who merges into it           |
|--------------|----------------------------------------------------------------|------------------------------|
| `main`       | Stable, submission-ready code only. Must always build and run. | `dev` only, via Pull Request |
| `dev`        | Integration branch for ongoing development.                    | Feature branches, via PR     |
| `feature/*`  | Work on a single feature or fix.                               | —                            |

```
main  ──────────●─────────────────────●──────────  (tags: v0.1, v1.0 ...)
                 \                   /
dev   ────●───────●────●────●───────●────────────
           \          /      \     /
feature     ●──●──●──●        ●──●
```

**Rules**
- Never push directly to `main` or `dev`.
- Always create new branches from the latest `dev`.
- `dev` is merged into `main` only at milestones (e.g. checkpoints, final submission).

---

## 2. Branch Naming

Use lowercase and hyphens. Start with a prefix that describes the type of work.

| Prefix      | Use for                           | Example                    |
|-------------|-----------------------------------|----------------------------|
| `feature/`  | New features or screens           | `feature/login-screen`     |
| `fix/`      | Bug fixes                         | `fix/crash-on-rotation`    |
| `refactor/` | Code cleanup without new behavior | `refactor/user-repository` |
| `docs/`     | Documentation only                | `docs/update-readme`       |
| `chore/`    | Build settings, dependencies      | `chore/update-gradle`      |

---

## 3. Daily Workflow

```bash
# 1. Update your local dev
git checkout dev
git pull origin dev

# 2. Create a new branch
git checkout -b feature/your-feature-name

# 3. Work and commit
git add .
git commit -m "feat: add login form validation"

# 4. Keep your branch up to date with dev (do this often)
git fetch origin
git rebase origin/dev        # or: git merge origin/dev

# 5. Push and open a Pull Request into dev
git push -u origin feature/your-feature-name
```

**Guidelines**
- Keep branches small and short-lived (ideally merged within 1–3 days).
- One branch = one feature or one fix.
- Delete the branch after it is merged.

---

## 4. Commit Messages

Format: `<type>: <short description>` (present tense, under ~50 characters)

| Type       | Meaning                          |
|------------|----------------------------------|
| `feat`     | New feature                      |
| `fix`      | Bug fix                          |
| `refactor` | Code change without new behavior |
| `style`    | Formatting, layout tweaks        |
| `docs`     | Documentation                    |
| `chore`    | Build, config, dependencies      |

Examples:
```
feat: add Firestore sync for notes
fix: prevent crash when list is empty
chore: add Room dependency
```

---

## 5. Pull Request Rules

- All changes go through a Pull Request.
- **Target branch:** `dev` (feature branches) / `main` (release from `dev` only).
- At least **1 approval** from the other member is required before merging.
  - You cannot approve your own PR.
  - If new commits are pushed after approval, the approval is dismissed and a new review is needed.
- Review requests should be answered within **24 hours**. If you cannot review in time, let the other member know.
- The author merges the PR after approval.
- Merge method:
  - `feature/*` → `dev`: **Squash and merge**
  - `dev` → `main`: **Create a merge commit**
- Before requesting review, make sure:
  - [ ] The project builds and runs
  - [ ] No debug code or unused files are left
  - [ ] The branch is up to date with `dev`

The PR description template is in `.github/pull_request_template.md` and is filled in automatically when you open a PR.

---

## 6. Releases & Tags

When `dev` is stable at a milestone, open a PR from `dev` to `main`.
After merging, tag the release:

```bash
git checkout main
git pull origin main
git tag -a v0.1 -m "Checkpoint 1"
git push origin v0.1
```

| Tag    | Milestone        | Date  |
|--------|------------------|-------|
| `v0.1` | Checkpoint 1     | [TBD] |
| `v0.2` | Checkpoint 2     | [TBD] |
| `v1.0` | Final submission | [TBD] |

---

## 7. Avoiding Conflicts

- Let the other member know before editing shared files, such as:
  - `AndroidManifest.xml`
  - `build.gradle` / `build.gradle.kts`
  - `res/values/strings.xml`, `colors.xml`, `themes.xml`
  - Shared layout XML files
- Pull `dev` frequently and resolve conflicts early.
- If a conflict is unclear, resolve it together rather than guessing.

---

## 8. Files Not to Commit

Make sure the following are listed in `.gitignore`:

```
build/
.gradle/
local.properties
.idea/
*.iml
captures/
.DS_Store
google-services.json
```

- `google-services.json` (Firebase) is **not** stored in GitHub. Share it directly between team members.
- API keys and other secrets must never be committed.

---

## 9. GitHub Settings

- A ruleset (Settings → Rules → Rulesets) is applied to `main` and `dev`:
  - Enforcement status: **Active**
  - Bypass list: **empty** (rules apply to everyone, including the owner)
  - Restrict deletions
  - Block force pushes
  - Require a pull request before merging
    - Required approvals: **1**
    - Dismiss stale pull request approvals when new commits are pushed
    - Require conversation resolution before merging
    - Allowed merge methods: **Merge, Squash**
- Automatically delete head branches after merge: **On**