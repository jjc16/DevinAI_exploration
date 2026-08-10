from hello_world import hello_world
from quotes_api import create_app

app = create_app()


@app.get("/hello", tags=["health"], openapi_extra={"security": []})
def get_hello() -> dict[str, str]:
    return {"message": hello_world()}
