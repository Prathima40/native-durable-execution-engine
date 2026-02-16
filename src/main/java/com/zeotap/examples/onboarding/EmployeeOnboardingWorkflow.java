package com.zeotap.examples.onboarding;

import com.zeotap.engine.DurableContext;

import java.util.concurrent.CompletableFuture;

public class EmployeeOnboardingWorkflow {

    public static void run(DurableContext ctx, boolean crash) throws Exception {

        ctx.step(String.class, () -> {
            System.out.println("Creating record");
            Thread.sleep(2000);
            return "EMP001";
        });

        CompletableFuture<Void> laptop =
                CompletableFuture.runAsync(() -> {
                    try {
                        ctx.step(String.class, () -> {
                            System.out.println("Provision Laptop");
                            Thread.sleep(2000);
                            return "LAPTOP_DONE";
                        });
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

        CompletableFuture<Void> access =
                CompletableFuture.runAsync(() -> {
                    try {
                        ctx.step(String.class, () -> {
                            System.out.println("Provision Access");
                            Thread.sleep(2000);
                            return "ACCESS_DONE";
                        });
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

        CompletableFuture.allOf(laptop, access).join();

        if (crash) {
            System.out.println("Simulating crash...");
            System.exit(1);
        }

        ctx.step(String.class, () -> {
            System.out.println("Sending email");
            Thread.sleep(2000);
            return "EMAIL_SENT";
        });
    }
}
