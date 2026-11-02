# AI Image Sorter

A desktop application that helps users organize photos and screenshots by automatically classifying image content.

> **Project status:** Planning and repository setup. The application is not implemented yet, so the setup and usage instructions below describe the intended workflow rather than a working release.

## The Problem

I often struggle to find specific photos on my phone or screenshots on my laptop, especially when I want to share an image with a friend or decide what to keep. Existing photo organization features, such as face recognition, help in some cases but do not always organize images according to their content or my preferences. This project aims to reduce the time spent manually searching and sorting images.

## How It Works (MVP)

The first version will:

1. Let the user select a folder containing photos and screenshots.
2. Find supported image files (`.jpg`, `.jpeg`, `.png`).
3. Send image paths to a Python script that uses a pretrained image classification model.
4. Group images by predicted category and **copy** them to category folders, leaving originals unchanged.
5. Display the classification and sorting results in a simple Java Swing interface.

### System Diagram

The following diagram illustrates the workflow of the AI Image Sorter, from folder selection and image scanning to AI classification, file organization, and displaying the results.

![AI Image Sorter System Diagram](docs/system-diagram.png)

## Eisenhower Matrix

The Eisenhower Matrix organizes project priorities into four categories: **DO** (essential MVP features), **SCHEDULE** (future improvements), **DELEGATE** (existing tools and libraries), and **DELETE** (features outside the project scope).

**Matrix image placeholder:** I will add my completed Eisenhower Matrix as `docs/eisenhower-matrix.png`.

<!-- Once the image has been saved in docs/, remove the comment markers around the following line:
![AI Image Sorter Eisenhower Matrix](docs/eisenhower-matrix.png)
-->

## Tech Stack

- **Java:** Main application and file management.
- **Java Swing:** Desktop user interface.
- **Java NIO:** File scanning and copying.
- **Python:** Image classification script.
- **Pillow:** Image loading and preprocessing.
- **Hugging Face Transformers:** Pretrained image classification model.
- **JSON:** Local storage of image paths, categories, and classification results.
- **Data source:** User-selected images stored locally. No external image-data API is planned for the MVP.

## Setup

**Not available yet:** These instructions will be completed and tested as the application is built. For now, you can clone the planning repository:

```bash
git clone https://github.com/Davidforiel2007/AI-Image-Sorter.git
cd AI-Image-Sorter
```

## Usage

**Planned workflow (not yet runnable):**

1. Launch AI Image Sorter.
2. Select a folder of images.
3. Click **Sort** to classify the images.
4. Review the predicted categories and resulting folders.
5. Find organized **copies** of the images in the output directory. Originals stay in place.

Actual launch commands and a tested usage example will be added when the MVP works.

## Roadmap

### MVP (Version 1.0)

- [ ] Select an image folder.
- [ ] Scan supported image files.
- [ ] Classify images using a pretrained model.
- [ ] Copy images into category folders.
- [ ] Display results in a Java Swing interface.

### Future Features (Version 2.0+)

- [ ] Search for images using natural-language descriptions.
- [ ] Support custom, user-defined AI categories.
- [ ] Detect duplicate or visually similar images.

## Development Milestones

Each milestone is intended to correspond to one meaningful Git commit:

1. Set up repository structure and planning documentation.
2. Implement image folder selection.
3. Implement image file scanning.
4. Build the Python image classification script.
5. Connect Java and Python.
6. Create category folders and copy classified images.
7. Build the Java Swing interface and show results.
8. Test error handling and finish the README and documentation.

## Project Documentation

- **Eisenhower Matrix:** See the [Eisenhower Matrix section](#eisenhower-matrix) above (image to be added).
- **System Diagram:** [View the system diagram](docs/system-diagram.png).

## Planned Folder Structure

```text
AI-Image-Sorter/
├── src/
│   ├── java/
│   └── python/
├── tests/
├── docs/
│   ├── system-diagram.png
│   └── eisenhower-matrix.png  (to be added)
├── README.md
├── requirements.txt
└── .gitignore
```

Some files and folders above will be created later as development progresses.

## Author

David Dang
