# Deploying EduAssess on AWS EC2 with Docker

Everything (Eureka, API Gateway, User, Exam, Submission, Evaluation and AI services, plus the frontend) runs as containers from `docker-compose.yml`. Only port 80 is public: nginx serves the website and forwards `/user`, `/exam`, `/api` to the gateway on Docker's private network. The database stays on Supabase.

## 1. Launch the instance

| Setting | Value |
|---|---|
| AMI | Ubuntu Server 24.04 LTS (x86_64) |
| Type | **t3.medium** (2 vCPU, 4 GB) or larger. Seven JVMs do not fit in 1–2 GB. |
| Storage | 20 GB gp3 |
| Security group, inbound | SSH 22 from **your IP only**; HTTP 80 from anywhere |

Do not open 8001, 8082, 9004, 9005, 9006, 9090 or 8761. Nothing listens on them publicly anyway.

## 2. Install Docker

```bash
ssh -i your-key.pem ubuntu@<EC2_PUBLIC_IP>

curl -fsSL https://get.docker.com | sudo sh        # Docker Engine + compose + buildx
sudo usermod -aG docker ubuntu && newgrp docker

# 2 GB swap so the Maven builds don't run out of memory
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile && sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

## 3. Get the code and set secrets

```bash
git clone https://github.com/SHASHIR-bit/SOAA-S05-TEAM21.git
cd SOAA-S05-TEAM21
git checkout main          # or the branch you deploy

cp .env.example .env
nano .env                  # set GEMINI_API_KEY; optionally DB credentials and JWT_SECRET
```

`.env` is git-ignored. Anything you leave out falls back to the service's `application.properties`.

## 4. Build and start

```bash
docker compose up -d --build      # first build takes ~10 minutes on a t3.medium
docker compose ps                 # all 8 containers should be "running"
```

Services register with Eureka within about a minute. Then open `http://<EC2_PUBLIC_IP>/`. The sign-in page shows "Gateway online" when everything is up.

## 5. Day-to-day

| Task | Command |
|---|---|
| Logs of one service | `docker compose logs -f exam-service` |
| Deploy new code | `git pull && docker compose up -d --build` |
| Restart one service | `docker compose restart ai-service` |
| Stop everything | `docker compose down` |
| Eureka dashboard | from your laptop: `ssh -L 8761:localhost:8761 -i your-key.pem ubuntu@<EC2_PUBLIC_IP>`, then open http://localhost:8761 |
| Free disk from old images | `docker image prune -f` |

Containers restart automatically after a crash or an instance reboot (`restart: unless-stopped`).

## Notes

- **Supabase connections.** Each service keeps at most 3 database connections, so the whole stack uses about 12. Don't run the stack locally and on EC2 against the same database at the same time.
- **Secrets.** The Supabase password and JWT secret are still committed in `application.properties`. Rotate them and put the new values in `.env` (`SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET`).
- **HTTPS.** Port 80 is plain HTTP, so passwords and tokens travel unencrypted. For anything beyond a demo, put the instance behind an AWS Application Load Balancer with an ACM certificate, or add Certbot to the nginx container.
- **Elastic IP.** The public IP changes when the instance stops. Attach an Elastic IP if you need a fixed address.
