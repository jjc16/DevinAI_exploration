import pytest

from temperature_converter import convert


def test_celsius_to_fahrenheit():
    assert convert(100, "c", "f") == pytest.approx(212)
    assert convert(-40, "c", "f") == pytest.approx(-40)


def test_fahrenheit_to_celsius():
    assert convert(32, "f", "c") == pytest.approx(0)


def test_kelvin_round_trip():
    assert convert(0, "c", "k") == pytest.approx(273.15)
    assert convert(273.15, "k", "c") == pytest.approx(0)


def test_same_unit_is_identity():
    assert convert(21.5, "f", "f") == pytest.approx(21.5)


def test_unknown_unit():
    with pytest.raises(ValueError):
        convert(0, "c", "x")
