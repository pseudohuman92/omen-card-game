# OMEN autonomous agent — initial safety-gated service

Python 3.11+. This initial implementation receives signed GitHub workflow_run completion events, deduplicates revisions in SQLite, verifies explicitly required published reports and requests a bounded engineering proposal from the OpenAI Responses API. It does not yet edit, execute model-generated commands, commit, push or automatically invoke the worker. No service is installed or enabled by this commit.

Install in a dedicated unprivileged environment:

    python3 -m venv .venv
    .venv/bin/pip install -r Agent/requirements.txt
    .venv/bin/python -m unittest discover -s Agent -p 'test_*.py'

Copy the configuration template and fill in literal values (no quotes, shell expansion or export statements):

    cp Agent/.env.example Agent/.env
    chmod 600 Agent/.env

Set OMEN_WEBHOOK_SECRET (random 32+ characters), OMEN_GITHUB_TOKEN (read-only repository contents), OPENAI_API_KEY and OMEN_OPENAI_MODEL in that private file, never in Git. The agent loads Agent/.env by default, or accepts --env-file /private/path before the subcommand. File values override inherited values; status does not require credentials. Keep alternative secret files outside the checkout. Use a private database path outside the checkout. Start the loopback receiver:

    .venv/bin/python Agent/agent.py --db /private/omen-agent.sqlite serve

Configure a separately approved HTTPS reverse proxy and GitHub repository webhook for workflow run events, using the same secret. Do not expose the development HTTP server directly. After publication, invoke one worker iteration:

    .venv/bin/python Agent/agent.py --db /private/omen-agent.sqlite once --goal OMEN-CLIENT-003 --required server graphical integration

    .venv/bin/python Agent/agent.py --db /private/omen-agent.sqlite status

Choose required reports according to the actual push impact; do not require skipped workflows. Manual headless policy remains unchanged. Missing/stale reports wait; superseded revisions are not processed. A failed API request blocks the job rather than retrying spending automatically. An interrupted running job requires operator review. The proposal is stored locally for review. API charges are separate from ChatGPT. No daily dollar cap is implemented yet.

Next milestones: automatic expected-workflow discovery and publication job verification, authenticated completion relay if needed, supervised worker loop, isolated patch tools and tests, explicit write authorization, budget accounting, pause/stop controls, deployment-path denylist and end-to-end dry run. Do not enable autonomous writes before these are verified.
