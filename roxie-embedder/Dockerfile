FROM python:3.11.14-slim

WORKDIR /app

# Install CPU-only PyTorch first (skip CUDA libs — saves ~2GB)
RUN pip install --no-cache-dir "torch==2.10.0+cpu" --index-url https://download.pytorch.org/whl/cpu

# Copy and install remaining dependencies (CPU-only, no CUDA/nvidia packages)
COPY requirements-docker.txt .
RUN pip install --no-cache-dir -r requirements-docker.txt

COPY . .

# Prefetch the same model revision that the app uses, then run offline.
RUN python -c "from main import load_model; load_model()"
ENV HF_HUB_OFFLINE=1

EXPOSE 5001

CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "5001"]
