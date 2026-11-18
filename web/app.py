"""Local browser interface for the Java/Python image sorter."""

import re
import shutil
import subprocess
import sys
import threading
import uuid
import zipfile
from pathlib import Path, PurePosixPath
from urllib.parse import quote

from flask import Flask, jsonify, render_template, request, send_file, send_from_directory


ROOT = Path(__file__).resolve().parents[1]
RUNS = ROOT / ".runs"
BUILD = ROOT / "build"
SOURCES = sorted((ROOT / "src" / "java").glob("*.java"))
ALLOWED = {".jpg", ".jpeg", ".png"}
compile_lock = threading.Lock()

app = Flask(__name__)
# The server runs only on localhost. Let available storage, rather than an
# arbitrary multipart size or part count, determine how large a folder can be.
app.config["MAX_CONTENT_LENGTH"] = None
app.config["MAX_FORM_PARTS"] = None


def prepare_java():
    """Compile when needed so a fresh checkout can launch the browser app directly."""
    with compile_lock:
        class_file = BUILD / "App.class"
        if class_file.exists() and all(class_file.stat().st_mtime >= source.stat().st_mtime for source in SOURCES):
            return
        BUILD.mkdir(exist_ok=True)
        try:
            result = subprocess.run(
                ["javac", "-d", str(BUILD), *(str(source) for source in SOURCES)],
                cwd=ROOT, capture_output=True, text=True, timeout=60, check=False,
            )
        except (OSError, subprocess.TimeoutExpired) as exc:
            raise RuntimeError(f"Could not start Java compiler: {exc}") from exc
        if result.returncode:
            raise RuntimeError(f"Java compilation failed: {result.stderr.strip()}")


def safe_relative_name(name):
    """Preserve folder structure without allowing uploads outside this run."""
    name = name.replace("\\", "/")
    path = PurePosixPath(name)
    if not name or path.is_absolute() or any(part in {"", ".", ".."} or ":" in part for part in path.parts):
        raise ValueError("An image has an invalid filename.")
    if path.suffix.lower() not in ALLOWED:
        raise ValueError("Only JPG and PNG images are supported.")
    return Path(*path.parts)


def valid_run_id(run_id):
    return bool(re.fullmatch(r"[0-9a-f]{32}", run_id))


@app.get("/")
def home():
    return render_template("index.html")


@app.post("/api/sort")
def sort_images():
    uploads = request.files.getlist("images")
    if not uploads:
        return jsonify(error="Choose a folder or images to sort first."), 400

    category_text = request.form.get("categories", "").strip().lower()
    categories = [part.strip() for part in category_text.split(",")] if category_text else []
    if categories and (len(categories) > 20 or len(set(categories)) != len(categories)
                       or any(not re.fullmatch(r"[a-z][a-z0-9_-]{0,30}", part) for part in categories)):
        return jsonify(error="Use up to 20 unique category names with letters, digits, _ or - (no spaces)."), 400

    run_id = uuid.uuid4().hex
    run_root = RUNS / run_id
    input_dir = run_root / "input"
    output_dir = run_root / "sorted"
    input_dir.mkdir(parents=True)

    try:
        for upload in uploads:
            relative = safe_relative_name(upload.filename)
            destination = input_dir / relative
            destination.parent.mkdir(parents=True, exist_ok=True)
            if destination.exists():
                raise ValueError(f"Duplicate image path: {relative}")
            upload.save(destination)

        prepare_java()
        command = ["java", "-cp", str(BUILD), "App", str(input_dir), str(output_dir),
                   sys.executable]
        if categories:
            command.append(",".join(categories))
        try:
            result = subprocess.run(command, cwd=ROOT, capture_output=True, text=True,
                                    check=False)
        except OSError as exc:
            raise RuntimeError(f"Could not start Java: {exc}") from exc
        if result.returncode:
            raise RuntimeError(result.stderr.strip() or "Sorting failed. Check Java and Python setup.")

        output_dir.mkdir(exist_ok=True)
        items = []
        if output_dir.exists():
            for image in sorted(output_dir.glob("*/*")):
                if image.is_file():
                    items.append({
                        "name": image.name,
                        "category": image.parent.name,
                        "url": f"/api/runs/{run_id}/files/{image.parent.name}/{quote(image.name)}",
                    })
        counts = {category: sum(item["category"] == category for item in items)
                  for category in sorted({item["category"] for item in items})}
        shutil.rmtree(input_dir)
        return jsonify(runId=run_id, found=len(uploads), copied=len(items),
                       skipped=len(uploads) - len(items), categories=counts,
                       items=items, outputPath=str(output_dir),
                       downloadUrl=f"/api/runs/{run_id}/download")
    except (ValueError, RuntimeError) as exc:
        shutil.rmtree(run_root, ignore_errors=True)
        return jsonify(error=str(exc)), 400
    except Exception:
        shutil.rmtree(run_root, ignore_errors=True)
        app.logger.exception("Unexpected sorting failure")
        return jsonify(error="Sorting failed unexpectedly. Check the server terminal."), 500


@app.get("/api/runs/<run_id>/files/<category>/<path:filename>")
def sorted_file(run_id, category, filename):
    if not valid_run_id(run_id) or not re.fullmatch(r"[a-z][a-z0-9_-]{0,30}", category):
        return jsonify(error="Not found"), 404
    return send_from_directory(RUNS / run_id / "sorted" / category, filename)


@app.get("/api/runs/<run_id>/download")
def download(run_id):
    if not valid_run_id(run_id):
        return jsonify(error="Not found"), 404
    output_dir = RUNS / run_id / "sorted"
    if not output_dir.is_dir():
        return jsonify(error="Not found"), 404
    archive = RUNS / run_id / "sorted-images.zip"
    if not archive.exists():
        with zipfile.ZipFile(archive, "w", compression=zipfile.ZIP_DEFLATED) as bundle:
            for image in output_dir.glob("*/*"):
                if image.is_file():
                    bundle.write(image, image.relative_to(output_dir))
    return send_file(archive, as_attachment=True, download_name="sorted-images.zip")


@app.errorhandler(413)
def too_large(_error):
    return jsonify(error="The server could not accept this upload. Check available disk space and try again."), 413


if __name__ == "__main__":
    print("AI Image Sorter is ready at http://127.0.0.1:8765", flush=True)
    app.run(host="127.0.0.1", port=8765, debug=False)
