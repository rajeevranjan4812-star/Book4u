package com.bookexchange.console;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Book4uConsole Interactive CLI Tests")
class Book4uConsoleTest {

    @Test
    @DisplayName("Console application displays banner and exits cleanly on option 0")
    void testConsoleAppStartAndExit() {
        String simulatedInput = "0\n";
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;

        ByteArrayInputStream testIn = new ByteArrayInputStream(simulatedInput.getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream testOut = new ByteArrayOutputStream();

        try {
            System.setIn(testIn);
            System.setOut(new PrintStream(testOut, true, StandardCharsets.UTF_8));

            assertDoesNotThrow(() -> Book4uConsole.main(new String[0]));

            String output = testOut.toString(StandardCharsets.UTF_8);
            assertTrue(output.contains("Student Peer-to-Peer Book Exchange System (Book4u)"),
                    "Output should include application banner");
            assertTrue(output.contains("MAIN MENU"),
                    "Output should include main menu");
            assertTrue(output.contains("Thank you for using Book4u! Goodbye."),
                    "Output should include goodbye message upon exit");
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
    }

    @Test
    @DisplayName("Console application handles EOF / closed stream gracefully without crashing")
    void testConsoleAppHandlesEofGracefully() {
        String emptyInput = "";
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;

        ByteArrayInputStream testIn = new ByteArrayInputStream(emptyInput.getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream testOut = new ByteArrayOutputStream();

        try {
            System.setIn(testIn);
            System.setOut(new PrintStream(testOut, true, StandardCharsets.UTF_8));

            assertDoesNotThrow(() -> Book4uConsole.main(new String[0]));

            String output = testOut.toString(StandardCharsets.UTF_8);
            assertTrue(output.contains("MAIN MENU"),
                    "Output should display menu before terminating on EOF");
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
    }
}
