
import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;

import service.AIService;
import exception.AIServiceException;

public class AIResponseParsingTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(
            boolean condition, String message) {

        if (condition) {
            passed++;
            System.out.println("PASS: " + message);
        } else {
            failed++;
            System.out.println("FAIL: " + message);
        }
    }

    private static void checkValid(
            AIService service,
            Method parser,
            String json,
            String expected,
            String label) throws Exception {

        try {

            String result = (String) parser.invoke(service, json);

            check(expected.equals(result), label);

            System.out.println(
                    "  Result: " + result);

        } catch (InvocationTargetException e) {

            check(false, label);

            System.out.println(
                    "  Unexpected exception: "
                            + e.getCause());
        }
    }

    private static void checkInvalid(
            AIService service,
            Method parser,
            String json,
            String label) throws Exception {

        try {

            parser.invoke(service, json);

            check(false, label);

            System.out.println(
                    "  Expected AIServiceException");

        } catch (InvocationTargetException e) {

            Throwable cause = e.getCause();

            check(
                    cause instanceof AIServiceException,
                    label);

            System.out.println(
                    "  Exception: "
                            + cause.getClass().getSimpleName()
                            + ": " + cause.getMessage());
        }
    }

    public static void main(String[] args)
            throws Exception {

        // No ImpactService is required because
        // only the JSON parser is being tested.
        AIService service = new AIService(null);

        Method parser = AIService.class.getDeclaredMethod(
                "readGeminiAdvice",
                String.class);

        parser.setAccessible(true);

        System.out.println(
                "\n=== TEST 1: VALID RESPONSES ===");

        checkValid(
                service, parser,
                """
                        {
                            "candidates": [{
                                "content": {
                                    "parts": [{
                                        "text": "Reduce batch sizes."
                                    }]
                                }
                            }]
                        }
                        """,
                "Reduce batch sizes.",
                "Single text response");

        checkValid(
                service, parser,
                """
                        {
                            "candidates": [{
                                "content": {
                                    "parts": [
                                        {"text": "Reduce waste. "},
                                        {"text": "Track leftovers."}
                                    ]
                                }
                            }]
                        }
                        """,
                "Reduce waste. Track leftovers.",
                "Multiple text parts combined");

        checkValid(
                service, parser,
                """
                        {
                            "candidates": [{
                                "content": {
                                    "parts": [
                                        {
                                            "thought": true,
                                            "text": "Internal reasoning"
                                        },
                                        {
                                            "text": "Prepare smaller batches."
                                        }
                                    ]
                                }
                            }]
                        }
                        """,
                "Prepare smaller batches.",
                "Thought content excluded");

        checkValid(
                service, parser,
                """
                        {
                            "candidates": [{
                                "content": {
                                    "parts": [{
                                        "thought": false,
                                        "text": "Monitor daily leftovers."
                                    }]
                                }
                            }]
                        }
                        """,
                "Monitor daily leftovers.",
                "Normal advice retained");

        checkValid(
                service, parser,
                """
                        {
                            "candidates": [{
                                "content": {
                                    "parts": [
                                        {},
                                        {"text": "Plan portions carefully."}
                                    ]
                                }
                            }]
                        }
                        """,
                "Plan portions carefully.",
                "Non-text part ignored");

        System.out.println(
                "\n=== TEST 2: EMPTY RESPONSES ===");

        checkInvalid(
                service, parser,
                "{}",
                "Missing candidates rejected");

        checkInvalid(
                service, parser,
                "{\"candidates\":[]}",
                "Empty candidates rejected");

        checkInvalid(
                service, parser,
                "{\"candidates\":[{}]}",
                "Missing content rejected");

        checkInvalid(
                service, parser,
                "{\"candidates\":[{\"content\":{}}]}",
                "Missing parts rejected");

        checkInvalid(
                service, parser,
                """
                        {
                            "candidates": [{
                                "content": {
                                    "parts": []
                                }
                            }]
                        }
                        """,
                "Empty parts rejected");

        checkInvalid(
                service, parser,
                """
                        {
                            "candidates": [{
                                "content": {
                                    "parts": [{"text": ""}]
                                }
                            }]
                        }
                        """,
                "Empty advice rejected");

        checkInvalid(
                service, parser,
                """
                        {
                            "candidates": [{
                                "content": {
                                    "parts": [{"text": "   "}]
                                }
                            }]
                        }
                        """,
                "Blank advice rejected");

        checkInvalid(
                service, parser,
                """
                        {
                            "candidates": [{
                                "content": {
                                    "parts": [{
                                        "thought": true,
                                        "text": "Internal reasoning"
                                    }]
                                }
                            }]
                        }
                        """,
                "Thought-only response rejected");

        System.out.println(
                "\n=== TEST 3: MALFORMED RESPONSES ===");

        checkInvalid(
                service, parser,
                "{invalid json",
                "Malformed JSON rejected");

        checkInvalid(
                service, parser,
                "[]",
                "Incorrect root type rejected");

        checkInvalid(
                service, parser,
                "{\"candidates\":\"invalid\"}",
                "Incorrect candidates type rejected");

        checkInvalid(
                service, parser,
                "{\"candidates\":[null]}",
                "Null candidate rejected");

        checkInvalid(
                service, parser,
                """
                        {
                            "candidates": [{
                                "content": {
                                    "parts": [null]
                                }
                            }]
                        }
                        """,
                "Null part rejected");

        System.out.println(
                "\n=== TEST 4: UNEXPECTED FIELD TYPES ===");

        checkInvalid(
                service, parser,
                """
                        {
                            "candidates": [{
                                "content": {
                                    "parts": [{"text": 123}]
                                }
                            }]
                        }
                        """,
                "Numeric advice rejected");

        checkInvalid(
                service, parser,
                """
                        {
                            "candidates": [{
                                "content": {
                                    "parts": [{"text": true}]
                                }
                            }]
                        }
                        """,
                "Boolean advice rejected");

        checkInvalid(
                service, parser,
                """
                        {
                            "candidates": [{
                                "content": {
                                    "parts": [{
                                        "thought": null,
                                        "text": "Advice"
                                    }]
                                }
                            }]
                        }
                        """,
                "Null thought field handled safely");

        System.out.println("\n=== TEST SUMMARY ===");

        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("Total: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }
}
