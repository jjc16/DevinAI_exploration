"""Convert temperatures between Celsius and Fahrenheit."""

import argparse


def celsius_to_fahrenheit(celsius: float) -> float:
    return celsius * 9 / 5 + 32


def fahrenheit_to_celsius(fahrenheit: float) -> float:
    return (fahrenheit - 32) * 5 / 9


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("value", type=float, help="temperature value to convert")
    parser.add_argument(
        "unit",
        choices=["c", "f"],
        type=str.lower,
        help="unit of the given value: 'c' for Celsius, 'f' for Fahrenheit",
    )
    args = parser.parse_args()

    if args.unit == "c":
        print(f"{args.value:g}°C = {celsius_to_fahrenheit(args.value):g}°F")
    else:
        print(f"{args.value:g}°F = {fahrenheit_to_celsius(args.value):g}°C")


if __name__ == "__main__":
    main()
