from fastapi import FastAPI

from hello_world import hello_world

app = FastAPI(title="Hello World API")


@app.get("/hello")
def get_hello() -> dict[str, str]:
    return {"message": hello_world()}
