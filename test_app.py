from fastapi.testclient import TestClient

from app import app

client = TestClient(app)


def test_get_hello():
    response = client.get("/hello")
    assert response.status_code == 200
    assert response.json() == {"message": "Hello, World!"}
