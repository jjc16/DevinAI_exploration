# DevinAI_exploration

A minimal FastAPI service that exposes the `hello_world` function over HTTP.

## Endpoint

| Method | Path     | Response                          |
|--------|----------|-----------------------------------|
| GET    | `/hello` | `{"message": "Hello, World!"}`    |

Interactive API docs are available at `/docs` (Swagger UI) once the server is running.

## Prerequisites

- Python 3.10+
- `git`

## Clone

```bash
git clone https://github.com/jjc16/DevinAI_exploration.git
cd DevinAI_exploration
```

## Set up

Create a virtual environment and install dependencies:

```bash
python3 -m venv .venv
source .venv/bin/activate        # Windows: .venv\Scripts\activate
pip install -r requirements.txt
```

## Run the server locally

```bash
./run_server.sh
```

This starts the server on `http://127.0.0.1:8000` and verifies it is operable.
Then open http://127.0.0.1:8000/hello in your browser (or the docs at
http://127.0.0.1:8000/docs). Press `Ctrl+C` to stop.

You can override the host/port:

```bash
HOST=0.0.0.0 PORT=9000 ./run_server.sh
```

To run the server directly with uvicorn instead:

```bash
uvicorn app:app --host 127.0.0.1 --port 8000
```

## TypeScript hello world

`hello_world.ts` prints `hello world blueberry`. Compile and run it with Node 18+:

```bash
npx -y -p typescript tsc --strict --outDir dist hello_world.ts
node dist/hello_world.js
```

## Temperature converter

`temperature_converter.py` converts between Celsius, Fahrenheit, and Kelvin:

```bash
python temperature_converter.py 98.6 f c    # 98.60 Fahrenheit = 37.00 Celsius
python temperature_converter.py 100 c       # converts to all other units
python temperature_converter.py 0 c k -p 3  # control decimal places
```

Units accept `c`/`celsius`, `f`/`fahrenheit`, `k`/`kelvin` (case-insensitive).
Values below absolute zero are rejected.

## Test it

Quick check with `curl` while the server is running:

```bash
curl http://127.0.0.1:8000/hello
# {"message":"Hello, World!"}
```

Run the full test suite (spins up the server, tests the GET call, runs the unit
tests, then spins the server down):

```bash
./run_tests.sh
```

Or run just the unit tests:

```bash
python -m pytest
```
