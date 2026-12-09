package com.example.ewallet.controller;

import com.example.ewallet.dto.response.AdminUserResponse;
import com.example.ewallet.dto.response.ApiResponse;
import com.example.ewallet.dto.response.PageResponse;
import com.example.ewallet.dto.response.TransactionResponse;
import com.example.ewallet.form.LockUserForm;
import com.example.ewallet.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PageResponse<AdminUserResponse>>> listUsers(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {

        PageResponse<AdminUserResponse> data =
                adminService.listUsers(page, size, sort);
        return ResponseEntity.ok(
                ApiResponse.success("Lấy danh sách user thành công", data));
    }

    @PutMapping("/users/{id}/lock")
    public ResponseEntity<ApiResponse<AdminUserResponse>> lockUser(
            @PathVariable Long id,
            @Valid @RequestBody LockUserForm form) {

        AdminUserResponse data = adminService.lockUser(id, form);
        return ResponseEntity.ok(
                ApiResponse.success("Cập nhật trạng thái user thành công", data));
    }

    @GetMapping("/transactions")
    public ResponseEntity<ApiResponse<PageResponse<TransactionResponse>>> listTransactions(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {

        PageResponse<TransactionResponse> data =
                adminService.listTransactions(page, size, sort);
        return ResponseEntity.ok(
                ApiResponse.success("Lấy danh sách giao dịch thành công", data));
    }
}
