package com.zeotap;

import com.zeotap.engine.DatabaseManager;
import com.zeotap.engine.DurableContext;
import com.zeotap.examples.onboarding.EmployeeOnboardingWorkflow;

public class Main {

    public static void main(String[] args) throws Exception {

        DatabaseManager.initialize();

        DurableContext ctx = new DurableContext("workflow1");

        boolean crash = args.length > 0 && args[0].equals("crash");

        EmployeeOnboardingWorkflow.run(ctx, crash);
    }
}
