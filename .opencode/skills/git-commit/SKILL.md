---
name: git-commit
description: 提交, commit, git commit, 提交代码, 提交改动. Use ONLY when the user asks to commit staged git changes. Must never auto-stage files. If nothing is staged, stop and tell the user there is nothing staged to commit.
---

# Git Commit

When the user asks to commit code, for example by saying "提交", "commit", or "git commit":

1. Inspect `git status --short`, `git diff --cached --stat`, `git diff --cached --name-only`, and `git log --oneline -10`.
2. Every time the user says "提交" / "commit" again, re-run those checks from scratch instead of reusing any previous result or assuming the staged set has not changed.
3. Commit only staged changes. Never auto-stage unstaged or untracked files unless the user explicitly asks for that.
4. If nothing is staged, do not commit under any circumstance.
5. If nothing is staged, stop and tell the user there is nothing staged to commit.
6. Summarize the staged change scope in plain language for yourself.
7. Write a conventional-commit subject line that matches recent repo style.
8. The entire commit message must be written in Chinese.
9. Add a multiline body with specific bullets describing the main change areas.
10. Commit directly without asking the user for message confirmation.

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

If the staged diff contains generated files mixed with hand-written changes, call that out in the final response.
