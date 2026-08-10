"""Convert temperatures between Celsius, Fahrenheit, and Kelvin."""

import argparse

ABSOLUTE_ZERO_C = -273.15


def celsius_to_fahrenheit(celsius: float) -> float:
    return celsius * 9 / 5 + 32


def fahrenheit_to_celsius(fahrenheit: float) -> float:
    return (fahrenheit - 32) * 5 / 9


def celsius_to_kelvin(celsius: float) -> float:
    return celsius - ABSOLUTE_ZERO_C


def kelvin_to_celsius(kelvin: float) -> float:
    return kelvin + ABSOLUTE_ZERO_C


def fahrenheit_to_kelvin(fahrenheit: float) -> float:
    return celsius_to_kelvin(fahrenheit_to_celsius(fahrenheit))


def kelvin_to_fahrenheit(kelvin: float) -> float:
    return celsius_to_fahrenheit(kelvin_to_celsius(kelvin))


UNITS = ("celsius", "fahrenheit", "kelvin")

SYMBOLS = {"celsius": "°C", "fahrenheit": "°F", "kelvin": "K"}

_CONVERSIONS = {
    ("celsius", "fahrenheit"): celsius_to_fahrenheit,
    ("celsius", "kelvin"): celsius_to_kelvin,
    ("fahrenheit", "celsius"): fahrenheit_to_celsius,
    ("fahrenheit", "kelvin"): fahrenheit_to_kelvin,
    ("kelvin", "celsius"): kelvin_to_celsius,
    ("kelvin", "fahrenheit"): kelvin_to_fahrenheit,
}


def convert(value: float, from_unit: str, to_unit: str) -> float:
    """Convert value between any two supported units."""
    from_unit = normalize_unit(from_unit)
    to_unit = normalize_unit(to_unit)
    if from_unit == to_unit:
        return value
    return _CONVERSIONS[(from_unit, to_unit)](value)


def normalize_unit(unit: str) -> str:
    """Map an abbreviation or full unit name to its canonical name."""
    key = unit.strip().lower()
    aliases = {"c": "celsius", "f": "fahrenheit", "k": "kelvin"}
    key = aliases.get(key, key)
    if key not in UNITS:
        raise ValueError(f"unknown unit: {unit}")
    return key


def _unit_arg(unit: str) -> str:
    try:
        return normalize_unit(unit)
    except ValueError as exc:
        raise argparse.ArgumentTypeError(str(exc)) from exc


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("value", type=float, help="temperature value to convert")
    parser.add_argument(
        "from_unit",
        type=_unit_arg,
        help="unit to convert from (celsius/fahrenheit/kelvin, or c/f/k)",
    )
    parser.add_argument(
        "to_unit",
        type=_unit_arg,
        help="unit to convert to (celsius/fahrenheit/kelvin, or c/f/k)",
    )
    parser.add_argument(
        "-p",
        "--precision",
        type=int,
        default=2,
        help="number of decimal places to show (default: 2)",
    )
    args = parser.parse_args(argv)

    result = convert(args.value, args.from_unit, args.to_unit)
    print(
        f"{args.value:.{args.precision}f}{SYMBOLS[args.from_unit]} = "
        f"{result:.{args.precision}f}{SYMBOLS[args.to_unit]}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
