package in.vrindarajsi.store.modules.reports;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportController {
    private final ReportService reports;
    private final OperationalReportExportService exports;
    public ReportController(ReportService reports, OperationalReportExportService exports) { this.reports = reports; this.exports = exports; }
    @GetMapping("/api/v1/admin/reports/dashboard")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'ORDER_MANAGER')")
    public ReportDtos.Dashboard dashboard() { return reports.dashboard(); }

    @GetMapping(value = "/api/v1/admin/reports/export/{type}", produces = "text/csv")
    @PreAuthorize("hasAnyRole('STORE_ADMIN', 'CATALOG_MANAGER', 'ORDER_MANAGER')")
    public ResponseEntity<String> export(@AuthenticationPrincipal String actorEmail, @org.springframework.web.bind.annotation.PathVariable String type) {
        String normalized = type.toLowerCase(java.util.Locale.ROOT);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=vrindarajsi-" + normalized + ".csv")
                .body(exports.export(actorEmail, type));
    }
}