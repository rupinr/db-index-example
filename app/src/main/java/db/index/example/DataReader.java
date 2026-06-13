package db.index.example;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public class DataReader {

    private static final String DATA_DIR = "data";
    private IndexManager indexManager;

    public DataReader() {
        this.indexManager = new IndexManager();
    }

    public DataReader(IndexManager indexManager) {
        this.indexManager = indexManager;
    }

    /**
     * Reads all page data files from the data directory
     * 
     * @return List of PageData objects containing all records from each page
     */
    public List<PageData> readAllPages() {
        List<PageData> allPages = new ArrayList<>();
        Path dirPath = Paths.get(DATA_DIR);

        if (!Files.exists(dirPath)) {
            return allPages;
        }

        try (Stream<Path> paths = Files.list(dirPath)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().matches("page_\\d+_data\\.records"))
                    .sorted((p1, p2) -> {
                        int page1 = extractPageNumber(p1.getFileName().toString());
                        int page2 = extractPageNumber(p2.getFileName().toString());
                        return Integer.compare(page1, page2);
                    })
                    .forEach(path -> {
                        PageData pageData = readPage(path);
                        if (pageData != null) {
                            allPages.add(pageData);
                        }
                    });
        } catch (IOException e) {
            e.printStackTrace();
        }

        return allPages;
    }

    /**
     * Reads a single page data file by page number
     * 
     * @param pageNumber The page number to read
     * @return PageData object containing all records from the page
     */
    public PageData readPageByNumber(int pageNumber) {
        Path filePath = Paths.get(DATA_DIR, "page_" + pageNumber + "_data.records");
        if (!Files.exists(filePath)) {
            return null;
        }
        return readPage(filePath);
    }

    /**
     * Reads a single page data file
     * 
     * @param filePath Path to the page data file
     * @return PageData object containing all records from the page
     */
    private PageData readPage(Path filePath) {
        List<Record> records = new ArrayList<>();
        String header = null;
        int pageNumber = extractPageNumber(filePath.getFileName().toString());

        try (BufferedReader reader = new BufferedReader(new FileReader(filePath.toFile()))) {
            String line;
            boolean firstLine = true;

            while ((line = reader.readLine()) != null) {
                if (firstLine) {
                    header = line.trim();
                    firstLine = false;
                } else {
                    if (!line.trim().isEmpty()) {
                        records.add(new Record(header, line.trim()));
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }

        return new PageData(pageNumber, records.toArray(new Record[0]));
    }

    /**
     * Finds all records matching the given header name and data value using index
     * 
     * @param headerName  The name of the header field to search (e.g., "name",
     *                    "email", "address")
     * @param searchValue The value to search for
     * @return List of matching records
     */
    public List<Record> findMatchingRecords(String headerName, String searchValue) {
        List<Record> matchingRecords = new ArrayList<>();

        // Use index to get relevant page numbers
        System.out.println("Querying index for field '" + headerName + "' with value '" + searchValue + "'...");

        if (indexManager.isEmpty()) {
            System.out.println("No index found. Falling back to full table scan...");
            return findMatchingRecordsWithoutIndex(headerName, searchValue);
        }

        Set<Integer> relevantPages = indexManager.getPagesContaining(headerName, searchValue);

        if (relevantPages.isEmpty()) {
            System.out.println("No matching records found in index.");
            System.out.println();
            return matchingRecords;
        }

        System.out.println("Index found " + relevantPages.size() + " relevant page(s): " + relevantPages);
        System.out.println("Reading only relevant pages...");

        for (int pageNumber : relevantPages) {
            PageData page = readPageByNumber(pageNumber);
            if (page == null)
                continue;

            System.out.println(
                    "Searching page " + page.getPageNumber() + " (" + page.getRecords().length + " records)...");
            int matchesInPage = 0;

            for (Record record : page.getRecords()) {
                if (recordMatches(record, headerName, searchValue)) {
                    matchingRecords.add(record);
                    matchesInPage++;
                }
            }

            if (matchesInPage > 0) {
                System.out.println("  Found " + matchesInPage + " match(es) in page " + page.getPageNumber());
            }
        }

        System.out.println("Search complete. Total matches: " + matchingRecords.size());
        System.out.println();

        return matchingRecords;
    }

    /**
     * Finds all records matching the given header name and data value without using
     * index
     * 
     * @param headerName  The name of the header field to search
     * @param searchValue The value to search for
     * @return List of matching records
     */
    private List<Record> findMatchingRecordsWithoutIndex(String headerName, String searchValue) {
        List<Record> matchingRecords = new ArrayList<>();
        List<PageData> allPages = readAllPages();

        System.out.println("Searching through " + allPages.size() + " page(s)...");

        for (PageData page : allPages) {
            System.out.println("Opening page_" + page.getPageNumber() + "_data.records (" + page.getRecords().length + " records)...");
            int matchesInPage = 0;

            for (Record record : page.getRecords()) {
                if (recordMatches(record, headerName, searchValue)) {
                    matchingRecords.add(record);
                    matchesInPage++;
                }
            }

            if (matchesInPage > 0) {
                System.out.println("  Found " + matchesInPage + " match(es) in page " + page.getPageNumber());
            }
        }

        System.out.println("Search complete. Total matches: " + matchingRecords.size());
        System.out.println();

        return matchingRecords;
    }

    /**
     * Checks if a record matches the given header name and value
     * 
     * @param record      The record to check
     * @param headerName  The header field name to match
     * @param searchValue The value to search for
     * @return true if the record matches, false otherwise
     */
    private boolean recordMatches(Record record, String headerName, String searchValue) {
        String[] headers = record.getHeader().split(",");
        String[] data = record.getData().split(",", headers.length);

        for (int i = 0; i < headers.length && i < data.length; i++) {
            if (headers[i].trim().equalsIgnoreCase(headerName.trim())) {
                return data[i].trim().toLowerCase().contains(searchValue.toLowerCase());
            }
        }

        return false;
    }

    /**
     * Extracts the page number from a filename
     * 
     * @param filename The filename (e.g., "page_0_data.records")
     * @return The page number
     */
    private int extractPageNumber(String filename) {
        String numStr = filename.replaceAll("page_(\\d+)_data\\.records", "$1");
        return Integer.parseInt(numStr);
    }

    /**
     * Prints all records in a readable format
     * 
     * @param records List of records to print
     */
    public void printRecords(List<Record> records) {
        if (records.isEmpty()) {
            System.out.println("No records found.");
            return;
        }

        System.out.println("Found " + records.size() + " record(s):");
        System.out.println("=".repeat(80));

        for (Record record : records) {
            String[] headers = record.getHeader().split(",");
            String[] data = record.getData().split(",", headers.length);

            for (int i = 0; i < headers.length && i < data.length; i++) {
                System.out.printf("%-15s: %s%n", headers[i].trim(), data[i].trim());
            }
            System.out.println("-".repeat(80));
        }
    }
}
