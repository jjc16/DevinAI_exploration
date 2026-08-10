#!/usr/bin/env python3
"""Convert temperatures between Celsius, Fahrenheit, and Kelvin."""

import argparse

ABSOLUTE_ZERO_C = -273.15
UNITS = ("c", "f", "k")


def celsius_to_fahrenheit(celsius: float) -> float:
    return celsius * 9 / 5 + 32


def fahrenheit_to_celsius(fahrenheit: float) -> float:
    return (fahrenheit - 32) * 5 / 9


def celsius_to_kelvin(celsius: float) -> float:
    return celsius - ABSOLUTE_ZERO_C


def kelvin_to_celsius(kelvin: float) -> float:
    return kelvin + ABSOLUTE_ZERO_C


def to_celsius(value: float, unit: str) -> float:
    unit = unit.lower()
    if unit == "c":
        return value
    if unit == "f":
        return fahrenheit_to_celsius(value)
    if unit == "k":
        return kelvin_to_celsius(value)
    raise ValueError(f"Unknown unit: {unit!r}")


def from_celsius(celsius: float, unit: str) -> float:
    unit = unit.lower()
    if unit == "c":
        return celsius
    if unit == "f":
        return celsius_to_fahrenheit(celsius)
    if unit == "k":
        return celsius_to_kelvin(celsius)
    raise ValueError(f"Unknown unit: {unit!r}")


def convert(value: float, from_unit: str, to_unit: str) -> float:
    return from_celsius(to_celsius(value, from_unit), to_unit)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("value", type=float, help="temperature value to convert")
    parser.add_argument("from_unit", choices=UNITS, help="unit of the input value")
    parser.add_argument("to_unit", choices=UNITS, help="unit to convert to")
    args = parser.parse_args()

    result = convert(args.value, args.from_unit, args.to_unit)
    print(f"{result:.2f}{args.to_unit.upper()}")


if __name__ == "__main__":
    main()
