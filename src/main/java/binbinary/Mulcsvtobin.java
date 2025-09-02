import java.io.*;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;

public class Mulcsvtobin {

    // 1. Encode multiple CSVs into a .bin container
    public static void encode(String[] csvPaths, Path binPath) throws IOException {
        try (DataOutputStream dos = new DataOutputStream(
                 Files.newOutputStream(binPath, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING))) {

            for (String pathStr : csvPaths) {
                Path csv = Paths.get(pathStr);
                if (Files.exists(csv) && pathStr.toLowerCase().endsWith(".csv")) {
                    byte[] nameBytes = csv.getFileName().toString().getBytes(StandardCharsets.UTF_8);
                    byte[] data = Files.readAllBytes(csv);
                    System.out.printf("Adding: %s → %,d bytes%n", csv.getFileName(), data.length);

                    dos.writeInt(nameBytes.length);
                    dos.write(nameBytes);
                    dos.writeLong(data.length);
                    dos.write(data);
                } else {
                    System.err.println("Skipping (invalid CSV): " + pathStr);
                }
            }
        }
        System.out.println("Encoding complete. Written to: " + binPath);
    }

    // 2. Decode the .bin container back to CSV files
    public static void decode(Path binPath, Path outputDir) throws IOException {
        try (DataInputStream dis = new DataInputStream(Files.newInputStream(binPath, StandardOpenOption.READ))) {
            long totalSize = 0;
            int count = 0;

            while (dis.available() > 0) {
                int nameLen = dis.readInt();
                String name = new String(dis.readNBytes(nameLen), StandardCharsets.UTF_8);
                long dataLen = dis.readLong();
                byte[] data = dis.readNBytes((int) dataLen);

                totalSize += dataLen;
                count++;
                System.out.printf("Restoring: %s → %,d bytes%n", name, dataLen);

                Path out = outputDir.resolve(name);
                Files.createDirectories(out.getParent());
                Files.write(out, data, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            }

            System.out.printf("Decoded %d files, total bytes restored: %,d%n", count, totalSize);
        }
        System.out.println("Decoding complete. Files restored to: " + outputDir);
    }

    public static void main(String[] args) throws IOException {
        String[] csvList = {
            "E://New folder/New/one.csv",
            "E://New folder/New/two.csv",
            "E://New folder/New/three.csv"
        };
        Path container = Paths.get("all_csvs.bin");
        Path restoreFolder = Paths.get("E://New folder/New/restored_csvs/");

        System.out.println("=== Encoding CSV files ===");
        encode(csvList, container);

        System.out.println("\n=== Decoding from container ===");
        decode(container, restoreFolder);
    }
}
