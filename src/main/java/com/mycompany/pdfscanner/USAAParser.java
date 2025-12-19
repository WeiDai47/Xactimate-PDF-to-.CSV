package com.mycompany.pdfscanner;

public class USAAParser implements CarrierParser {
    @Override
    public void parse(String raw, String[] lines, Client c) {
        c.insured = PDFScanner.getVal(raw, "Insured:\\s*\\r?\\n\\s*(.*?)(?=\\r?\\n|Property)"); 
        c.claimNum = PDFScanner.getVal(raw, "Member Number:\\s*(\\d+)"); 

        String currentStruct = "General";
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.contains("Surface Area")) { 
                currentStruct = PDFScanner.lookBackForStructure(lines, i);
            }
            if (line.matches("^\\d+\\.\\s+.*")) {
                LineItem item = PDFScanner.extractAnchorBasedItem(lines, i, currentStruct, 3);
                if (item != null) c.allItems.add(item);
            }
        }
    }
}