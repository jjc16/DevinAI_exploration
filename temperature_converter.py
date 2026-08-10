"""Convert temperatures between Celsius, Fahrenheit, and Kelvin."""

import argparse
import sys

UNITS = {
    "c": "Celsius",
    "f": "Fahrenheit",
    "k": "Kelvin",
}

ABSOLUTE_ZERO = {"c": -273.15, "f": -459.67, "k": 0.0}


def normalize_unit(unit: str) -> str:
    key = unit.strip().lower()
    aliases = {
        "c": "c",
        "celsius": "c",
        "f": "f",
        "fahrenheit": "f",
        "k": "k",
        "kelvin": "k",
    }
    if key not in aliases:
        raise ValueError(f"Unknown temperature unit: {unit!r}")
    return aliases[key]


def to_celsius(value: float, unit: str) -> float:
    unit = normalize_unit(unit)
    if unit == "c":
        return value
    if unit == "f":
        return (value - 32.0) * 5.0 / 9.0
    return value - 273.15


def from_celsius(celsius: float, unit: str) -> float:
    unit = normalize_unit(unit)
    if unit == "c":
        return celsius
    if unit == "f":
        return celsius * 9.0 / 5.0 + 32.0
    return celsius + 273.15


def convert(value: float, source: str, target: str) -> float:
    source = normalize_unit(source)
    if value < ABSOLUTE_ZERO[source]:
        raise ValueError(
            f"{value} {UNITS[source]} is below absolute zero "
            f"({ABSOLUTE_ZERO[source]} {UNITS[source]})"
        )
    return from_celsius(to_celsius(value, source), target)


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("value", type=float, help="temperature value to convert")
    parser.add_argument(
        "source", help="unit of the value: c/celsius, f/fahrenheit, or k/kelvin"
    )
    parser.add_argument(
        "target",
        nargs="?",
        help="unit to convert to; omit to show all other units",
    )
    parser.add_argument(
        "-p",
        "--precision",
        type=int,
        default=2,
        help="number of decimal places to display (default: 2)",
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    try:
        source = normalize_unit(args.source)
        targets = [normalize_unit(args.target)] if args.target else [
            unit for unit in UNITS if unit != source
        ]
        for target in targets:
            result = convert(args.value, source, target)
            print(
                f"{args.value:.{args.precision}f} {UNITS[source]} = "
                f"{result:.{args.precision}f} {UNITS[target]}"
            )
    except ValueError as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
