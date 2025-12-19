package com.mycompany.pdfscanner;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;



public class PDFScanner {

    public static void main(String[] args) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("PDF Documents", "pdf"));
        chooser.setDialogTitle("Select Insurance Estimate");

        if (chooser.showDialog(null, "Select PDF File") != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();

        try (PDDocument document = PDDocument.load(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String pdfContent = stripper.getText(document);
            String[] lines = pdfContent.split("\\r?\\n");

            Client c = new Client();
String carrier = detectCarrier(pdfContent);


CarrierParser parser = null; 

switch (carrier) {
    case "USAA":
        parser = new USAAParser();
        break;
    case "FARM_BUREAU":
        parser = new FarmBureauParser();
        break;
    case "STATE_FARM":
        parser = new StateFarmParser();
        break;
    default:
        // Use unique names like 'r', 'l', and 'cl' to avoid variable naming conflicts
        parser = (r, l, cl) -> {
            cl.insured = getVal(r, "Insured:\\s*(.*?)(?=\\r?\\n)");
            cl.claimNum = getVal(r, "(?:Claim|Policy) Number:\\s*([A-Z0-9-]+)");
        };
        break;
}

if (parser != null) {
    parser.parse(pdfContent, lines, c);
}


            // Transfer data to the auditor
            ArrayList<SimpleItem> simplifiedList = new ArrayList<>();
            for (LineItem item : c.allItems) {
                simplifiedList.add(new SimpleItem(item.structure, item.description, item.quantity, item.unitPrice, item.rcv));
            }

            EstimateAuditor.runAudit(simplifiedList);
            c.display();

            if (JOptionPane.showConfirmDialog(null, "Save to CSV?", "Export", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                c.saveToCSV(file.getAbsolutePath().replace(".pdf", "_Extracted.csv"));
            }

        } catch (IOException e) {
            System.err.println("ERROR: " + e.getMessage());
        }
    }

    private static String detectCarrier(String text) {
        if (text.contains("USAA")) return "USAA";
        if (text.contains("Farm Bureau")) return "FARM_BUREAU";
        if (text.contains("State Farm")) return "STATE_FARM";
        return "GENERIC";
    }

    public static String lookBackForStructure(String[] lines, int i) {
    // This logic handles finding headers like "Dwelling roof" [cite: 290] or "Shed" [cite: 358]
    for (int k = i - 1; k >= 0 && k > i - 8; k--) {
        String potentialHeader = lines[k].trim();
        // Filters out empty lines, page numbers, and lines that are just long numbers
        if (!potentialHeader.isEmpty() && !potentialHeader.contains("Page:") && !potentialHeader.matches(".*\\d{5,}.*")) {
            return potentialHeader;
        }
    }
    return "General Information";
}
    

    public static LineItem extractAnchorBasedItem(String[] lines, int start, String struct, int lookahead) {
        LineItem item = new LineItem();
        item.structure = struct;
        String line = lines[start].trim();
        
        item.id = line.split("\\.")[0];
        item.description = line.substring(line.indexOf(".") + 1).trim();

        Pattern qtyP = Pattern.compile("(\\d+\\.?\\d*\\s*(?:SQ|LF|EA|SF|SY|HR|VAL))");

        for (int j = start; j <= start + lookahead && j < lines.length; j++) {
            Matcher m = qtyP.matcher(lines[j]);
            if (m.find()) {
                item.quantity = m.group(1);
                String afterQty = lines[j].substring(lines[j].indexOf(item.quantity) + item.quantity.length());
                String[] vals = afterQty.trim().split("\\s+");
                
                if (vals.length >= 2) {
                    item.unitPrice = vals[0].replace("$", "");
                    item.rcv = vals[vals.length - 1].replace("(", "").replace(")", "").replace("$", "");
                    item.tax = (vals.length > 2) ? vals[1] : "0.00"; 
                    return item;
                }
            }
        }
        return item; 
    }

    public static String getVal(String text, String regex) {
        Matcher matcher = Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(text);
        return matcher.find() ? matcher.group(1).trim() : "Not Found";
    }
}