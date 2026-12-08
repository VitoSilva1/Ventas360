#!/usr/bin/env python3
"""Render a minimal Google Cloud API Gateway v2 config for the Ventas360 web API."""

import argparse
import json
import re
from pathlib import Path
from urllib.parse import urlsplit

ROUTES = {
    "/auth/google/sign-in": ("post",),
    "/auth/logout": ("post",),
    "/products": ("get", "post"),
    "/products/{id}": ("get", "put", "delete"),
    "/sales": ("get", "post"),
    "/sales/{id}": ("get",),
    "/sales/events": ("post",),
    "/analytics/summary": ("get",),
    "/kafka-admin/cluster": ("get",),
    "/kafka-admin/topics": ("get",),
    "/kafka-admin/topics/{name}": ("get",),
    "/kafka-admin/consumer-groups": ("get",),
    "/kafka-admin/consumer-groups/{groupId}": ("get",),
    "/actuator/health": ("get",),
}
PUBLIC_OPERATIONS = {("/auth/google/sign-in", "post"), ("/actuator/health", "get")}


def render(origin: str, client_id: str) -> dict:
    parsed = urlsplit(origin)
    if (parsed.scheme != "https" or not parsed.hostname or parsed.query or parsed.fragment
            or parsed.username or parsed.password or parsed.path not in ("", "/")):
        raise ValueError("Backend origin must be a bare HTTPS origin")
    if not re.fullmatch(r"[A-Za-z0-9._-]+\.apps\.googleusercontent\.com", client_id):
        raise ValueError("Expected the public Google OAuth Web client ID, not a secret")
    paths = {}
    for path, methods in ROUTES.items():
        parameters = [{"name": p, "in": "path", "required": True, "type": "string"}
                      for p in re.findall(r"\{(\w+)\}", path)]
        paths[path] = {}
        if parameters:
            paths[path]["parameters"] = parameters
        for method in methods:
            ident = re.sub(r"[^a-zA-Z0-9]+", "_", path).strip("_")
            op = {
                "operationId": f"{method}_{ident}",
                "responses": {"200": {"description": "Backend response"}},
            }
            if (path, method) in PUBLIC_OPERATIONS:
                op["security"] = []
            paths[path][method] = op
    return {
        "swagger": "2.0",
        "info": {"title": "Ventas360 EFT", "version": "1.0.0"},
        "schemes": ["https"],
        "x-google-allow": "configured",
        "x-google-backend": {
            "address": origin.rstrip("/") + "/_eft_backend",
            "path_translation": "APPEND_PATH_TO_ADDRESS",
            "disable_auth": True,
        },
        "securityDefinitions": {
            "google_id_token": {
                "type": "oauth2",
                "flow": "implicit",
                "authorizationUrl": "",
                "x-google-issuer": "https://accounts.google.com",
                "x-google-jwks_uri": "https://www.googleapis.com/oauth2/v3/certs",
                "x-google-audiences": client_id,
            }
        },
        "security": [{"google_id_token": []}],
        "paths": paths,
    }


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--origin", required=True)
    parser.add_argument("--client-id", required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    try:
        spec = render(args.origin, args.client_id)
    except ValueError as err:
        parser.error(str(err))
    args.output.write_text(json.dumps(spec, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
