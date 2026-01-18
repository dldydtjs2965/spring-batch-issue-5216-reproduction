# Spring Batch Issue #5216 Reproduction Project

This project attempts to reproduce [Spring Batch Issue #5216](https://github.com/spring-projects/spring-batch/issues/5216).

## Bug Description

According to the issue, `JobOperatorTestUtils.startJob(JobParameters)` fails to propagate job parameters to `@StepScope` beans, causing `@Value("#{jobParameters['paramName']}")` to resolve as `null`.

### Expected Behavior (per issue)

| Method | Expected Result |
|--------|-----------------|
| `startJob(JobParameters)` | BUG: `filePath` is `null` |
| `startStep()` | WORKS: `filePath` is correctly passed |
| `launchJob(String, Properties)` | WORKS: `filePath` is correctly passed |

## Test Result

**Bug was NOT reproduced** in this environment.

All tests pass with `JobOperatorTestUtils.startJob(JobParameters)` correctly propagating parameters to `@StepScope` beans.

```
Tests run: 3, Errors: 0, Skipped: 0, Failures: 0
```

### Test Output

```
=== startJob() Test Start ===
FilePath to pass: /var/.../test-data.txt
=== Reader Bean Creation ===
FilePath received: /var/.../test-data.txt    <-- NOT null
=== startJob() Test Result ===
Job Status: COMPLETED
>>> Bug NOT reproduced! Parameters passed correctly <<<
```

## Environment

| Component | Version |
|-----------|---------|
| Spring Boot | 4.0.1 |
| Spring Batch | 6.0.1 |
| Java | 17+ (tested with 24.0.1) |
| Database | H2 (in-memory) |
| Test Framework | JUnit 5 with `@SpringBatchTest` |

## Project Structure

```
src/
├── main/
│   ├── java/
│   │   └── com/example/batch_bug_reproduce/
│   │       ├── BatchBugReproduceApplication.java
│   │       └── config/
│   │           └── BatchConfiguration.java      # Batch job with @StepScope reader
│   └── resources/
│       └── application.yml
└── test/
    └── java/
        └── com/example/batch_bug_reproduce/
            └── JobOperatorTestUtilsBugTest.java  # Bug reproduction tests
```

## Key Code

### BatchConfiguration.java

```java
@Bean
@StepScope
public FlatFileItemReader<String> reader(
        @Value("#{jobParameters['filePath']}") String filePath) {

    System.out.println("FilePath received: " + filePath);

    if (filePath == null) {
        throw new IllegalArgumentException("filePath is null");
    }

    return new FlatFileItemReaderBuilder<String>()
            .name("reader")
            .resource(new FileSystemResource(filePath))
            .lineMapper((line, lineNumber) -> line)
            .build();
}
```

### Test Method

```java
@Test
void testWithStartJob_ShouldFailIfBugExists() throws Exception {
    JobParameters jobParameters = new JobParametersBuilder()
            .addString("filePath", testFile.toString())
            .addLong("timestamp", System.currentTimeMillis())
            .toJobParameters();

    // According to issue: should throw "filePath is null" exception
    // ACTUAL: Job completes successfully
    JobExecution execution = jobOperatorTestUtils.startJob(jobParameters);

    assertEquals(BatchStatus.COMPLETED, execution.getStatus());
}
```

## Running Tests

```bash
# Run all tests
./mvnw test

# Run specific test class
./mvnw test -Dtest=JobOperatorTestUtilsBugTest
```

## Conclusions

1. **Bug NOT reproduced** in Spring Boot 4.0.1 / Spring Batch 6.0.1
2. Both `startJob()` and `startStep()` correctly propagate parameters to `@StepScope` beans
3. Possible explanations:
   - Bug may have been fixed in this version
   - Bug may require specific conditions not present in this reproduction
   - Original issue may have been in a pre-release or different minor version

## References

- [GitHub Issue #5216](https://github.com/spring-projects/spring-batch/issues/5216)
- [Spring Batch Documentation](https://docs.spring.io/spring-batch/reference/)
- [Spring Boot Documentation](https://docs.spring.io/spring-boot/docs/current/reference/html/)