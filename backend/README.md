# VYBE Downloader — Cloud Engine (FastAPI + yt-dlp + FFmpeg)

## Deploy to Google Cloud Run (Recommended)

1. Export this project (ZIP or GitHub) and open a terminal inside the `backend` folder.
2. Install the [Google Cloud CLI](https://cloud.google.com/sdk/docs/install) and sign in:
   ```bash
   gcloud auth login
   gcloud config set project YOUR_GCP_PROJECT_ID
   ```
3. Generate a strong API token and deploy:
   ```bash
   export VYBE_API_TOKEN="$(openssl rand -hex 24)"
   echo "Save this token for VYBE Settings: $VYBE_API_TOKEN"

   gcloud run deploy vybe-backend \
     --source . \
     --region us-central1 \
     --allow-unauthenticated \
     --memory 2Gi \
     --cpu 2 \
     --timeout 300 \
     --max-instances 1 \
     --set-env-vars "VYBE_API_TOKEN=$VYBE_API_TOKEN"
   ```
4. Copy the printed `https://vybe-backend-....run.app` **Service URL** and your `VYBE_API_TOKEN`.
5. Open **VYBE Downloader → Settings → Processing & Hybrid Engine**, paste both values, and tap **Save & Connect**.

> Note: Keep `--max-instances=1` (or attach Redis + PostgreSQL + Cloud Storage) so in-memory download/conversion job tracking stays consistent across requests.

## Quick Start (Local Development)

```bash
cd backend
cp .env.example .env
# Edit .env and set VYBE_API_TOKEN
docker compose up --build
```

On the Android Emulator, configure **Settings → Processing & Hybrid Engine → FastAPI Server URL** as:
`http://10.0.2.2:8000` (cleartext HTTP is permitted only for loopback / `10.0.2.2` in `network_security_config.xml`).
