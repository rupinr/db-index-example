package db.index.example;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

public class IndexManager {

    private static final String INDEX_DIR = "index";
    private static final String INDEX_FILE = "index_data.txt";

    // Map structure: field -> value (lowercase) -> set of page numbers
    private Map<String, Map<String, Set<Integer>>> index;

    public IndexManager() {
        this.index = new HashMap<>();
        loadIndexFromDisk();
    }

    /**
     * Loads the index from disk if it exists
     */
    private void loadIndexFromDisk() {
        Path indexPath = Paths.get(INDEX_DIR, INDEX_FILE);

        if (!Files.exists(indexPath)) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(indexPath.toFile()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                parseLine(line);
            }
            System.out.println("Index loaded successfully from disk.");
        } catch (IOException e) {
            System.err.println("Error loading index: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Parses a line from the index file
     * Format: field:value -> page1,page2,page3
     */
    private void parseLine(String line) {
        if (line.trim().isEmpty())
            return;

        String[] parts = line.split(" -> ");
        if (parts.length != 2)
            return;

        String[] fieldValue = parts[0].split(":", 2);
        if (fieldValue.length != 2)
            return;

        String field = fieldValue[0].trim();
        String value = fieldValue[1].trim();
        String[] pages = parts[1].split(",");

        Set<Integer> pageNumbers = new HashSet<>();
        for (String page : pages) {
            try {
                pageNumbers.add(Integer.parseInt(page.trim()));
            } catch (NumberFormatException e) {
                // Skip invalid page numbers
            }
        }

        addToIndexInMemory(field, value, pageNumbers);
    }

    /**
     * Adds an entry to the in-memory index without writing to disk
     */
    private void addToIndexInMemory(String field, String value, Set<Integer> pageNumbers) {
        index.computeIfAbsent(field, k -> new HashMap<>())
                .computeIfAbsent(value.toLowerCase(), k -> new HashSet<>())
                .addAll(pageNumbers);
    }

    /**
     * Adds a record to the index
     * 
     * @param header     Header string with field names (e.g., "name,email,address")
     * @param data       Data string with values (e.g., "John
     *                   Doe,john@example.com,123 Main St")
     * @param pageNumber The page number where this record is stored
     */
    public void addToIndex(String header, String data, int pageNumber) {
        String[] fields = header.split(",");
        String[] values = data.split(",", fields.length);

        for (int i = 0; i < fields.length && i < values.length; i++) {
            String field = fields[i].trim();
            String value = values[i].trim();

            if (!value.isEmpty()) {
                index.computeIfAbsent(field, k -> new HashMap<>())
                        .computeIfAbsent(value.toLowerCase(), k -> new HashSet<>())
                        .add(pageNumber);
            }
        }
    }

    /**
     * Gets all page numbers containing the specified field and value
     * 
     * @param field       The field name to search
     * @param searchValue The value to search for (case-insensitive, partial match)
     * @return Set of page numbers containing matches
     */
    public Set<Integer> getPagesContaining(String field, String searchValue) {
        Set<Integer> matchingPages = new HashSet<>();

        Map<String, Set<Integer>> fieldIndex = index.get(field);
        if (fieldIndex == null) {
            return matchingPages;
        }

        String searchLower = searchValue.toLowerCase();

        // Find all values that contain the search string
        for (Map.Entry<String, Set<Integer>> entry : fieldIndex.entrySet()) {
            if (entry.getKey().contains(searchLower)) {
                matchingPages.addAll(entry.getValue());
            }
        }

        return matchingPages;
    }

    /**
     * Saves the index to disk
     */
    public void saveIndexToDisk() {
        try {
            // Create index directory if it doesn't exist
            Path dirPath = Paths.get(INDEX_DIR);
            Files.createDirectories(dirPath);

            Path indexPath = dirPath.resolve(INDEX_FILE);

            try (BufferedWriter writer = new BufferedWriter(new FileWriter(indexPath.toFile()))) {
                for (Map.Entry<String, Map<String, Set<Integer>>> fieldEntry : index.entrySet()) {
                    String field = fieldEntry.getKey();

                    for (Map.Entry<String, Set<Integer>> valueEntry : fieldEntry.getValue().entrySet()) {
                        String value = valueEntry.getKey();
                        Set<Integer> pages = valueEntry.getValue();

                        if (!pages.isEmpty()) {
                            List<Integer> sortedPages = new ArrayList<>(pages);
                            Collections.sort(sortedPages);

                            writer.write(field + ":" + value + " -> " +
                                    String.join(",", sortedPages.stream()
                                            .map(String::valueOf)
                                            .toArray(String[]::new)));
                            writer.newLine();
                        }
                    }
                }
            }

            System.out.println("Index saved to disk.");
        } catch (IOException e) {
            System.err.println("Error saving index: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Prints index statistics
     */
    public void printIndexStats() {
        int totalEntries = 0;
        for (Map<String, Set<Integer>> fieldIndex : index.values()) {
            totalEntries += fieldIndex.size();
        }

        System.out.println("Index Statistics:");
        System.out.println("  Fields indexed: " + index.keySet());
        System.out.println("  Total entries: " + totalEntries);
    }

    /**
     * Clears the index (useful for rebuilding)
     */
    public void clearIndex() {
        index.clear();
    }

    public boolean isEmpty() {
        return index.isEmpty();
    }
}
