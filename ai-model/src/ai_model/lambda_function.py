"""AWS Lambda entry point. Lambda imports this module once per container, so the model is loaded only on a cold start."""

import os

from ai_model.api import handle
from ai_model.training import load_artifact

ARTIFACT = load_artifact(os.environ["MODEL_PATH"])
API_KEY = os.environ["API_KEY"]


def handler(event, context):
    return handle(event, ARTIFACT, API_KEY)
