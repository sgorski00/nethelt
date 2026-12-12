"""
HTTP API of the model. `handle` takes an AWS Lambda Function URL event (payload format 2.0) and returns its response,
`serve` runs the same API as a plain HTTP server for local development.

POST /predict  {"windows": [...], "norms": {device_id: norm}, "sensitivity": "MEDIUM"}
GET  /health
Every request needs the X-Api-Key header.
"""

import base64
import hmac
import json
import logging
from http.server import BaseHTTPRequestHandler, HTTPServer

from ai_model.features import NORM_FIELDS
from ai_model.inference import predict
from ai_model.model import DEFAULT_SENSITIVITY
from ai_model.training import ModelArtifact

API_KEY_HEADER = "x-api-key"

log = logging.getLogger(__name__)


class BadRequest(ValueError):
    pass


def handle(event: dict, artifact: ModelArtifact, api_key: str) -> dict:
    headers = {name.lower(): value for name, value in (event.get("headers") or {}).items()}
    if not api_key or not hmac.compare_digest(headers.get(API_KEY_HEADER, "").encode(), api_key.encode()):
        return response(401, {"error": "Missing or wrong API key"})

    method = event.get("requestContext", {}).get("http", {}).get("method", "")
    path = event.get("rawPath", "")
    if (method, path) == ("GET", "/health"):
        return response(200, {"status": "UP", "model_version": artifact.version})
    if (method, path) != ("POST", "/predict"):
        return response(404, {"error": f"No endpoint {method} {path}"})

    try:
        windows, norms, sensitivity = parse_predict_request(event)
        results = predict(artifact, windows, norms, sensitivity)
    except (ValueError, TypeError) as error:
        return response(400, {"error": str(error)})
    return response(200, {"model_version": artifact.version, "results": results})


def parse_predict_request(event: dict) -> tuple[list[dict], dict[str, dict], str]:
    body = event.get("body") or ""
    if event.get("isBase64Encoded"):
        body = base64.b64decode(body).decode()
    try:
        request = json.loads(body)
    except json.JSONDecodeError as error:
        raise BadRequest(f"Body is not valid JSON: {error}") from error
    if not isinstance(request, dict):
        raise BadRequest("Body must be a JSON object")

    windows = request.get("windows")
    if not isinstance(windows, list) or not all(isinstance(w, dict) for w in windows):
        raise BadRequest("'windows' must be a list of objects")

    norms = request.get("norms", {})
    if not isinstance(norms, dict) or not all(isinstance(n, dict) for n in norms.values()):
        raise BadRequest("'norms' must be an object: device_id -> norm")
    for device_id, norm in norms.items():
        missing = [field for field in NORM_FIELDS if field not in norm]
        if missing:
            raise BadRequest(f"Norm of {device_id} misses {missing}")

    sensitivity = request.get("sensitivity", DEFAULT_SENSITIVITY)
    return windows, norms, sensitivity


def response(status: int, body: dict) -> dict:
    return {"statusCode": status, "headers": {"Content-Type": "application/json"}, "body": json.dumps(body)}


def serve(artifact: ModelArtifact, api_key: str, port: int) -> None:
    class RequestHandler(BaseHTTPRequestHandler):
        def do_GET(self):
            self._answer()

        def do_POST(self):
            self._answer()

        def _answer(self):
            event = {
                "rawPath": self.path,
                "headers": dict(self.headers),
                "requestContext": {"http": {"method": self.command}},
                "body": self._read_body().decode(),
            }
            try:
                result = handle(event, artifact, api_key)
            except Exception:
                log.exception("Request %s %s failed", self.command, self.path)
                result = response(500, {"error": "Internal error"})
            body = result["body"].encode()
            self.send_response(result["statusCode"])
            for name, value in result["headers"].items():
                self.send_header(name, value)
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def _read_body(self) -> bytes:
            if self.headers.get("Transfer-Encoding", "").lower() == "chunked":
                return self._read_chunked_body()
            return self.rfile.read(int(self.headers.get("Content-Length") or 0))

        def _read_chunked_body(self) -> bytes:
            chunks = []
            while size := int(self.rfile.readline().split(b";")[0], 16):
                chunks.append(self.rfile.read(size))
                self.rfile.readline()
            while self.rfile.readline() not in (b"\r\n", b"\n", b""):
                pass
            return b"".join(chunks)

    server = HTTPServer(("0.0.0.0", port), RequestHandler)
    print(f"Model {artifact.version} listening on port {port}", flush=True)
    server.serve_forever()
