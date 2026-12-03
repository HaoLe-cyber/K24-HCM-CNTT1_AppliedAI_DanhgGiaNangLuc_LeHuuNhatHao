package vn.rikkei.jobmatch.application;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.jobmatch.common.BadRequestException;
import vn.rikkei.jobmatch.common.BusinessException;
import vn.rikkei.jobmatch.common.ResourceNotFoundException;
import vn.rikkei.jobmatch.job.Job;
import vn.rikkei.jobmatch.job.JobRepository;

@Service
@Transactional
public class ApplicationService {

    private static final Set<String> VALID_STATUSES = Set.of("SUBMITTED", "REVIEWING", "REJECTED", "HIRED");

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;

    public ApplicationService(ApplicationRepository applicationRepository, JobRepository jobRepository) {
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
    }

    public ApplicationResponse apply(Long jobId, ApplyRequest req) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tin tuyển dụng id=" + jobId));
        if (!"OPEN".equals(job.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "JOB_CLOSED", "Tin tuyển dụng đã đóng");
        }
        String email = req.candidateEmail().trim().toLowerCase();
        if (applicationRepository.existsByJobIdAndCandidateEmailIgnoreCase(jobId, email)) {
            throw new BusinessException(HttpStatus.CONFLICT, "ALREADY_APPLIED", "Ứng viên đã nộp hồ sơ cho tin này");
        }
        JobApplication a = new JobApplication();
        a.setJob(job);
        a.setCandidateEmail(email);
        a.setStatus("SUBMITTED");
        a.setAppliedAt(LocalDateTime.now().withNano(0));
        return ApplicationResponse.from(applicationRepository.save(a));
    }

    public ApplicationResponse updateStatus(Long id, UpdateApplicationStatusRequest req) {
        JobApplication app = applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ id=" + id));
        String current = app.getStatus();
        String target = req.status();
        boolean allowed = ("SUBMITTED".equals(current) && ("REVIEWING".equals(target) || "REJECTED".equals(target)))
                || ("REVIEWING".equals(current) && ("REJECTED".equals(target) || "HIRED".equals(target)));
        if (!allowed) {
            throw new BusinessException(HttpStatus.CONFLICT, "INVALID_TRANSITION",
                    "Không thể chuyển trạng thái từ " + current + " sang " + target);
        }
        app.setStatus(target);
        if ("HIRED".equals(target)) {
            app.getJob().setStatus("CLOSED");
        }
        return ApplicationResponse.from(applicationRepository.save(app));
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> listByJob(Long jobId, String status) {
        String st = (status == null || status.isBlank()) ? null : status.trim().toUpperCase();
        if (st != null && !VALID_STATUSES.contains(st)) {
            throw new BadRequestException("Trạng thái hồ sơ không hợp lệ: " + status);
        }
        if (!jobRepository.existsById(jobId)) {
            throw new ResourceNotFoundException("Không tìm thấy tin tuyển dụng id=" + jobId);
        }
        List<JobApplication> list = (st == null)
                ? applicationRepository.findByJobIdOrderByAppliedAtAscIdAsc(jobId)
                : applicationRepository.findByJobIdAndStatusOrderByAppliedAtAscIdAsc(jobId, st);
        return list.stream().map(ApplicationResponse::from).toList();
    }
}
