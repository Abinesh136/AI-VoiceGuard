package com.voiceguard.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.voiceguard.dto.CallRequest;
import com.voiceguard.enums.CallStatus;
import com.voiceguard.exception.BadRequestException;

/**
 * Parses CSV files containing simulated call records into CallRequest objects.
 */
public final class CsvCallParser {

    private static final int REQUIRED_MIN_COLUMNS = 9;

    private CsvCallParser() {
    }

    public static ParseResult parse(InputStream inputStream) {
        List<CallRequest> parsedCalls = new ArrayList<>();
        List<String> rowErrors = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {

            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                throw new BadRequestException("CSV file is empty");
            }

            String line;
            int rowNumber = 1;
            while ((line = reader.readLine()) != null) {
                rowNumber++;
                if (line.isBlank()) {
                    continue;
                }
                try {
                    List<String> cols = splitCsvLine(line);
                    if (cols.size() < REQUIRED_MIN_COLUMNS) {
                        rowErrors.add("Row " + rowNumber + ": expected at least "
                                + REQUIRED_MIN_COLUMNS + " columns, found " + cols.size());
                        continue;
                    }
                    CallRequest req = mapColumns(cols);
                    parsedCalls.add(req);
                } catch (Exception ex) {
                    rowErrors.add("Row " + rowNumber + ": " + ex.getMessage());
                }
            }
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read CSV file: " + ex.getMessage());
        }

        return new ParseResult(parsedCalls, rowErrors);
    }

    private static CallRequest mapColumns(List<String> cols) {
        CallRequest req = new CallRequest();
        req.setCallId(requireText(cols.get(0), "callId"));
        req.setAgentId(requireText(cols.get(1), "agentId"));
        req.setCustomerRef(requireText(cols.get(2), "customerRef"));
        req.setCallStatus(CallStatus.valueOf(requireText(cols.get(3), "callStatus").toUpperCase()));
        req.setLanguage(requireText(cols.get(4), "language"));
        req.setDurationSeconds(Integer.parseInt(requireText(cols.get(5), "durationSeconds")));
        req.setTotalLatencyMs(Long.parseLong(requireText(cols.get(6), "totalLatencyMs")));
        req.setCallCost(new BigDecimal(requireText(cols.get(7), "callCost")));
        req.setCallStartTime(LocalDateTime.parse(requireText(cols.get(8), "callStartTime")));

        req.setCallEndTime(optionalText(cols, 9) != null ? LocalDateTime.parse(cols.get(9).trim()) : null);
        req.setFailureReason(optionalText(cols, 10));
        req.setReferenceTranscript(optionalText(cols, 11));
        req.setAsrTranscript(optionalText(cols, 12));
        req.setLlmResponse(optionalText(cols, 13));
        req.setSimulated(true);
        return req;
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be blank");
        }
        return value.trim();
    }

    private static String optionalText(List<String> cols, int index) {
        if (index >= cols.size()) {
            return null;
        }
        String val = cols.get(index).trim();
        return val.isEmpty() ? null : val;
    }

    private static List<String> splitCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        fields.add(current.toString());
        return fields;
    }

    public static class ParseResult {
        private final List<CallRequest> calls;
        private final List<String> errors;

        public ParseResult(List<CallRequest> calls, List<String> errors) {
            this.calls = calls;
            this.errors = errors;
        }

        public List<CallRequest> getCalls() {
            return calls;
        }

        public List<String> getErrors() {
            return errors;
        }
    }
}
