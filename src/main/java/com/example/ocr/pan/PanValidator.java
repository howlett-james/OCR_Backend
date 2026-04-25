package com.example.ocr.pan;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class PanValidator {

    private static final Pattern PAN_PATTERN = Pattern.compile("^[A-Z]{5}[0-9]{4}[A-Z]$");

    public boolean validate(String panNumber) {
        if (panNumber == null || panNumber.isBlank()) return false;
        return PAN_PATTERN.matcher(panNumber.trim()).matches();
    }
}
