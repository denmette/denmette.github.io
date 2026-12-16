///usr/bin/env jbang "$0" "$@" ; exit $?
//DEPS org.yaml:snakeyaml:2.5
//JAVA 25+

import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Local cover candidates; never selects or installs a cover in a post. */
public class GenerateCovers {
    static final String VERSION = "0.24.0";

    public static void main(String[] args) throws Exception {
        if (args.length == 0 || args[0].equals("--help")) {
            System.out.println("Usage: jbang scripts/visuals/GenerateCovers.java <prompts.json> [--dry-run]");
            return;
        }
        boolean dryRun = args.length == 2 && args[1].equals("--dry-run");
        if (args.length > 2 || (args.length == 2 && !dryRun))
            throw new IllegalArgumentException("Only --dry-run is supported after the prompt file");
        Path input = Path.of(args[0]).toAbsolutePath();
        Map<?, ?> data;
        try (var reader = Files.newBufferedReader(input)) {
            data = new Yaml(new SafeConstructor(new LoaderOptions())).load(reader);
        }
        if (data == null || !(data.get("style") instanceof String style) || style.isBlank()
                || !(data.get("concepts") instanceof List<?> concepts) || concepts.size() != 3
                || concepts.stream().anyMatch(c -> !(c instanceof String s) || s.isBlank()))
            throw new IllegalArgumentException("Expected a style and exactly three non-empty string concepts");

        // A separate run directory preserves previous candidates and settings.
        Path output = input.getParent().resolve("local-" + java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS")));
        var commands = new ArrayList<List<String>>();
        for (int i = 0; i < concepts.size(); i++) {
            var command = List.of("uvx", "--from", "mflux==" + VERSION,
                    "mflux-generate-z-image-turbo", "--model", "mflux-community/z-image-turbo-mflux-q4",
                    "--base-model", "z-image-turbo", "--prompt", style + " " + concepts.get(i),
                    "--width", "1216", "--height", "640", "--steps", "9", "--make-conf",
                    "--seed", Integer.toString(42 + i), "--output",
                    output.resolve("option-%02d.png".formatted(i + 1)).toString());
            commands.add(command);
        }
        if (dryRun) {
            commands.forEach(System.out::println);
            return;
        }
        if (!System.getProperty("os.name").contains("Mac")
                || !System.getProperty("os.arch").equals("aarch64"))
            throw new IllegalStateException("This local backend requires an Apple Silicon Mac");
        Files.createDirectory(output);
        var manifest = new LinkedHashMap<String, Object>();
        manifest.put("source", input.toString());
        manifest.put("prompts", data);
        manifest.put("commands", commands);
        Files.writeString(output.resolve("run.yml"), new Yaml().dump(manifest));
        System.out.println("Candidates: " + output + "\nFirst run downloads model weights from Hugging Face.");
        for (int i = 0; i < commands.size(); i++) {
            System.out.println("Generating option " + (i + 1) + "/3");
            int status = new ProcessBuilder(commands.get(i)).inheritIO().start().waitFor();
            if (status != 0) throw new IllegalStateException("MFLUX exited with " + status
                    + "; previous results and run.yml remain in " + output);
        }
        preview(output);
        System.out.println("Review " + output.resolve("preview.png") + "; Maarten chooses the cover.");
    }

    static void preview(Path output) throws Exception {
        var canvas = new BufferedImage(1200, 250, BufferedImage.TYPE_INT_RGB);
        var g = canvas.createGraphics();
        try {
            g.setColor(new Color(0xF0EADC));
            g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setColor(new Color(0x1F2A1A));
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
            for (int i = 0; i < 3; i++) {
                var image = ImageIO.read(output.resolve("option-%02d.png".formatted(i + 1)).toFile());
                if (image == null) throw new IllegalStateException("Unreadable option " + (i + 1));
                g.drawImage(image, i * 400 + 8, 8, 384, 202, null);
                g.drawString("Optie " + (i + 1), i * 400 + 8, 236);
            }
        } finally {
            g.dispose();
        }
        ImageIO.write(canvas, "png", output.resolve("preview.png").toFile());
    }
}
