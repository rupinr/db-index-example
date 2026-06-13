package db.index.example;

public class Record {

    private String header;
    private String data;

    public Record(String header, String data) {
        this.data = data;
        this.header = header;
    }

    public String getHeader() {
        return header;
    }

    public String getData() {
        return data;
    }

}