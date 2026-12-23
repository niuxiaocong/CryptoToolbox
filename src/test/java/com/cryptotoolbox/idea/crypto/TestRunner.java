package com.cryptotoolbox.idea.crypto;

import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;

import java.io.PrintWriter;

/**
 * Minimal JUnit Platform runner used by the Gradle {@code cryptoTest} task.
 * Running through JavaExec avoids Gradle's test-worker classpath manifest issues
 * when the project lives under a non-ASCII Windows path.
 */
public final class TestRunner {
    private TestRunner() {
    }

    public static void main(String[] args) {
        LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                .selectors(DiscoverySelectors.selectPackage("com.cryptotoolbox.idea.crypto"))
                .build();
        Launcher launcher = LauncherFactory.create();
        SummaryGeneratingListener listener = new SummaryGeneratingListener();
        launcher.execute(request, listener);

        TestExecutionSummary summary = listener.getSummary();
        PrintWriter out = new PrintWriter(System.out, true);
        summary.printTo(out);
        summary.printFailuresTo(out, 50);
        if (summary.getTestsFoundCount() == 0) {
            out.println("No tests were found.");
            System.exit(2);
        }
        if (summary.getTotalFailureCount() > 0) {
            System.exit(1);
        }
    }
}
