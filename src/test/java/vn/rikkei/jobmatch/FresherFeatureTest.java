package vn.rikkei.jobmatch;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FresherFeatureTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void patchStatus_validTransitionsAndHiredClosesJob() throws Exception {
        // App 1 (SUBMITTED, job 1) -> REVIEWING
        mvc.perform(patch("/api/applications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"REVIEWING"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.jobId").value(1))
                .andExpect(jsonPath("$.status").value("REVIEWING"));

        mvc.perform(get("/api/jobs/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"));

        // App 1 (REVIEWING, job 1) -> HIRED -> job 1 becomes CLOSED
        mvc.perform(patch("/api/applications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"HIRED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("HIRED"));

        mvc.perform(get("/api/jobs/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mvc.perform(post("/api/jobs/1/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateEmail":"other@example.com"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("JOB_CLOSED"));

        // App 3 (SUBMITTED) -> REJECTED
        mvc.perform(patch("/api/applications/3/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"REJECTED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        // App 2 (REVIEWING) -> REJECTED
        mvc.perform(patch("/api/applications/2/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"REJECTED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
    }

    @Test
    void patchStatus_invalidTransitionsAndErrors() throws Exception {
        // SUBMITTED -> HIRED (not allowed)
        mvc.perform(patch("/api/applications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"HIRED"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("INVALID_TRANSITION"));

        // SUBMITTED -> SUBMITTED (not allowed)
        mvc.perform(patch("/api/applications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"SUBMITTED"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_TRANSITION"));

        // REVIEWING -> SUBMITTED (not allowed)
        mvc.perform(patch("/api/applications/2/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"SUBMITTED"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_TRANSITION"));

        // HIRED -> REJECTED (not allowed)
        mvc.perform(patch("/api/applications/2/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"HIRED"}
                                """))
                .andExpect(status().isOk());

        mvc.perform(patch("/api/applications/2/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"REJECTED"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_TRANSITION"));

        // Not found
        mvc.perform(patch("/api/applications/9999/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"REVIEWING"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        // Validation failed: invalid value, blank, missing field
        mvc.perform(patch("/api/applications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"INVALID"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details[0].field").value("status"));

        mvc.perform(patch("/api/applications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details[0].field").value("status"));

        mvc.perform(patch("/api/applications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details[0].field").value("status"));
    }

    @Test
    void getJobApplications_sortingFilteringAndErrors() throws Exception {
        // Job 2 has app 2 (-50h) and app 3 (-10h)
        mvc.perform(get("/api/jobs/2/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[1].id").value(3));

        mvc.perform(get("/api/jobs/2/applications").param("status", "SUBMITTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(3));

        mvc.perform(get("/api/jobs/2/applications").param("status", "REVIEWING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(2));

        mvc.perform(get("/api/jobs/2/applications").param("status", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // Job 3 has no applications -> empty array
        mvc.perform(get("/api/jobs/3/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Non-existent job -> 404 NOT_FOUND
        mvc.perform(get("/api/jobs/9999/applications"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        // Invalid status filter -> 400 BAD_REQUEST
        mvc.perform(get("/api/jobs/2/applications").param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));
    }

    @Test
    void getJobStats_allLevelsOrderedAndIncludesClosedJobApplications() throws Exception {
        mvc.perform(get("/api/jobs/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byLevel", hasSize(4)))
                .andExpect(jsonPath("$.byLevel[0].level").value("INTERN"))
                .andExpect(jsonPath("$.byLevel[0].openJobs").value(1))
                .andExpect(jsonPath("$.byLevel[0].applications").value(1))
                .andExpect(jsonPath("$.byLevel[1].level").value("FRESHER"))
                .andExpect(jsonPath("$.byLevel[1].openJobs").value(2))
                .andExpect(jsonPath("$.byLevel[1].applications").value(2))
                .andExpect(jsonPath("$.byLevel[2].level").value("JUNIOR"))
                .andExpect(jsonPath("$.byLevel[2].openJobs").value(1))
                .andExpect(jsonPath("$.byLevel[2].applications").value(0))
                .andExpect(jsonPath("$.byLevel[3].level").value("MIDDLE"))
                .andExpect(jsonPath("$.byLevel[3].openJobs").value(0))
                .andExpect(jsonPath("$.byLevel[3].applications").value(0));

        // Transition app 2 (FRESHER job 2) to HIRED -> closes job 2, applications count remains 2
        mvc.perform(patch("/api/applications/2/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"HIRED"}
                                """))
                .andExpect(status().isOk());

        mvc.perform(get("/api/jobs/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byLevel[1].level").value("FRESHER"))
                .andExpect(jsonPath("$.byLevel[1].openJobs").value(1))
                .andExpect(jsonPath("$.byLevel[1].applications").value(2));
    }
}
