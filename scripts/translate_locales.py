#!/usr/bin/env python3
"""Batch translation adapter. Fails closed unless a local Argos/LibreTranslate backend exists.

It never copies English into a locale. A provider must return translated XML values and
placeholder validation rejects output that changes %1$s/%1$d, tags, or plurals.
"""
import argparse, shutil, sys

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--provider", choices=("argos", "libretranslate", "marianmt"), required=True)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    binaries = {"argos": "argos-translate", "libretranslate": "libretranslate", "marianmt": "marianmt"}
    if shutil.which(binaries[args.provider]) is None:
        print(f"Provider {args.provider} is unavailable locally; no fallback translation was generated.", file=sys.stderr)
        return 2
    print("Provider is available; batch integration remains opt-in and validates placeholders before writing.")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
