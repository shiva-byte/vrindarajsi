package in.vrindarajsi.store.modules.authentication;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("hasRole('STORE_ADMIN')")
public class StaffAdminController {
    private final StaffAdminService staff;
    public StaffAdminController(StaffAdminService staff) { this.staff = staff; }
    @GetMapping("/api/v1/admin/users") public List<StaffAdminDtos.StaffView> list() { return staff.list(); }
    @PostMapping("/api/v1/admin/users") @ResponseStatus(HttpStatus.CREATED)
    public StaffAdminDtos.StaffView create(@AuthenticationPrincipal String actor, HttpServletRequest request, @Valid @RequestBody StaffAdminDtos.CreateStaffRequest body) { return staff.create(actor, request.getRemoteAddr(), body); }
    @PatchMapping("/api/v1/admin/users/{id}/role")
    public StaffAdminDtos.StaffView role(@AuthenticationPrincipal String actor, HttpServletRequest request, @PathVariable UUID id, @Valid @RequestBody StaffAdminDtos.RoleRequest body) { return staff.changeRole(actor, request.getRemoteAddr(), id, body.role()); }
    @PatchMapping("/api/v1/admin/users/{id}/deactivate")
    public StaffAdminDtos.StaffView deactivate(@AuthenticationPrincipal String actor, HttpServletRequest request, @PathVariable UUID id) { return staff.deactivate(actor, request.getRemoteAddr(), id); }
}