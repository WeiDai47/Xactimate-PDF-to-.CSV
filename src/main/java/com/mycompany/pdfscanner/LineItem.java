/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.pdfscanner;

/**
 *
 * @author mason
 */
public class LineItem {String structure, id, description, quantity, unitPrice, tax, depreciation, rcv;
    void display() {
        System.out.printf("%-8s | %-35s | %-10s | %-8s | %-8s | %-8s | %-10s%n", 
            id, (description.length() > 35 ? description.substring(0, 32) + "..." : description), 
            quantity, unitPrice, tax, depreciation, rcv);
    }
    
}
