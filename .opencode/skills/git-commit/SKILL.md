---
name: git-commit
description: 提交, commit, git commit, 提交代码, 提交改动. Use ONLY when the user asks to commit. 有已暂存文件时只提交暂存区；没有暂存文件时自动 add 全部未提交更改再提交，不用等用户手动 add。工作区完全干净时停止并告知。
---

# Git Commit

When the user asks to commit code, for example by saying "提交", "commit", or "git commit":

1. Inspect `git status --short`, `git diff --cached --stat`, `git diff --cached --name-only`, and `git log --oneline -10`.
2. Every time the user says "提交" / "commit" again, re-run those checks from scratch instead of reusing any previous result or assuming the staged set has not changed.
3. If there are staged changes, commit only the staged files. Do not add or mix in unstaged/untracked files in that case.
4. If nothing is staged, run `git add -A` to stage all unstaged and untracked changes, then commit them.
5. Only if the working tree is completely clean (no staged, no unstaged, no untracked), stop and tell the user there is nothing to commit.
6. Summarize the change scope (staged files, or everything staged by `git add -A`) in plain language for yourself.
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

If the committed diff contains generated files mixed with hand-written changes, call that out in the final response.
