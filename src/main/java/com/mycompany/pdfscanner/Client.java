/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.pdfscanner;

import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;

/**
 *
 * @author mason
 */
public class Client {String insured, claimNum;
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
