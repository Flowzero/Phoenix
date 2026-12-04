package com.example.scratched.feature.chat;

import java.nio.charset.CharacterCodingException;
import java.util.Arrays;
import java.util.Objects;

/** Lab 3: reusable basis-path checks, runnable with or without JUnit. */
public final class ChatFramesBasisCases {
    private ChatFramesBasisCases() {}

    private static void equal(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    private static IllegalArgumentException rejected(Runnable action) {
        try { action.run(); }
        catch (IllegalArgumentException expected) { return expected; }
        throw new AssertionError("Expected IllegalArgumentException");
    }

    // Prepare 1020 bytes without completing the message: 53 * 19 + 13.
    private static ChatFrames almostFull() {
        ChatFrames receiver = new ChatFrames();
        byte[] full = new byte[20];
        Arrays.fill(full, 1, full.length, (byte) 'a');
        for (int i = 0; i < 53; i++) equal(null, receiver.accept(full));
        byte[] tail = new byte[14];
        Arrays.fill(tail, 1, tail.length, (byte) 'a');
        equal(null, receiver.accept(tail));
        return receiver;
    }

    public static void p1ShortFrame() {
        equal(null, rejected(() -> new ChatFrames().accept(new byte[]{1})).getCause());
    }
    public static void p2LongFrame() {
        equal(null, rejected(() -> new ChatFrames().accept(new byte[21])).getCause());
    }
    public static void p3InvalidFlag() {
        equal(null, rejected(() -> new ChatFrames().accept(new byte[]{2, 65})).getCause());
    }
    public static void p4FinalOverflow() {
        ChatFrames receiver = almostFull();
        equal(null, rejected(() -> receiver.accept(new byte[]{1, 65, 65, 65, 65, 65})).getCause());
    }
    public static void p5NonFinalOverflow() {
        ChatFrames receiver = almostFull();
        equal(null, rejected(() -> receiver.accept(new byte[]{0, 65, 65, 65, 65, 65})).getCause());
    }
    public static void p6NonFinalAccepted() {
        ChatFrames receiver = new ChatFrames();
        equal(null, receiver.accept(new byte[]{0, 65}));
        equal("AB", receiver.accept(new byte[]{1, 66}));
    }
    public static void p7FinalAccepted() {
        equal("A", new ChatFrames().accept(new byte[]{1, 65}));
    }
    public static void p8InvalidUtf8() {
        IllegalArgumentException failure = rejected(() -> new ChatFrames().accept(new byte[]{1, (byte) 0xFF}));
        if (!(failure.getCause() instanceof CharacterCodingException)) {
            throw new AssertionError("Expected UTF-8 decoding error", failure);
        }
    }

    public static void main(String[] args) {
        Runnable[] cases = {ChatFramesBasisCases::p1ShortFrame, ChatFramesBasisCases::p2LongFrame,
            ChatFramesBasisCases::p3InvalidFlag, ChatFramesBasisCases::p4FinalOverflow,
            ChatFramesBasisCases::p5NonFinalOverflow, ChatFramesBasisCases::p6NonFinalAccepted,
            ChatFramesBasisCases::p7FinalAccepted, ChatFramesBasisCases::p8InvalidUtf8};
        int failures = 0;
        for (int i = 0; i < cases.length; i++) {
            try { cases[i].run(); System.out.println("P" + (i + 1) + " PASS"); }
            catch (AssertionError | RuntimeException failure) {
                failures++;
                System.out.println("P" + (i + 1) + " FAIL: " + failure);
            }
        }
        System.out.println((cases.length - failures) + "/" + cases.length + " passed");
        if (failures != 0) throw new AssertionError(failures + " failed");
    }
}
