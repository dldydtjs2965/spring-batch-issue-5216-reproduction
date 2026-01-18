package com.example.batch_bug_reproduce;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.test.JobOperatorTestUtils;
import org.springframework.batch.test.context.SpringBatchTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Spring Batch Issue #5216 Reproduction Test
 *
 * Issue Description:
 * JobOperatorTestUtils.startJob(JobParameters) fails to propagate parameters to @StepScope beans,
 * causing @Value("#{jobParameters['paramName']}") to resolve as null.
 *
 * Expected Behavior (according to the issue):
 * - startJob(JobParameters) → BUG: filePath is null
 * - startStep() → WORKS: filePath is correctly passed
 *
 * TEST RESULT: Bug was NOT reproduced in Spring Boot 4.0.1 / Spring Batch 6.0.1
 *
 * @see <a href="https://github.com/spring-projects/spring-batch/issues/5216">GitHub Issue #5216</a>
 */
@SpringBatchTest
@SpringBootTest
@TestPropertySource(properties = {"spring.batch.job.enabled=false"})
class JobOperatorTestUtilsBugTest {

    @Autowired
    private JobOperatorTestUtils jobOperatorTestUtils;

    @Autowired
    private Job testJob;

    @TempDir
    Path tempDir;

    private Path testFile;

    @BeforeEach
    void setUp() throws IOException {
        // Create test file as described in the issue
        testFile = tempDir.resolve("test-data.txt");
        Files.write(testFile, List.of("line1", "line2", "line3"));

        // Configure Job
        jobOperatorTestUtils.setJob(testJob);
    }

    /**
     * Issue #5216 Bug Reproduction: JobOperatorTestUtils.startJob(JobParameters)
     *
     * According to the issue:
     * - Using startJob() should result in jobParameters being null in @StepScope beans
     * - Expected to throw "filePath is null" exception
     *
     * If bug is reproduced: Job FAILED or exception thrown
     * If bug is fixed: Job COMPLETED
     *
     * ACTUAL RESULT: Bug NOT reproduced - parameters are correctly passed
     */
    @Test
    @DisplayName("BUG TEST: startJob(JobParameters) - According to issue, parameters should be null")
    void testWithStartJob_ShouldFailIfBugExists() throws Exception {
        JobParameters jobParameters = new JobParametersBuilder()
                .addString("filePath", testFile.toString())
                .addLong("timestamp", System.currentTimeMillis())
                .toJobParameters();

        System.out.println("=== startJob() Test Start ===");
        System.out.println("FilePath to pass: " + testFile.toString());

        // Execute Job with startJob()
        // According to issue: should throw "filePath is null" exception
        JobExecution execution = jobOperatorTestUtils.startJob(jobParameters);

        // Check test result
        System.out.println("=== startJob() Test Result ===");
        System.out.println("Job Status: " + execution.getStatus());

        if (execution.getStatus() == BatchStatus.COMPLETED) {
            System.out.println(">>> Bug NOT reproduced! Parameters passed correctly <<<");
        } else {
            System.out.println(">>> Bug reproduced! Job failed <<<");
            execution.getAllFailureExceptions().forEach(e ->
                    System.out.println("Failure reason: " + e.getMessage()));
        }

        assertEquals(BatchStatus.COMPLETED, execution.getStatus(),
                "Job executed with startJob() should complete (if bug is fixed)");
    }

    /**
     * Comparison Test: JobOperatorTestUtils.startStep()
     *
     * According to the issue, startStep() should work correctly
     */
    @Test
    @DisplayName("COMPARISON: startStep() - Should work correctly")
    void testWithStartStep_ShouldWork() throws Exception {
        JobParameters jobParameters = new JobParametersBuilder()
                .addString("filePath", testFile.toString())
                .addLong("timestamp", System.currentTimeMillis())
                .toJobParameters();

        System.out.println("=== startStep() Test Start ===");
        System.out.println("FilePath to pass: " + testFile.toString());

        // Execute Step with startStep() - According to issue, this should work
        JobExecution execution = jobOperatorTestUtils.startStep("importStep", jobParameters, null);

        System.out.println("=== startStep() Test Result ===");
        System.out.println("Job Status: " + execution.getStatus());

        assertEquals(BatchStatus.COMPLETED, execution.getStatus(),
                "Job executed with startStep() should complete");
    }

    /**
     * Bug Verification Test
     *
     * Compare behavior of startJob() and startStep() to verify bug existence
     */
    @Test
    @DisplayName("BUG VERIFICATION: startJob() vs startStep() behavior comparison")
    void testStartJobVsStartStep_Comparison() throws Exception {
        System.out.println("=== startJob() vs startStep() Comparison Test ===");

        // 1. Test startJob()
        JobParameters params1 = new JobParametersBuilder()
                .addString("filePath", testFile.toString())
                .addLong("timestamp", System.currentTimeMillis())
                .toJobParameters();

        JobExecution startJobExecution = jobOperatorTestUtils.startJob(params1);
        System.out.println("startJob() result: " + startJobExecution.getStatus());

        // 2. Test startStep()
        JobParameters params2 = new JobParametersBuilder()
                .addString("filePath", testFile.toString())
                .addLong("timestamp", System.currentTimeMillis() + 1)
                .toJobParameters();

        JobExecution startStepExecution = jobOperatorTestUtils.startStep("importStep", params2, null);
        System.out.println("startStep() result: " + startStepExecution.getStatus());

        // Comparison result
        System.out.println("\n=== Comparison Result ===");
        if (startJobExecution.getStatus() == startStepExecution.getStatus()) {
            System.out.println(">>> Both methods work identically - No bug <<<");
        } else {
            System.out.println(">>> Methods behave differently - Possible bug <<<");
            System.out.println("startJob(): " + startJobExecution.getStatus());
            System.out.println("startStep(): " + startStepExecution.getStatus());
        }

        assertEquals(startJobExecution.getStatus(), startStepExecution.getStatus(),
                "startJob() and startStep() should return the same result");
    }
}