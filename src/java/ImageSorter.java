import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

/** Scans, classifies, and copies images while preserving the source folder. */
public final class ImageSorter {
    private static final Set<String> EXTENSIONS = Set.of("jpg", "jpeg", "png");
    private static final Set<String> CATEGORIES = Set.of(
            "animals", "food", "people", "nature", "vehicles", "buildings",
            "screenshots", "documents", "objects");

    public static final class Result {
        public final int found;
        public final int copied;
        public final int skipped;
        public final Path output;

        Result(int found, int copied, int skipped, Path output) {
            this.found = found;
            this.copied = copied;
            this.skipped = skipped;
            this.output = output;
        }

        @Override
        public String toString() {
            return "Found " + found + " images; copied " + copied + " to " + output
                    + "; skipped " + skipped + " because classification failed.";
        }
    }

    private ImageSorter() {}

    public static Result sort(Path input, Path output, String python, Path script)
            throws IOException, InterruptedException {
        return sort(input, output, python, script, List.of());
    }

    public static Result sort(Path input, Path output, String python, Path script,
            List<String> customCategories) throws IOException, InterruptedException {
        input = input.toAbsolutePath().normalize();
        output = output.toAbsolutePath().normalize();
        if (!Files.isDirectory(input)) {
            throw new IOException("Input folder does not exist: " + input);
        }
        if (!Files.isRegularFile(script)) {
            throw new IOException("Classifier script does not exist: " + script);
        }
        if (output.equals(input)) {
            throw new IOException("Output folder must differ from input folder.");
        }
        for (String category : customCategories) {
            if (!category.matches("[a-z][a-z0-9_-]{0,30}")) {
                throw new IOException("Categories must be lowercase words (letters, digits, _ or -): " + category);
            }
        }
        if (customCategories.size() > 20 || customCategories.stream().distinct().count() != customCategories.size()) {
            throw new IOException("Use at most 20 distinct categories.");
        }

        final Path excludedOutput = output;
        List<Path> images;
        try (Stream<Path> files = Files.walk(input)) {
            images = files.filter(path -> !path.startsWith(excludedOutput))
                    .filter(Files::isRegularFile)
                    .filter(ImageSorter::isSupported)
                    .sorted()
                    .toList();
        }
        if (images.isEmpty()) {
            return new Result(0, 0, 0, output);
        }

        List<String> command = new ArrayList<>(List.of(python, script.toAbsolutePath().toString()));
        if (!customCategories.isEmpty()) {
            command.add("--categories=" + String.join(",", customCategories));
        }
        ProcessBuilder builder = new ProcessBuilder(command);
        Path errors = Files.createTempFile("image-sorter-errors-", ".txt");
        builder.redirectError(errors.toFile());
        List<String> categories = new ArrayList<>();
        try {
            Process process = builder.start();
            try (var writer = process.outputWriter(StandardCharsets.UTF_8)) {
                for (Path image : images) {
                    writer.write(image.toString());
                    writer.write('\n');
                }
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    categories.add(line);
                }
            }
            int exit = process.waitFor();
            if (exit != 0 || categories.size() != images.size()) {
                String diagnostic = Files.readString(errors, StandardCharsets.UTF_8).trim();
                throw new IOException("Classification failed" + (diagnostic.isEmpty() ? "." : ": " + diagnostic));
            }
        } finally {
            Files.deleteIfExists(errors);
        }

        // Validate all model output before creating any destination files.
        for (String category : categories) {
            if (!category.equals("unclassified") && !(customCategories.isEmpty()
                    ? CATEGORIES.contains(category) : customCategories.contains(category))) {
                throw new IOException("Classifier returned an unknown category: " + category);
            }
        }
        int skipped = 0;
        for (int i = 0; i < images.size(); i++) {
            String category = categories.get(i);
            if (category.equals("unclassified")) {
                skipped++;
                continue;
            }
            Path folder = output.resolve(category);
            Files.createDirectories(folder);
            Path target = availableName(folder, images.get(i).getFileName().toString());
            Files.copy(images.get(i), target, StandardCopyOption.COPY_ATTRIBUTES);
        }
        return new Result(images.size(), images.size() - skipped, skipped, output);
    }

    private static boolean isSupported(Path path) {
        String name = path.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot >= 0 && EXTENSIONS.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    private static Path availableName(Path folder, String filename) {
        Path candidate = folder.resolve(filename);
        int dot = filename.lastIndexOf('.');
        String stem = dot < 0 ? filename : filename.substring(0, dot);
        String extension = dot < 0 ? "" : filename.substring(dot);
        int suffix = 2;
        while (Files.exists(candidate)) {
            candidate = folder.resolve(stem + " (" + suffix++ + ")" + extension);
        }
        return candidate;
    }
}
