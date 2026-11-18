import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Test double for the Python process protocol; it never loads an AI model. */
public class FakeClassifier {
    public static void main(String[] args) throws Exception {
        String category = args.length > 0 && args[0].startsWith("--categories=")
                ? args[0].substring("--categories=".length()).split(",")[0]
                : "animals";
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            String path;
            while ((path = reader.readLine()) != null) {
                System.out.println(path.endsWith("bad.jpg") ? "unclassified"
                        : path.endsWith("person.jpg") ? "people" : category);
            }
        }
    }
}
