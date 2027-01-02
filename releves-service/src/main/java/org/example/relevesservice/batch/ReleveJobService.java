package org.example.relevesservice.batch;

import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

// Lance le job pour un mois : à la demande (API) ou automatiquement le 1er de chaque mois
@Service
public class ReleveJobService {
    private final JobLauncher jobLauncher;
    private final Job releveJob;

    public ReleveJobService(JobLauncher jobLauncher, Job releveJob) {
        this.jobLauncher = jobLauncher;
        this.releveJob = releveJob;
    }

    public Map<String, Object> run(YearMonth mois) throws Exception {
        JobExecution execution = jobLauncher.run(releveJob, new JobParametersBuilder()
                .addString("mois", mois.toString())
                .addLong("time", System.currentTimeMillis()) // permet de relancer le même mois
                .toJobParameters());
        long written = execution.getStepExecutions().stream().mapToLong(StepExecution::getWriteCount).sum();
        long filtered = execution.getStepExecutions().stream().mapToLong(StepExecution::getFilterCount).sum();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", execution.getStatus().toString());
        result.put("mois", mois.toString());
        result.put("relevesGeneres", written);
        result.put("comptesSansOperation", filtered);
        if (execution.getStatus() != BatchStatus.COMPLETED)
            result.put("erreurs", execution.getAllFailureExceptions().stream().map(Throwable::getMessage).toList());
        return result;
    }

    // Relevés du mois précédent, générés le 1er du mois à 2 h
    @Scheduled(cron = "0 0 2 1 * *")
    public void monthly() throws Exception {
        run(YearMonth.now().minusMonths(1));
    }
}
