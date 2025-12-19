package com.mycompany.pdfscanner;

public class StateFarmParser implements CarrierParser {
    @Override
    public void parse(String raw, String[] lines, Client c) {
        // State Farm uses "Insured:" on the same line and standard Claim/Policy labels [cite: 875, 876, 909]
        c.insured = PDFScanner.getVal(raw, "Insured:\\s*(.*?)(?=\\r?\\n)"); 
        c.claimNum = PDFScanner.getVal(raw, "Claim Number:\\s*([A-Z0-9-]+)"); 

        String currentStruct = "Dwelling";
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            
            // State Farm often identifies structures via "Number of Squares" [cite: 934, 982]
            if (line.contains("Number of Squares")) { 
                currentStruct = PDFScanner.lookBackForStructure(lines, i); 
            }
            
            // Standard item numbering: "1.", "2.", etc. [cite: 935, 941]
            if (line.matches("^\\d+\\.\\s+.*")) { 
                // Lookahead of 1 because State Farm is usually more compact than USAA [cite: 935, 983]
                LineItem item = PDFScanner.extractAnchorBasedItem(lines, i, currentStruct, 1); 
                if (item != null) c.allItems.add(item); 
            }
        }
    }
}