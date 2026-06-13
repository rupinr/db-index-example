package db.index.example;

public class PageData {

    private int pageNumber;
    private Record[] records;

    public PageData(int pageNumber, Record[] records) {
        this.pageNumber = pageNumber;
        this.records = records;
    }

    public int getPageNumber() {
        return pageNumber;
    }

    public void setPageNumber(int pageNumber) {
        this.pageNumber = pageNumber;
    }

    public Record[] getRecords() {
        return records;
    }

    public void setRecords(Record[] records) {
        this.records = records;
    }
}