---
name: git-commit
description: 提交, commit, git commit, 提交代码, 提交改动. Use ONLY when the user asks to commit git changes. If there are staged files, commit only the staged ones; otherwise auto-stage all uncommitted changes and commit. Never wait for the user to git add.
---

# Git Commit

When the user asks to commit code, for example by saying "提交", "commit", or "git commit":

1. Inspect `git status --short`, `git diff --cached --stat`, `git diff --cached --name-only`, and `git log --oneline -10`.
2. If there are staged changes, commit only the staged ones.
3. If nothing is staged but there are unstaged/untracked changes, run `git add` to stage ALL uncommitted changes (modified, deleted, and untracked), then commit. Do not wait for the user to add.
4. Only if the working tree is completely clean, stop and tell the user there is nothing to commit.
5. Summarize the change scope in plain language for yourself.
6. Write a conventional-commit subject line that matches recent repo style.
7. The entire commit message must be written in Chinese.
8. Add a multiline body with specific bullets describing the main change areas.
9. Commit directly without asking the user for message confirmation.

Preferred format:

```text
type(scope): 简短总结

- 细节一
- 细节二
- 细节三
```

After committing:

1. Report the created commit hash and subject.
2. Include the final multiline commit message in the response.

If the commit contains generated files mixed with hand-written changes, call that out in the final response.
