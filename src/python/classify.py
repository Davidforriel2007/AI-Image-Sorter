"""Classify local images into a small set of useful sorting categories.

Input: one absolute image path per UTF-8 line on stdin.
Output: one category per line on stdout, in the same order.
Diagnostics go to stderr so the Java caller can distinguish them from results.
"""

import argparse
import sys
from pathlib import Path

from PIL import Image, UnidentifiedImageError
from transformers import pipeline


CATEGORIES = {
    "animals": ["a photo of an animal"],
    "food": ["a photo of food"],
    "people": [
        "a photo of people",
        "a selfie photo of a person",
        "a portrait photograph of a person",
        "a candid photo of friends",
    ],
    "nature": ["a photo of a landscape or plants"],
    "vehicles": ["a photo of a vehicle"],
    "buildings": ["a photo of a building"],
    "screenshots": [
        "a screenshot of a phone app showing buttons, icons, and text",
        "a screenshot of a computer desktop or website with a user interface",
        "a screenshot of a social media app with a person in it",
        "a screenshot of a photo gallery website",
    ],
    "documents": ["a photo of a document with text"],
    "objects": ["a photo of an everyday object"],
}


def main() -> int:
    # Java sends UTF-8 paths; Windows otherwise decodes piped stdin using its legacy code page.
    sys.stdin.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser()
    parser.add_argument("--categories", help="comma-separated categories to add to the built-in set")
    args = parser.parse_args()
    categories = {name: list(prompts) for name, prompts in CATEGORIES.items()}
    if args.categories:
        for category in args.categories.split(","):
            categories.setdefault(
                category, ["a photo of " + category.replace("_", " ").replace("-", " ")]
            )
    paths = [Path(line.rstrip("\r\n")) for line in sys.stdin]
    if not paths:
        return 0

    try:
        classifier = pipeline(
            task="zero-shot-image-classification",
            model="openai/clip-vit-base-patch32",
            device=-1,
        )
    except Exception as exc:
        print(f"Could not load the image model: {exc}", file=sys.stderr)
        return 1

    label_to_category = {
        label: category
        for category, prompts in categories.items()
        for label in prompts
    }
    labels = list(label_to_category)
    for path in paths:
        try:
            with Image.open(path) as image:
                image.load()
                predictions = classifier(image.convert("RGB"), candidate_labels=labels)
            best_label = predictions[0]["label"]
            category = label_to_category[best_label]
            print(category, flush=True)
        except (OSError, UnidentifiedImageError, ValueError) as exc:
            print(f"Could not classify {path.name}: {exc}", file=sys.stderr)
            print("unclassified", flush=True)
        except Exception as exc:
            print(f"Could not classify {path.name}: {exc}", file=sys.stderr)
            print("unclassified", flush=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
