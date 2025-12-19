package com.mycompany.pdfscanner;

import java.util.ArrayList;
import java.util.List;

public class EstimateAuditor {

    public static void runAudit(List<SimpleItem> simplifiedList) {
        List<String> structures = new ArrayList<>();
        for (SimpleItem si : simplifiedList) {
            if (!structures.contains(si.structure)) structures.add(si.structure);
        }

        for (String structName : structures) {
            boolean hasTearOff = false;
            boolean hasFeltMatch = false;
            String tearOffQty = "";

            for (SimpleItem si : simplifiedList) {
                if (si.structure.equals(structName)) {
                    String desc = si.name.toLowerCase();
                    if (desc.contains("tear off") && (desc.contains("shingles") || desc.contains("roofing"))) {
                        hasTearOff = true;
                        tearOffQty = si.quantity;
                    }
                }
            }

            if (hasTearOff) {
                for (SimpleItem si : simplifiedList) {
                    if (si.structure.equals(structName)) {
                        String desc = si.name.toLowerCase();
                        if (desc.contains("roofing felt") && si.quantity.equals(tearOffQty)) {
                            hasFeltMatch = true;
                        }
                    }
                }
                if (!hasFeltMatch) {
                    System.err.println("!!! ALERT: Mismatch in squares of roofing and underlayment in: " + structName.toUpperCase());
                    System.err.println("    (Tear off qty: " + tearOffQty + ", but no matching Roofing Felt found.)");
                }
            }
        }

        // --- WASTE FACTOR CHECK ---
        for (String structName : structures) {
            double tearOffAmt = 0;
            double shingleAmt = 0;

            for (SimpleItem si : simplifiedList) {
                if (si.structure.equals(structName)) {
                    String desc = si.name.toLowerCase();
                    if (desc.contains("tear off")) tearOffAmt = getNumberOnly(si.quantity);
                    if ((desc.contains("laminated") || desc.contains("3 tab")) && !desc.contains("remove")) {
                        shingleAmt = getNumberOnly(si.quantity);
                    }
                }
            }

            if (tearOffAmt > 0 && shingleAmt > 0) {
                double ratio = shingleAmt / tearOffAmt;
                if (ratio < 1.10) {
                    System.err.println("!!! ALERT [" + structName + "]: Waste factor is low (" + String.format("%.2f", (ratio - 1) * 100) + "%)");
                }
            }
        }
    }

    private static double getNumberOnly(String qty) {
        try { return Double.parseDouble(qty.replaceAll("[^0-9.]", "")); } catch (Exception e) { return 0; }
    }
}
