import pytest

from temperature_converter import celsius_to_fahrenheit, fahrenheit_to_celsius


@pytest.mark.parametrize(
    "celsius,fahrenheit",
    [(0, 32), (100, 212), (-40, -40), (37, 98.6)],
)
def test_conversions(celsius, fahrenheit):
    assert celsius_to_fahrenheit(celsius) == pytest.approx(fahrenheit)
    assert fahrenheit_to_celsius(fahrenheit) == pytest.approx(celsius)
