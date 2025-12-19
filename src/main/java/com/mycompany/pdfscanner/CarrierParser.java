package com.mycompany.pdfscanner;

public interface CarrierParser {
    void parse(String raw, String[] lines, Client c);
}
