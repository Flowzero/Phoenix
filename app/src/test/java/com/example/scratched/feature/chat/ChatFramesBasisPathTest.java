package com.example.scratched.feature.chat;

import org.junit.Test;

/** Lab 3: the same eight basis-path checks, exposed to Gradle/JUnit 4. */
public class ChatFramesBasisPathTest {
    @Test public void p1ShortFrame() { ChatFramesBasisCases.p1ShortFrame(); }
    @Test public void p2LongFrame() { ChatFramesBasisCases.p2LongFrame(); }
    @Test public void p3InvalidFlag() { ChatFramesBasisCases.p3InvalidFlag(); }
    @Test public void p4FinalOverflow() { ChatFramesBasisCases.p4FinalOverflow(); }
    @Test public void p5NonFinalOverflow() { ChatFramesBasisCases.p5NonFinalOverflow(); }
    @Test public void p6NonFinalAccepted() { ChatFramesBasisCases.p6NonFinalAccepted(); }
    @Test public void p7FinalAccepted() { ChatFramesBasisCases.p7FinalAccepted(); }
    @Test public void p8InvalidUtf8() { ChatFramesBasisCases.p8InvalidUtf8(); }
}
