"""Generate Firebase Android client assets without committing client configuration."""
import json
import os
from pathlib import Path
import sys

PACKAGE = "sa.mosaedi.visits"

def convert(doc):
    apps = [c for c in doc["client"] if c["client_info"]["android_client_info"]["package_name"] == PACKAGE]
    if len(apps) != 1 or doc["project_info"]["project_id"] != "mosaedi-147dd":
        raise ValueError("Expected one sa.mosaedi.visits client in mosaedi-147dd")
    app = apps[0]
    web = next((c["client_id"] for c in app.get("oauth_client", []) if c["client_type"] == 3), "")
    config = dict(packageName=PACKAGE, webId=web, projectId=doc["project_info"]["project_id"],
                  applicationId=app["client_info"]["mobilesdk_app_id"], apiKey=app["api_key"][0]["current_key"])
    if not all(isinstance(v,str) and v.strip() for v in config.values()) or not web.endswith(".apps.googleusercontent.com"):
        raise ValueError("Incomplete Google sign-in configuration")
    return config

if __name__ == "__main__":
    raw = Path(sys.argv[1]).read_text(encoding="utf-8-sig") if len(sys.argv)>1 else os.getenv("GOOGLE_SERVICES_JSON")
    if not raw:
        print("::warning::Supply GOOGLE_SERVICES_JSON or add assets/auth.json during offline signing")
    else:
        config = convert(json.loads(raw))
        output = Path("models/auth.json")
        output.parent.mkdir(exist_ok=True)
        output.write_text(json.dumps(config),encoding="utf-8")
