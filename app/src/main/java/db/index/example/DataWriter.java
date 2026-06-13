package db.index.example;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

public class DataWriter {

    private int currentPageNumber;
    private int recordCountInPage;
    private String lastHeader;
    private IndexManager indexManager;
    private static final String DATA_DIR = "data";
    private static final int MAX_RECORDS_PER_PAGE = 10;

    public DataWriter() {
        this.currentPageNumber = setCurrentPageNumber();
        this.recordCountInPage = 0;
        this.lastHeader = null;
        this.indexManager = new IndexManager();
    }

    public DataWriter(IndexManager indexManager) {
        this.currentPageNumber = setCurrentPageNumber();
        this.recordCountInPage = 0;
        this.lastHeader = null;
        this.indexManager = indexManager;
    }

    public void writeData(Record record) {
        String filename = "page_" + currentPageNumber + "_data.records";

        try {
            // Create data directory if it doesn't exist
            Path dirPath = Paths.get(DATA_DIR);
            Files.createDirectories(dirPath);

            // Write to file in the directory
            Path filePath = dirPath.resolve(filename);
            try (FileWriter writer = new FileWriter(filePath.toFile(), true)) {
                // Write header if file is empty (file doesn't exist or has no content)
                if (recordCountInPage == 0 && filePath.toFile().length() == 0) {
                    writer.write(record.getHeader());
                    writer.write(System.lineSeparator());
                }
                writer.write(record.getData());
                writer.write(System.lineSeparator());
            }

            // Add to index
            indexManager.addToIndex(record.getHeader(), record.getData(), currentPageNumber);

            // Increment record count and move to next page if limit reached
            recordCountInPage++;
            if (recordCountInPage >= MAX_RECORDS_PER_PAGE) {
                currentPageNumber++;
                recordCountInPage = 0;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Saves the index to disk
     */
    public void saveIndex() {
        indexManager.saveIndexToDisk();
    }

    /**
     * Gets the index manager
     */
    public IndexManager getIndexManager() {
        return indexManager;
    }

    private int setCurrentPageNumber() {
        try {
            Path dirPath = Paths.get(DATA_DIR);

            // Check if directory exists
            if (!Files.exists(dirPath)) {
                currentPageNumber = 0;
                return currentPageNumber;
            }

            // Find the maximum page number from file names
            int maxPageNumber = 0;
            try (Stream<Path> paths = Files.list(dirPath)) {
                maxPageNumber = paths
                        .filter(Files::isRegularFile)
                        .map(Path::getFileName)
                        .map(Path::toString)
                        .filter(name -> name.matches("page_\\d+_data\\.records"))
                        .map(name -> {
                            String numStr = name.replaceAll("page_(\\d+)_data\\.records", "$1");
                            return Integer.parseInt(numStr);
                        })
                        .max(Integer::compare)
                        .orElse(0);
            }

            currentPageNumber = maxPageNumber;
            return currentPageNumber;
        } catch (IOException e) {
            e.printStackTrace();
            return -1;
        }
    }

}
