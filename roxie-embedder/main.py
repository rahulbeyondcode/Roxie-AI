import asyncio
import math
from contextlib import asynccontextmanager
from typing import Annotated

import uvicorn
from fastapi import FastAPI, HTTPException, Request
from pydantic import BaseModel, ConfigDict, StringConstraints, ValidationError
from sentence_transformers import SentenceTransformer
from starlette.concurrency import run_in_threadpool

MODEL = "BAAI/bge-large-en-v1.5"
REVISION = "d4aa6901d3a41ba39fb536a557fa166f842b0e09"
DIMENSION = 1024
MAX_BODY = 16_384


class EmbedInput(BaseModel):
    model_config = ConfigDict(extra="forbid", strict=True)
    text: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=2_000)]


def load_model():
    return SentenceTransformer(MODEL, revision=REVISION, device="cpu")


def encode(model, text):
    vector = model.encode(text).tolist()
    if len(vector) != DIMENSION or not all(math.isfinite(value) for value in vector) or not any(vector):
        raise ValueError("invalid embedding")
    return vector


@asynccontextmanager
async def lifespan(app):
    app.state.model = load_model()
    await run_in_threadpool(encode, app.state.model, "Roxie readiness check")
    app.state.inference = asyncio.Lock()
    yield


app = FastAPI(lifespan=lifespan)


@app.get("/health")
async def health():
    return {"status": "ok"}


@app.post("/embed")
async def embed(request: Request):
    if request.headers.get("content-type", "").split(";", 1)[0].lower() != "application/json":
        raise HTTPException(415, "Expected application/json.")
    payload = bytearray()
    async for chunk in request.stream():
        if len(payload) + len(chunk) > MAX_BODY:
            raise HTTPException(413, "Request body is too large.")
        payload.extend(chunk)
    try:
        data = EmbedInput.model_validate_json(payload)
    except ValidationError:
        raise HTTPException(422, "Expected one non-empty text field of at most 2,000 characters.") from None

    if request.app.state.inference.locked():
        raise HTTPException(503, "The embedder is busy. Try again.")
    async with request.app.state.inference:
        try:
            vector = await run_in_threadpool(encode, request.app.state.model, data.text)
        except (ValueError, RuntimeError):
            raise HTTPException(503, "Embedding unavailable.") from None
    return {"embedding": vector}


if __name__ == "__main__":
    uvicorn.run(app, host="127.0.0.1", port=5001)
