# OMEN SSO orchestrator

Python 3.11+, GitHub CLI and Codex CLI. No OpenAI API key required: use managed ChatGPT login, subject to account eligibility and limits. Run under a dedicated unprivileged account, with a separate clean checkout and no production credentials.

    codex login
    gh auth login
    cp Agent/.env.example Agent/.env
    chmod 600 Agent/.env
    python3 -m unittest discover -s Agent

Set the webhook secret in the private file. Configure a GitHub workflow_run webhook through an approved HTTPS reverse proxy to the loopback listener:

    python3 Agent/agent.py --db "$HOME/omen-agent.sqlite" serve

Run one review iteration after synchronizing the dedicated checkout to the expected revision:

    python3 Agent/agent.py --db "$HOME/omen-agent.sqlite" once --checkout /path/to/clean/checkout --goal OMEN-CLIENT-003 --required server-tests.yml client-tests.yml integration-tests.yml

Select only workflows actually triggered by the revision. The worker requires completed runs and matching published reports. It uses Codex app-server managed ChatGPT authentication and a read-only sandbox; no automatic commits or pushes. Inspect stored thread/turn IDs with the status subcommand and review the session in Codex. Interrupted jobs require operator review. No host service or webhook is installed by this code.

Next: verify live authentication and protocol compatibility, automatic workflow discovery, supervised worker loop, isolated writable worktrees, explicit push authorization, iteration limits and end-to-end tests. Never run this under an account with production credentials.

Reference: https://developers.openai.com/codex/app-server/
