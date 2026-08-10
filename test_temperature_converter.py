import pytest

from temperature_converter import convert, main, normalize_unit


def test_celsius_to_fahrenheit():
    assert convert(100, "c", "f") == pytest.approx(212.0)
    assert convert(-40, "c", "f") == pytest.approx(-40.0)


def test_fahrenheit_to_celsius():
    assert convert(32, "f", "c") == pytest.approx(0.0)


def test_celsius_to_kelvin():
    assert convert(0, "c", "k") == pytest.approx(273.15)


def test_kelvin_to_fahrenheit():
    assert convert(273.15, "kelvin", "Fahrenheit") == pytest.approx(32.0)


def test_same_unit_roundtrip():
    assert convert(21.5, "c", "c") == pytest.approx(21.5)


def test_unknown_unit():
    with pytest.raises(ValueError):
        normalize_unit("rankine")


def test_below_absolute_zero():
    with pytest.raises(ValueError):
        convert(-1, "k", "c")


def test_cli_all_units(capsys):
    assert main(["100", "c"]) == 0
    out = capsys.readouterr().out
    assert "212.00 Fahrenheit" in out
    assert "373.15 Kelvin" in out


def test_cli_error(capsys):
    assert main(["-500", "c", "f"]) == 1
    assert "absolute zero" in capsys.readouterr().err
