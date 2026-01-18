package com.example.batch_bug_reproduce.config;

import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Batch configuration for reproducing Spring Batch Issue #5216
 *
 * Follows the exact code structure from the issue:
 * - @StepScope bean with @Value("#{jobParameters['filePath']}") parameter injection
 * - FlatFileItemReader usage
 *
 * @see <a href="https://github.com/spring-projects/spring-batch/issues/5216">GitHub Issue #5216</a>
 */
@Configuration
public class BatchConfiguration {

    @Bean
    @StepScope
    public FlatFileItemReader<String> reader(
            @Value("#{jobParameters['filePath']}") String filePath) {

        System.out.println("=== Reader Bean Creation ===");
        System.out.println("FilePath received: " + filePath);  // According to issue, prints null with startJob()

        if (filePath == null) {
            throw new IllegalArgumentException("filePath is null");
        }

        return new FlatFileItemReaderBuilder<String>()
                .name("reader")
                .resource(new FileSystemResource(filePath))
                .lineMapper((line, lineNumber) -> line)
                .build();
    }

    @Bean
    public Step importStep(JobRepository jobRepository,
                           PlatformTransactionManager transactionManager,
                           FlatFileItemReader<String> reader) {
        return new StepBuilder("importStep", jobRepository)
                .<String, String>chunk(10, transactionManager)
                .reader(reader)
                .writer(items -> System.out.println("Processing: " + items))
                .build();
    }

    @Bean
    public Job testJob(JobRepository jobRepository, Step importStep) {
        return new JobBuilder("testJob", jobRepository)
                .start(importStep)
                .build();
    }
}