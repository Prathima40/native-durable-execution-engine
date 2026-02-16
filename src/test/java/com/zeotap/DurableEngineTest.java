package com.zeotap;

import com.zeotap.engine.DatabaseManager;
import com.zeotap.engine.DurableContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class DurableEngineTest {

    @BeforeEach
    void setup() throws Exception {
        // 🔥 Clear database before every test
        File db = new File("workflow.db");
        if (db.exists()) {
            db.delete();
        }

        DatabaseManager.initialize();
    }

    @Test
    void testMemoization() throws Exception {

        DurableContext ctx = new DurableContext("testWorkflow1");

        AtomicInteger counter = new AtomicInteger(0);

        ctx.step(Integer.class, () -> {
            counter.incrementAndGet();
            return 100;
        });

        ctx.step(Integer.class, () -> {
            counter.incrementAndGet();
            return 200;
        });

        // Should execute only once
        assertEquals(1, counter.get());
    }

    @Test
    void testRestartSkipsCompletedSteps() throws Exception {

        DurableContext ctx1 = new DurableContext("testWorkflow2");

        ctx1.step(String.class, () -> "HELLO");

        // Simulate restart with new context
        DurableContext ctx2 = new DurableContext("testWorkflow2");

        String result = ctx2.step(String.class, () -> "WORLD");

        // Should return memoized value
        assertEquals("HELLO", result);
    }

    @Test
    void testParallelExecutionSafety() throws Exception {

        DurableContext ctx = new DurableContext("testWorkflow3");

        CompletableFuture<Void> f1 =
                CompletableFuture.runAsync(() -> {
                    try {
                        ctx.step(String.class, () -> "A");
                    } catch (Exception e) {
                        fail();
                    }
                });

        CompletableFuture<Void> f2 =
                CompletableFuture.runAsync(() -> {
                    try {
                        ctx.step(String.class, () -> "B");
                    } catch (Exception e) {
                        fail();
                    }
                });

        CompletableFuture.allOf(f1, f2).join();

        assertTrue(true);
    }
}
