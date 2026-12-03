# Bài làm Applied AI

Họ tên:
Mã sinh viên:
Lớp:
Repository: https://github.com/HaoLe-cyber/K24-HCM-CNTT1_AppliedAI_DanhgGiaNangLuc_LeHuuNhatHao.git
Công cụ AI đã dùng (ví dụ ChatGPT, Gemini, Claude, Copilot): Gemini (Antigravity)

## 1. Nhật ký dùng AI (Mục 4.4 – tối thiểu 5 dòng, mỗi dòng đủ 4 cột)

| # | Bạn hỏi / giao việc gì cho AI | AI trả lời / sinh ra gì (tóm tắt) | Bạn giữ, sửa hay bỏ – vì sao | Bạn kiểm chứng bằng cách nào (lệnh, test, kết quả) |
|---|---|---|---|---|
| 1 | Giải thích luồng tìm kiếm `GET /api/jobs` và tìm nguyên nhân lỗi lọc `skill` (B1) và hiển thị tin `CLOSED` (B2) trong `JobRepository`, `JobService` | AI chỉ ra JPQL trong `JobRepository.search` dùng `j.skills = :skill` (so khớp bằng, phân biệt hoa thường) và thiếu điều kiện `j.status = 'OPEN'`, đề xuất dùng `like lower(concat('%', :skill, '%'))` | Giữ sửa JPQL trực tiếp trong `JobRepository.search` để tối thiểu thay đổi và giữ nguyên `getById` cho `GET /api/jobs/{id}` | Viết `BugFixTest.b1_filterBySkillSubstringIgnoreCase` và `b2_listJobsOnlyReturnsOpenJobs`, chạy `.\gradlew.bat test` xanh |
| 2 | Tìm nguyên nhân và sửa lỗi nộp hồ sơ vào tin đã đóng (B3) trong `ApplicationService.apply` | AI chỉ ra `apply` chưa kiểm tra `job.getStatus()`, đề xuất ném `BusinessException(HttpStatus.CONFLICT, "JOB_CLOSED", ...)` trước khi kiểm tra trùng email | Giữ đúng thứ tự kiểm tra `OPEN` trước `ALREADY_APPLIED` để tin đã đóng luôn trả `409 JOB_CLOSED` đúng đặc tả | Viết `BugFixTest.b3_applyToClosedJobReturns409JobClosed`, kiểm tra cả `409 JOB_CLOSED`, `201 SUBMITTED` và `409 ALREADY_APPLIED` |
| 3 | Thiết kế `PATCH /api/applications/{id}/status` và `GET /api/jobs/{id}/applications` (Mục 4.2.1–4.2.2) | AI sinh `UpdateApplicationStatusRequest` với `@Pattern`, logic chuyển trạng thái và đóng tin khi `HIRED` trong `ApplicationService`, cùng truy vấn lọc `status` | Giữ cấu trúc và bổ sung kiểm tra `existsById(jobId)` trước khi trả mảng rỗng, phân tách lỗi `400 VALIDATION_FAILED` (body) và `400 BAD_REQUEST` (query `status`) | Viết `FresherFeatureTest.patchStatus_*` và `getJobApplications_*`, chạy `.\gradlew.bat test` |
| 4 | Thiết kế thống kê `GET /api/jobs/stats` theo 4 cấp độ (Mục 4.2.3) và bộ test Mục 4.2 | AI sinh `JobStatsResponse` và 2 câu JPQL `GROUP BY level` đếm tin `OPEN` và tổng hồ sơ (mọi trạng thái tin) | Giữ nguyên và cố định thứ tự `INTERN, FRESHER, JUNIOR, MIDDLE` bằng danh sách `LEVELS` để luôn đủ 4 dòng kể cả khi bằng 0 | Viết `FresherFeatureTest.getJobStats_allLevelsOrderedAndIncludesClosedJobApplications`, chạy `.\gradlew.bat test bootJar` xanh |
| 5 |  |  |  |  |

## 2. Lỗi đã sửa (Mục 4.1)

| Lỗi | Nguyên nhân (tệp, dòng) | Cách sửa | Test chứng minh |
|---|---|---|---|
| B1 | `src/main/java/vn/rikkei/jobmatch/job/JobRepository.java`, dòng 13–14: câu JPQL dùng `j.skills = :skill` nên chỉ khớp chính xác toàn bộ chuỗi và phân biệt hoa thường | Đổi thành `lower(j.skills) like lower(concat('%', :skill, '%'))` trong `JobRepository.search` | `BugFixTest.b1_filterBySkillSubstringIgnoreCase` |
| B2 | `src/main/java/vn/rikkei/jobmatch/job/JobRepository.java`, dòng 13–14: câu JPQL `search` không lọc `j.status = 'OPEN'` | Thêm điều kiện `j.status = 'OPEN'` vào `JobRepository.search` (giữ nguyên `GET /api/jobs/{id}`) | `BugFixTest.b2_listJobsOnlyReturnsOpenJobs` |
| B3 | `src/main/java/vn/rikkei/jobmatch/application/ApplicationService.java`, dòng 24–36: hàm `apply` không kiểm tra trạng thái `job.getStatus()` | Kiểm tra `!"OPEN".equals(job.getStatus())` sau khi tìm thấy `Job` và ném `BusinessException(HttpStatus.CONFLICT, "JOB_CLOSED", "Tin tuyển dụng đã đóng")` | `BugFixTest.b3_applyToClosedJobReturns409JobClosed` |

## 3. Tính năng AI POST /api/ai/match (Mục 4.3)

### Prompt hệ thống bạn dùng (dán nguyên văn)

### Bạn xử lý thế nào khi mô hình trả sai định dạng, bịa dữ liệu, hoặc dịch vụ lỗi

### Một lần AI (trợ lý lập trình) gợi ý sai và bạn phát hiện ra
