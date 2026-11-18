import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class SorterSmokeTest {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("sorter-smoke-");
        Path input = Files.createDirectory(root.resolve("input"));
        Path nested = Files.createDirectory(input.resolve("nested"));
        Files.writeString(input.resolve("photo.jpg"), "one");
        Files.writeString(nested.resolve("photo.jpg"), "two");
        Files.writeString(input.resolve("notes.txt"), "ignored");
        Path output = input.resolve("sorted");
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Path classifier = Path.of("tests", "FakeClassifier.java");

        ImageSorter.Result first = ImageSorter.sort(input, output, java, classifier);
        check(first.found == 2 && first.copied == 2, "first run counts");
        check(Files.exists(output.resolve("animals/photo.jpg")), "first copy");
        check(Files.exists(output.resolve("animals/photo (2).jpg")), "collision copy");
        check(Files.readString(input.resolve("photo.jpg")).equals("one"), "original retained");
        ImageSorter.Result second = ImageSorter.sort(input, output, java, classifier);
        check(second.found == 2, "output excluded from scan");
        check(Files.exists(output.resolve("animals/photo (4).jpg")), "rerun collision copy");
        Path customInput = Files.createDirectory(root.resolve("custom-input"));
        Files.writeString(customInput.resolve("cat.jpg"), "cat");
        Files.writeString(customInput.resolve("person.jpg"), "person");
        ImageSorter.Result custom = ImageSorter.sort(customInput, root.resolve("custom-output"),
                java, classifier, List.of("cats", "dogs"));
        check(custom.copied == 2, "custom category count");
        check(Files.exists(root.resolve("custom-output/cats/cat.jpg")), "custom category copy");
        check(Files.exists(root.resolve("custom-output/people/person.jpg")),
                "built-in category remains available with custom categories");
        Path mixedInput = Files.createDirectory(root.resolve("mixed-input"));
        Files.writeString(mixedInput.resolve("good.jpg"), "good");
        Files.writeString(mixedInput.resolve("bad.jpg"), "bad");
        Path mixedOutput = root.resolve("mixed-output");
        ImageSorter.Result mixed = ImageSorter.sort(mixedInput, mixedOutput, java, classifier);
        check(mixed.found == 2 && mixed.copied == 1 && mixed.skipped == 1,
                "failed classification is skipped");
        check(Files.exists(mixedOutput.resolve("animals/good.jpg")), "classified image copied");
        check(Files.notExists(mixedOutput.resolve("unclassified")), "no unclassified folder");
        check(Files.exists(mixedInput.resolve("bad.jpg")), "skipped original retained");
        try {
            ImageSorter.sort(input, root.resolve("invalid-output"), java, classifier,
                    List.of("../escape"));
            throw new AssertionError("invalid category should fail");
        } catch (java.io.IOException expected) {
            check(expected.getMessage().contains("Categories"), "invalid category message");
        }

        Path empty = Files.createDirectory(root.resolve("empty"));
        check(ImageSorter.sort(empty, root.resolve("empty-output"), java, classifier).found == 0,
                "empty folder succeeds");
        try {
            ImageSorter.sort(root.resolve("missing"), root.resolve("output"), java, classifier);
            throw new AssertionError("missing input should fail");
        } catch (java.io.IOException expected) {
            check(expected.getMessage().contains("does not exist"), "missing input message");
        }
        System.out.println("Sorter smoke test passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
