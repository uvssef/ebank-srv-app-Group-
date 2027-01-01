package org.example.relevesservice.batch;

import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

// Lance le job : à la demande (API) ou automatiquement le 1er de chaque mois
@Service
public class ReleveJobService {
    private final JobLauncher jobLauncher;
    private final Job releveJob;

    public ReleveJobService(JobLauncher jobLauncher, Job releveJob) {
        this.jobLauncher = jobLauncher;
        this.releveJob = releveJob;
    }

    public Map<String, Object> run(LocalDate start, LocalDate end) throws Exception {
        JobExecution execution = jobLauncher.run(releveJob, new JobParametersBuilder()
                .addString("start", start.toString())
                .addString("end", end.toString())
                .addLong("time", System.currentTimeMillis()) // paramètre unique = nouvelle exécution
                .toJobParameters());
        long written = execution.getStepExecutions().stream().mapToLong(s -> s.getWriteCount()).sum();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", execution.getStatus().toString());
        result.put("relevesGeneres", written);
        result.put("periode", start + " -> " + end);
        if (execution.getStatus() != BatchStatus.COMPLETED)
            result.put("erreurs", execution.getAllFailureExceptions().stream().map(Throwable::getMessage).toList());
        return result;
    }

    // Relevés du mois précédent, générés le 1er du mois à 2 h
    @Scheduled(cron = "0 0 2 1 * *")
    public void monthly() throws Exception {
        LocalDate firstOfThisMonth = LocalDate.now().withDayOfMonth(1);
        run(firstOfThisMonth.minusMonths(1), firstOfThisMonth.minusDays(1));
    }
}
