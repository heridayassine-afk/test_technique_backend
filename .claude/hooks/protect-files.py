#!/usr/bin/env python3
"""Claude Code hook: protected files are never modified.

- PreToolUse (Edit|Write|MultiEdit|NotebookEdit): blocks any edit of a protected file.
- PostToolUse (Bash): a shell command can write a file in many ways (sed -i, >, python...),
  so instead of guessing from the command, check the content of the files after it ran.

The content is checked against its git blob id (sha1 of "blob <size>\\0" + content), recomputed here:
no git command and no history are needed, so it works in a full clone, a shallow clone or a plain copy.
Check an expected id with: git hash-object <path>

Exit code 2 blocks the tool call (PreToolUse) or reports the problem to Claude (PostToolUse).
"""
import hashlib
import json
import os
import sys

REFERENCE_TEST = "src/test/java/com/maiia/pro/service/ProAvailabilityServiceTest.java"
HELP = "HELP.md"
# Each protected file: blob id of its delivered content, and a revision holding that content (to restore it).
PROTECTED = {
    REFERENCE_TEST: ("e2f1f5176626452c834291c444ab96da9c70502c", "99f549f"),  # project as delivered
    HELP: ("700de5402aacd166f086c37c2a10d8a35891752b", "HEAD"),  # delivered, tracked later (Initializr .gitignore)
}

event = json.load(sys.stdin)
project = os.environ.get("CLAUDE_PROJECT_DIR") or event.get("cwd") or os.getcwd()


def real(path):
    """Absolute path with symbolic links resolved, so a link to a protected file is caught too."""
    return os.path.realpath(os.path.join(project, path))


def block(message):
    print(message, file=sys.stderr)
    sys.exit(2)


def blob_id(path):
    """Git blob id of a file's content, or None if the file does not exist."""
    try:
        with open(os.path.join(project, path), "rb") as f:
            content = f.read()
    except FileNotFoundError:
        return None
    return hashlib.sha1(b"blob %d\0" % len(content) + content).hexdigest()


if event.get("hook_event_name") == "PreToolUse":
    tool_input = event.get("tool_input", {})
    path = tool_input.get("file_path") or tool_input.get("notebook_path") or ""
    target = real(path) if path else None
    for protected in PROTECTED:
        if target == real(protected):
            block(f"Blocked: {path} is {protected}, a protected file (see CLAUDE.md, non-negotiable rules). "
                  "Put new test cases in another class; never edit HELP.md.")
    sys.exit(0)

# PostToolUse on Bash: verify the protected files still have their delivered content.
problems = []
for path, (expected, commit) in PROTECTED.items():
    actual = blob_id(path)
    if actual != expected:
        state = "was deleted" if actual is None else "was modified"
        problems.append(f"{path} {state}: restore it with git checkout {commit} -- {path} "
                        "(or from the delivered project if that commit is not in this clone)")
if problems:
    block("Protected file changed by the last command. " + " ".join(p + "." for p in problems)
          + " Then tell the user.")
sys.exit(0)
