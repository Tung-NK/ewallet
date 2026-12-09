package com.example.ewallet.service.impl;

import com.example.ewallet.dto.response.AdminUserResponse;
import com.example.ewallet.dto.response.PageResponse;
import com.example.ewallet.dto.response.TransactionResponse;
import com.example.ewallet.entity.Transaction;
import com.example.ewallet.entity.User;
import com.example.ewallet.entity.UserStatus;
import com.example.ewallet.exception.BusinessException;
import com.example.ewallet.exception.ErrorCode;
import com.example.ewallet.form.LockUserForm;
import com.example.ewallet.repository.TransactionRepository;
import com.example.ewallet.repository.UserRepository;
import com.example.ewallet.security.SecurityUtils;
import com.example.ewallet.service.AdminService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class AdminServiceImpl implements AdminService {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;
    private static final String DEFAULT_SORT_FIELD = "createdAt";
    private static final Sort.Direction DEFAULT_SORT_DIRECTION = Sort.Direction.DESC;

    private static final List<String> USER_ALLOWED_SORT_FIELDS =
            List.of("createdAt", "email", "fullName");
    private static final List<String> TX_ALLOWED_SORT_FIELDS =
            List.of("createdAt", "amount");

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

    public AdminServiceImpl(UserRepository userRepository,
                            TransactionRepository transactionRepository) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
    }


    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> listUsers(Integer page, Integer size, String sort) {
        Pageable pageable = buildPageable(page, size, sort, USER_ALLOWED_SORT_FIELDS);

        Page<User> pageResult = userRepository.findAll(pageable);

        return new PageResponse<>(
                pageResult.getContent().stream().map(this::toAdminUserResponse).toList(),
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                pageResult.isLast());
    }

    @Override
    @Transactional
    public AdminUserResponse lockUser(Long targetUserId, LockUserForm form) {
        Long currentAdminId = SecurityUtils.getCurrentUserId();

        if (targetUserId.equals(currentAdminId)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Admin không thể tự khóa chính mình");
        }

        if (form.getStatus() != UserStatus.ACTIVE
                && form.getStatus() != UserStatus.LOCKED) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Chỉ được đặt trạng thái ACTIVE hoặc LOCKED");
        }

        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        user.setStatus(form.getStatus());
        userRepository.save(user);

        return toAdminUserResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> listTransactions(Integer page, Integer size, String sort) {
        Pageable pageable = buildPageable(page, size, sort, TX_ALLOWED_SORT_FIELDS);

        Page<Transaction> pageResult = transactionRepository.findAll(pageable);

        return new PageResponse<>(
                pageResult.getContent().stream()
                        .map(this::toTransactionResponse)
                        .toList(),
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                pageResult.isLast());
    }

    private Pageable buildPageable(Integer page, Integer size, String sort,
                                   List<String> allowedFields) {
        int safePage = (page == null || page < 0) ? DEFAULT_PAGE : page;
        int safeSize = (size == null || size < 1)
                ? DEFAULT_SIZE
                : Math.min(size, MAX_SIZE);

        return PageRequest.of(safePage, safeSize, parseSort(sort, allowedFields));
    }

    private Sort parseSort(String sort, List<String> allowedFields) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(DEFAULT_SORT_DIRECTION, DEFAULT_SORT_FIELD);
        }

        String[] parts = sort.split(",");
        String field = parts[0].trim();
        String direction = parts.length > 1 ? parts[1].trim() : "desc";

        if (!allowedFields.contains(field)) {
            return Sort.by(DEFAULT_SORT_DIRECTION, DEFAULT_SORT_FIELD);
        }

        Sort.Direction dir = "asc".equalsIgnoreCase(direction)
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        return Sort.by(dir, field);
    }

    private AdminUserResponse toAdminUserResponse(User user) {
        return new AdminUserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole().name(),
                user.getStatus().name(),
                user.getCreatedAt()
                        .toInstant(ZoneOffset.UTC)
                        .truncatedTo(ChronoUnit.SECONDS));
    }

    private TransactionResponse toTransactionResponse(Transaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getTransactionCode(),
                tx.getFromWalletId(),
                tx.getToWalletId(),
                tx.getAmount(),
                tx.getType().name(),
                tx.getStatus().name(),
                tx.getNote(),
                tx.getBalanceAfterFrom(),
                tx.getBalanceAfterTo(),
                tx.getCreatedAt()
                        .toInstant(ZoneOffset.UTC)
                        .truncatedTo(ChronoUnit.SECONDS));
    }
}
