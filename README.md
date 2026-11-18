# AI Image Sorter

A Java desktop app that uses a pretrained image model to copy photos and screenshots into content-based folders.

## The Problem

Finding a particular photo or screenshot in a large, mixed folder takes time. AI Image Sorter makes a separate organized copy of the folder so the originals remain untouched.

## How It Works

Choose a folder in the Swing app or pass folders on the command line. Java scans it recursively for `.jpg`, `.jpeg`, and `.png` files. A Python script loads the pretrained CLIP model and assigns each image one of nine broad categories. Java copies successfully classified files into category folders and reports the total. Images that cannot be classified are skipped and remain in the original folder; no `unclassified` folder is created. Repeated filenames receive numbered suffixes. The default desktop output is a sibling folder named `<input>-sorted`.

![System diagram](docs/system-diagram.svg)

The model is downloaded from Hugging Face on first use and cached locally. The first run needs internet access. Later runs can use the cache offline. Classification is probabilistic; review the generated folders before relying on them.

## Tech Stack

- Java 17 or newer, Swing, and Java NIO for the app and file operations.
- Python 3.10–3.13, Pillow, Transformers, and PyTorch for image classification.
- OpenAI CLIP (`openai/clip-vit-base-patch32`) from Hugging Face for zero-shot labels.
- Local files for inputs and outputs; no database or image upload.

## Setup

Run these commands from a fresh terminal. Install [JDK 17+](https://adoptium.net/) and [Python 3.10–3.13](https://www.python.org/downloads/) first. On Windows, select the Python installer option that adds Python to PATH.

```powershell
git clone https://github.com/Davidforiel2007/AI-Image-Sorter.git
cd AI-Image-Sorter
python -m venv .venv
.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
New-Item -ItemType Directory -Force build | Out-Null
javac -d build src/java/*.java
java -cp build App
```

On macOS or Linux, activate the environment with `source .venv/bin/activate`, create `build` with `mkdir -p build`, and compile with `javac -d build src/java/*.java`.

In the window, click **Choose Folder** and then **Sort Images**. The status box shows the count and output path. Leave the terminal in the repository root while the app is open; it uses `src/python/classify.py` from there.

For your own AI categories, enter a comma-separated list such as `cats,dogs,receipts` before sorting. Category names use lowercase letters, digits, underscores, or hyphens; spaces are not supported. The model compares every image against the categories you supply, so include all categories you want to use. Leave the field blank for the built-in categories.

For command line use:

```powershell
java -cp build App "C:\path\to\photos" "C:\path\to\sorted-photos"
```

Example output for two valid images might be:

```text
Found 2 images; copied 2 to C:\path\to\sorted-photos; skipped 0 because classification failed.
```

The resulting folder might contain `animals/dog.jpg` and `nature/park.png`; the exact categories depend on model predictions. For an empty folder, the app reports `Found 0 images; copied 0 ...` without creating output. A missing folder or unavailable model produces an error message instead of silently copying files.

If the virtual environment's Python executable is not named `python`, the command line accepts it as a third argument. The desktop app expects `python` on PATH.

To use custom categories from the command line, pass the Python command and then the category list:

```powershell
java -cp build App "C:\path\to\photos" "C:\path\to\sorted-photos" python "cats,dogs,receipts"
```

## Roadmap

### MVP

- [x] Select an image folder in Swing.
- [x] Scan supported image files recursively.
- [x] Classify images with a pretrained model.
- [x] Copy images into category folders without changing originals.
- [x] Display counts and output location in Swing.
- [x] Handle empty folders, missing input, unreadable images, and name collisions; skip images that fail classification.

### Future Features

- [ ] Search images with natural-language descriptions.
- [x] Support custom, user-defined AI categories.
- [ ] Detect duplicate or visually similar images.

## Verification

The Java smoke test uses a stand-in classifier to check scanning, copying, collisions, reruns, empty input, and missing input:

```powershell
javac -d build src/java/*.java tests/*.java
java -cp build SorterSmokeTest
```

The real CLIP path was also run through the Java command line on Windows with Python 3.13 and JDK 26, using both built-in and custom categories. The first run downloads the model, so allow extra time for that step on a fresh machine.

## Demo

Video walkthrough: pending recording. The walkthrough should show the problem, a live sort, the classification and copy code, and the roadmap in 3–4 minutes.

## Planning

The original [Eisenhower Matrix](docs/eisenhower-matrix.png) records the project priorities. The [current system diagram](docs/system-diagram.svg) reflects the implemented workflow.

## Author

David Dang
