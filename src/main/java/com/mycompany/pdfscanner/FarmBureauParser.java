package com.mycompany.pdfscanner;

public class FarmBureauParser implements CarrierParser {
    @Override
    public void parse(String raw, String[] lines, Client c) {
        c.insured = PDFScanner.getVal(raw, "Insured:\\s*.*?\\r?\\n\\s*(.*?)(?=\\r?\\n)"); 
        c.claimNum = PDFScanner.getVal(raw, "Claim Number:\\s*([A-Z0-9]+)"); 

        String currentStruct = "Main Level";
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.contains("Surface Area")) { 
                currentStruct = PDFScanner.lookBackForStructure(lines, i);
            }
            if (line.matches("^\\d+[a-z]?\\.\\s+.*")) {
                LineItem item = PDFScanner.extractAnchorBasedItem(lines, i, currentStruct, 2);
                if (item != null) c.allItems.add(item);
            }
        }
    }
}