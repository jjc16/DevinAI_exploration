import pytest

from temperature_converter import (
    celsius_to_fahrenheit,
    celsius_to_kelvin,
    convert,
    fahrenheit_to_celsius,
    fahrenheit_to_kelvin,
    kelvin_to_celsius,
    kelvin_to_fahrenheit,
    main,
    normalize_unit,
)


def test_celsius_conversions():
    assert celsius_to_fahrenheit(100) == pytest.approx(212)
    assert celsius_to_kelvin(0) == pytest.approx(273.15)


def test_fahrenheit_conversions():
    assert fahrenheit_to_celsius(32) == pytest.approx(0)
    assert fahrenheit_to_kelvin(-40) == pytest.approx(233.15)


def test_kelvin_conversions():
    assert kelvin_to_celsius(273.15) == pytest.approx(0)
    assert kelvin_to_fahrenheit(0) == pytest.approx(-459.67)


def test_convert_same_unit_and_aliases():
    assert convert(21.5, "c", "celsius") == pytest.approx(21.5)
    assert convert(-40, "F", "c") == pytest.approx(-40)


def test_normalize_unit_rejects_unknown():
    with pytest.raises(ValueError):
        normalize_unit("rankine")


def test_cli(capsys):
    assert main(["100", "c", "f"]) == 0
    assert capsys.readouterr().out.strip() == "100.00°C = 212.00°F"


def test_cli_precision(capsys):
    main(["0", "k", "f", "--precision", "1"])
    assert capsys.readouterr().out.strip() == "0.0K = -459.7°F"
