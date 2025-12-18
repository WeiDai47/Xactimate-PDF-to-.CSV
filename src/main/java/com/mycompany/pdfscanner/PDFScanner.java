package com.mycompany.pdfscanner;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PDFScanner {

    static class Client {
        String insured, claimNum;
        List<LineItem> allItems = new ArrayList<>();

        void display() {
            System.out.println("--- EXTRACTED CLIENT DATA ---");
            System.out.println("Insured:        " + insured);
            System.out.println("Claim/Member #: " + claimNum);
            System.out.println("-----------------------------");
            
            String currentStructure = "";
            double structureTotal = 0;
            double grandTotal = 0;

            for (LineItem item : allItems) {
                if (!item.structure.equals(currentStructure)) {
                    if (!currentStructure.isEmpty()) {
                        System.out.printf(">> TOTAL FOR %s: $%.2f%n", currentStructure.toUpperCase(), structureTotal);
                    }
                    currentStructure = item.structure;
                    structureTotal = 0;
                    System.out.println("\n>> STRUCTURE: " + currentStructure.toUpperCase());
                    System.out.println("----------------------------------------------------------------------------------------------------------");
                    System.out.printf("%-8s | %-35s | %-10s | %-8s | %-8s | %-8s | %-10s%n", 
                                      "Item #", "Description", "Qty", "Price", "Tax", "Deprec", "RCV");
                }
                item.display();
                try {
                    double val = Double.parseDouble(item.rcv.replace(",", ""));
                    structureTotal += val;
                    grandTotal += val;
                } catch (Exception e) {}
            }
            System.out.printf(">> TOTAL FOR %s: $%.2f%n", currentStructure.toUpperCase(), structureTotal);
            System.out.println("==========================================================================================================");
            System.out.printf("GRAND TOTAL RCV: $%.2f%n", grandTotal);
        }

        void saveToCSV(String fileName) {
            try (FileWriter writer = new FileWriter(fileName)) {
                writer.append("Structure,Item #,Description,Quantity,Unit Price,Tax,Depreciation,RCV\n");
                
                String currentStructure = "";
                double structureTotal = 0;
                double grandTotal = 0;

                for (LineItem item : allItems) {
                    if (!currentStructure.isEmpty() && !item.structure.equals(currentStructure)) {
                        writer.append(String.format("SUBTOTAL %s,,,,,,,$%.2f\n", currentStructure.toUpperCase(), structureTotal));
                        writer.append(",,,,,,,\n");
                        structureTotal = 0;
                    }
                    
                    currentStructure = item.structure;
                    writer.append(String.format("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"\n",
                            item.structure, item.id, item.description, item.quantity, item.unitPrice, item.tax, item.depreciation, item.rcv));
                    
                    try {
                        double val = Double.parseDouble(item.rcv.replace(",", ""));
                        structureTotal += val;
                        grandTotal += val;
                    } catch (Exception e) {}
                }
                writer.append(String.format("SUBTOTAL %s,,,,,,,$%.2f\n", currentStructure.toUpperCase(), structureTotal));
                writer.append(",,,,,,,\n");
                writer.append(String.format("GRAND TOTAL,,,,,,,$%.2f\n", grandTotal));

                JOptionPane.showMessageDialog(null, "CSV Saved successfully:\n" + fileName);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null, "Error saving CSV: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    static class LineItem {
        String structure, id, description, quantity, unitPrice, tax, depreciation, rcv;
        void display() {
            System.out.printf("%-8s | %-35s | %-10s | %-8s | %-8s | %-8s | %-10s%n", 
                id, (description.length() > 35 ? description.substring(0, 32) + "..." : description), 
                quantity, unitPrice, tax, depreciation, rcv);
        }
    }

    public static void main(String[] args) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("PDF Documents", "pdf"));

        chooser.setDialogTitle("Select XM8 Estimate"); // Sets the window title
if (chooser.showDialog(null, "Select PDF File") != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();

        try (PDDocument document = PDDocument.load(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true); 
            String pdfContent = stripper.getText(document);

            Client c = new Client();
            c.insured = getVal(pdfContent, "Insured:\\s*(.*?)(?=\\r?\\n|Cell|Property|$)");
            c.claimNum = getVal(pdfContent, "(?:Claim|Member) Number:\\s*([A-Z0-9-]+)");

            String[] lines = pdfContent.split("\\r?\\n");
            String currentStructure = "General Information";

            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].trim();

                if (line.contains("Surface Area") || line.contains("Number of Squares") || 
                    line.contains("SF Walls") || line.contains("Total Perimeter Length")) {
                    for (int k = i - 1; k >= 0 && k > i - 5; k--) {
                        String potentialHeader = lines[k].trim();
                        if (!potentialHeader.isEmpty() && !potentialHeader.matches(".*\\d{3,}.*")) { 
                            currentStructure = potentialHeader;
                            break;
                        }
                    }
                }

                if (line.matches("^\\d+[a-z]?\\.\\s+.*")) {
                    LineItem item = parseLineItem(lines, i, currentStructure);
                    if (item != null) c.allItems.add(item);
                }
            }
            
            c.display();
            
            int response = JOptionPane.showConfirmDialog(null, 
                "Extraction Complete. Would you like to save to CSV?", "Export", JOptionPane.YES_NO_OPTION);
            
            if (response == JOptionPane.YES_OPTION) {
                c.saveToCSV(file.getAbsolutePath().replace(".pdf", "_Extracted.csv"));
            }

        } catch (IOException e) {
            System.err.println("ERROR: " + e.getMessage());
        }
    }

    private static LineItem parseLineItem(String[] lines, int startLine, String structure) {
        LineItem item = new LineItem();
        item.structure = structure;
        item.tax = "0.00";
        item.depreciation = "0.00";
        
        Pattern p = Pattern.compile("^(\\d+[a-z]?)\\.\\s+(.*)");
        Matcher m = p.matcher(lines[startLine]);
        if (m.find()) {
            item.id = m.group(1);
            item.description = m.group(2).trim();
        }

        Pattern dataPattern = Pattern.compile("(\\d[\\d,.]*\\s*(?:SQ|LF|EA|HR|VAL|SF|SY))\\s+([\\d,.]+(?:\\*)?)");
        
        for (int j = startLine; j < Math.min(startLine + 5, lines.length); j++) {
            String currentLine = lines[j].trim();
            Matcher dm = dataPattern.matcher(currentLine);
            if (dm.find()) {
                item.quantity = dm.group(1).trim();
                item.unitPrice = dm.group(2).trim();
                
                String[] parts = currentLine.split("\\s+");
                
                // Identify Depreciation (usually in parentheses)
                for (String part : parts) {
                    if (part.startsWith("(") && part.endsWith(")")) {
                        item.depreciation = part.replace("(", "").replace(")", "");
                        break;
                    }
                }

                // Identify Tax and RCV based on column count
                // USAA usually has 3 columns, Farm Bureau/State Farm have 4+
                List<String> numericParts = new ArrayList<>();
                for (String part : parts) {
                    if (part.matches("[\\d,.]+") && !part.equals(item.unitPrice.replace("*", ""))) {
                        numericParts.add(part);
                    }
                }

                if (numericParts.size() >= 2) {
                    item.tax = numericParts.get(0);
                    item.rcv = numericParts.get(numericParts.size() - 1);
                } else if (!numericParts.isEmpty()) {
                    item.rcv = numericParts.get(0);
                }
                
                return item; 
            }
        }
        return null; 
    }

    public static String getVal(String text, String regex) {
        Pattern pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            for (int i = 1; i <= matcher.groupCount(); i++) {
                if (matcher.group(i) != null) return matcher.group(i).trim();
            }
        }
        return "Not Found";
    }
}