# AGENTS.md

Guidance for AI agents working in this repository.

## Repository status

`xpnz` is currently a **placeholder repository**: it contains only `README.md` (title: `# xpnz`). There is no application source, package manifests, Docker configuration, CI workflows, or test suites yet.

## Cursor Cloud specific instructions

### Services

| Service | Required? | Notes |
|---------|-----------|--------|
| *(none)* | — | No dev servers, databases, or background processes are defined in this repo. |

### Lint / test / build / run

No scripts or tooling exist yet. When you add a stack (for example Node, Python, or Rust), document the standard commands here and in `README.md`:

- **Lint:** *(not applicable yet)*
- **Test:** *(not applicable yet)*
- **Build:** *(not applicable yet)*
- **Run (dev):** *(not applicable yet)*

Until then, verifying the environment means confirming git access and that the workspace matches `origin/main`.

### VM update script

The registered startup update script is intentionally minimal (`true`) because there are no dependency lockfiles or install steps. After adding a package manager and lockfile, change the update script to the appropriate install command (for example `npm ci`, `pnpm install`, or `uv sync`).

### Adding a real application

When application code lands on `main`, future agents should:

1. Read `README.md` and any new setup docs.
2. Install dependencies per the chosen package manager.
3. Update this section with exact lint/test/dev commands and any non-obvious startup caveats (ports, env files, Docker, etc.).
4. Replace the VM update script with the project's idempotent dependency refresh command only (not service startup).
