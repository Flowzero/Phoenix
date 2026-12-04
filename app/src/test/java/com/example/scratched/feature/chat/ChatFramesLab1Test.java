package com.example.scratched.feature.chat;

import org.junit.Test;
import java.util.List;

import static org.junit.Assert.*;

/** Lab 1: isolated protocol codec checks, without Android or BLE. */
public class ChatFramesLab1Test {
    @Test public void exactLimitWithFinalFlagRoundTrips() {
        String text = "a".repeat(ChatFrames.MAX_BYTES);
        List<byte[]> frames = ChatFrames.encode(text);
        ChatFrames receiver = new ChatFrames();
        for (int i = 0; i < frames.size(); i++) {
            assertEquals(i == frames.size() - 1 ? text : null, receiver.accept(frames.get(i)));
        }
    }

    // LAB1-U02: a non-final frame cannot consume the entire message budget.
    @Test public void rejectsNonFinalFrameAtExactLimit() {
        List<byte[]> frames = ChatFrames.encode("a".repeat(ChatFrames.MAX_BYTES));
        ChatFrames receiver = new ChatFrames();
        for (int i = 0; i < frames.size() - 1; i++) {
            assertNull(receiver.accept(frames.get(i)));
        }
        byte[] last = frames.get(frames.size() - 1).clone();
        last[0] = 0;
        assertThrows(IllegalArgumentException.class, () -> receiver.accept(last));
    }

    // LAB1-U03: fail explicitly rather than silently replacing malformed text.
    @Test public void rejectsUnpairedUtf16SurrogateWithoutSilentDataLoss() {
        String malformed = String.valueOf((char) 0xD800);
        assertThrows(IllegalArgumentException.class, () -> ChatFrames.encode(malformed));
    }

    @Test public void receiverResetsBetweenCompletedMessages() {
        ChatFrames receiver = new ChatFrames();
        for (String message : new String[]{"Привет", "second", "🙂"}) {
            List<byte[]> frames = ChatFrames.encode(message);
            for (int i = 0; i < frames.size(); i++) {
                assertEquals(i == frames.size() - 1 ? message : null, receiver.accept(frames.get(i)));
            }
        }
    }
}
