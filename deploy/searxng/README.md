# Velunara Search / SearXNG
This is an optional self-hosted backend for Velunara Search, not part of the Android browser code.

## Deploy on a Docker-capable Linux VM/LXC
1. Copy this directory to the host. Ensure Docker Engine + Compose are installed.
2. Run `cp .env.example .env` and replace the secret with output of `openssl rand -hex 32`.
3. Set `SEARXNG_BASE_URL` to your own HTTPS domain.
4. Run `docker compose up -d`.
5. Test locally: `curl -fsS 'http://127.0.0.1:8080/search?q=valencia&format=json'`.
6. Expose behind an HTTPS reverse proxy or an authenticated/private tunnel. Never expose the backend without rate limiting and access controls.
7. For the public GitHub Pages frontend to fetch JSON directly, the HTTPS proxy must permit CORS for `https://koalasan.github.io`, including GET and the Accept header. Restrict CORS to the actual origin. Public exposure needs abuse protection and rate limiting; this sample intentionally binds to localhost and is **not** a ready-made public service.
8. Open Velunara Search > Configurar motor SearXNG, enter the HTTPS base URL and test. The browser stores it locally.

SearXNG is free software, but its upstream engines may rate-limit or block automated requests. The instance is not deployed merely by committing this folder. See https://docs.searxng.org/admin/installation-docker.html for the supported upstream Compose setup (including Valkey/limiter for public instances).
