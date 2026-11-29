# AI Image Sorter

A local browser app that uses a pretrained image model to copy photos and screenshots into content-based folders.

## The Problem

Finding a particular photo or screenshot in a large, mixed folder takes time. AI Image Sorter makes a separate organized copy of the folder so the originals remain untouched.

## How It Works

Choose a folder or images in the browser. The local Flask server receives them at `127.0.0.1`, then Java scans `.jpg`, `.jpeg`, and `.png` files. A Python script loads the pretrained CLIP model and assigns each image one of nine broad categories. Java copies successfully classified files into category folders. The browser shows a category gallery and offers a ZIP download. Images that cannot be classified are skipped; originals remain in their original location. Repeated filenames receive numbered suffixes. Browser results are stored in `.runs/<run-id>/sorted` until you remove them.

![System diagram](docs/system-diagram.svg)

The model is downloaded from Hugging Face on first use and cached locally. The first run needs internet access. Later runs can use the cache offline. Classification is probabilistic; review the generated folders before relying on them.

The browser shows a short tutorial on first use. Click **Replay tutorial** in the header to see it again.

## Tech Stack

- Java 17 or newer and Java NIO for scanning and sorting; Swing remains available as an alternate desktop interface.
- Python 3.10–3.13, Pillow, Transformers, and PyTorch for image classification.
- Flask, HTML, CSS, and JavaScript for the local browser interface.
- OpenAI CLIP (`openai/clip-vit-base-patch32`) from Hugging Face for zero-shot labels.
- Local files for inputs and outputs; browser uploads go only to the loopback server on your computer, with no cloud image upload or database.

## Setup

Run these commands from a fresh terminal. Install Git, [JDK 17+](https://adoptium.net/), and [Python 3.10–3.13](https://www.python.org/downloads/) first. The JDK must include `javac`. On Windows, select the Python installer option that adds Python to PATH.

```powershell
git clone https://github.com/Davidforriel2007/AI-Image-Sorter.git
cd AI-Image-Sorter
python -m venv .venv
.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python web/app.py
```

On macOS or Linux, use the same clone and `cd` commands, then run:

```bash
python3 -m venv .venv
source .venv/bin/activate
python -m pip install -r requirements.txt
python web/app.py
```

Open **http://127.0.0.1:8765** in a desktop browser. Keep the terminal open while using the website. The server compiles the Java sorter when needed, so `java` and `javac` must be on PATH. The first image sort also downloads the CLIP model, so it takes longer than starting the website.

Click **Choose folder**, or drop JPG/PNG files onto the upload area. Click **Sort my images** to run the model. Filter the resulting gallery by category, inspect an image, or click **Download ZIP** for organized copies. Browser selections are temporarily copied into `.runs`, and the temporary input copies are removed after a successful sort. Your source images are never moved.

The local website has no fixed image-count or total-upload-size limit. Large folders still need enough free disk space for temporary uploads, sorted copies, and a ZIP if you download one; sorting can take a long time. The browser and operating system may impose their own practical limits.

For your own AI categories, enter a comma-separated list such as `cats,dogs,receipts` before sorting. These categories are added to the built-in categories, so entering only `animals` will not force every image into `animals`. Category names use lowercase letters, digits, underscores, or hyphens; spaces are not supported. Leave the field blank to use only the built-in categories.

### Optional Java desktop and command line interfaces

Compile the Java classes from the repository root:

```powershell
New-Item -ItemType Directory -Force build | Out-Null
javac -d build src/java/*.java
java -cp build App
```

The Swing window sorts a folder into a sibling folder named `<input>-sorted`.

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
- [x] Upload, preview, and sort images in a desktop browser with category filters and ZIP download.
- [x] Handle empty folders, missing input, unreadable images, and name collisions; skip images that fail classification.

### Future Features

- [ ] Search images with natural-language descriptions.
- [x] Support custom, user-defined AI categories.
- [x] Guide first-time browser users with a replayable tutorial.
- [ ] Detect duplicate or visually similar images.

## Verification

The Java smoke test uses a stand-in classifier to check scanning, copying, collisions, reruns, empty input, and missing input:

```powershell
javac -d build src/java/*.java tests/*.java
java -cp build SorterSmokeTest
```

The real CLIP path was run through Java on Windows with Python 3.13 and JDK 26, using both built-in and custom categories. The browser upload, sort, image preview, and ZIP endpoints were also checked with a sample image. The first run downloads the model, so allow extra time for that step on a fresh machine.

## Demo

Video walkthrough: pending recording. The walkthrough should show the problem, a live sort, the classification and copy code, and the roadmap in 3–4 minutes.

## Planning

The original [Eisenhower Matrix](docs/eisenhower-matrix.png) records the project priorities. The [current system diagram](docs/system-diagram.svg) reflects the implemented workflow.

## Author

David Dang
