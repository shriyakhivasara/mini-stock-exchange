package data;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

public class CsvExporter {
    public int export(List<TradeRecord> records, File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("Trade ID,Time,Stock,Buyer,Seller,Quantity,Price,Value");
            writer.newLine();

            for (TradeRecord record : records) {
                writer.write(record.getId() + ","
                        + record.getTime() + ","
                        + record.getSymbol() + ","
                        + clean(record.getBuyer()) + ","
                        + clean(record.getSeller()) + ","
                        + record.getQuantity() + ","
                        + String.format("%.2f", record.getPrice()) + ","
                        + String.format("%.2f", record.getValue()));
                writer.newLine();
            }
        }
        return records.size();
    }

    private String clean(String text) {
        if (text.contains(",") || text.contains("\"")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
