package com.example.ewallet.service;

import com.example.ewallet.dto.response.AdminUserResponse;
import com.example.ewallet.dto.response.PageResponse;
import com.example.ewallet.dto.response.TransactionResponse;
import com.example.ewallet.form.LockUserForm;

public interface AdminService {
    PageResponse<AdminUserResponse> listUsers(Integer page, Integer size, String sort);

    AdminUserResponse lockUser(Long targetUserId, LockUserForm form);

    PageResponse<TransactionResponse> listTransactions(Integer page, Integer size, String sort);

}
