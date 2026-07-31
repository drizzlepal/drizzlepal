---
name: confirm-commit-message
description: git commit with detailed multiline commit message, conventional commit body, auto commit staged changes. Use ONLY when the user asks the agent to create a git commit and wants the agent to choose the final detailed commit message and commit directly.
---

# Auto Commit With Detailed Message

When the user asks for a git commit and wants the agent to handle the final commit message:

1. Inspect `git status --short`, `git diff --cached --stat`, `git diff --cached --name-only`, and `git log --oneline -10`.
2. Summarize the staged change scope in plain language for yourself.
3. Write a conventional-commit subject line that matches recent repo style.
4. The entire commit message must be written in Chinese.
5. Add a multiline body with specific bullets describing the main change areas.
6. Commit directly without asking the user for message confirmation.

Preferred format:

```text
type(scope): short summary

- detail one
- detail two
- detail three
```

After committing:

1. Report the created commit hash and subject.
2. Include the final multiline commit message in the response.

If the staged diff contains generated files mixed with hand-written changes, call that out before asking for confirmation.
