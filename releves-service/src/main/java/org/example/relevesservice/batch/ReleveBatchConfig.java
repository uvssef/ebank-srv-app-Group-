package org.example.relevesservice.batch;

import org.example.relevesservice.clients.CustomerRestClient;
import org.example.relevesservice.clients.EbankRestClient;
import org.example.relevesservice.entities.Releve;
import org.example.relevesservice.model.Account;
import org.example.relevesservice.repository.ReleveRepository;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.YearMonth;

// Job Spring Batch : READER (comptes) -> PROCESSOR (relevé) -> WRITER (base de données)
@Configuration
public class ReleveBatchConfig {

    @Bean
    public Job releveJob(JobRepository jobRepository, Step releveStep) {
        return new JobBuilder("releveJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(releveStep)
                .build();
    }

    @Bean
    public Step releveStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
                           ListItemReader<Account> accountReader, ReleveItemProcessor releveProcessor,
                           ItemWriter<Releve> releveWriter) {
        return new StepBuilder("releveStep", jobRepository)
                .<Account, Releve>chunk(5, transactionManager) // traite les comptes par paquets de 5
                .reader(accountReader)
                .processor(releveProcessor)
                .writer(releveWriter)
                .build();
    }

    // READER : la liste des comptes, lue dans ebank-service au lancement du job
    @Bean
    @StepScope
    public ListItemReader<Account> accountReader(EbankRestClient ebankRestClient) {
        return new ListItemReader<>(ebankRestClient.getAccounts());
    }

    // PROCESSOR : le mois (ex. 2026-12) vient des paramètres du job
    @Bean
    @StepScope
    public ReleveItemProcessor releveProcessor(EbankRestClient ebankRestClient, CustomerRestClient customerRestClient,
                                               @Value("#{jobParameters['mois']}") String mois) {
        return new ReleveItemProcessor(ebankRestClient, customerRestClient, YearMonth.parse(mois));
    }

    // WRITER : si le relevé du compte pour ce mois existe déjà (job relancé), on le met à jour
    // au lieu d'en créer un second
    @Bean
    public ItemWriter<Releve> releveWriter(ReleveRepository releveRepository) {
        return chunk -> {
            for (Releve releve : chunk.getItems()) {
                releveRepository.findByAccountIdAndMois(releve.getAccountId(), releve.getMois())
                        .ifPresent(existing -> releve.setId(existing.getId()));
                releveRepository.save(releve);
            }
        };
    }
}
