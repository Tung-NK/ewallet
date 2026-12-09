package com.example.ewallet.form;

import com.example.ewallet.entity.UserStatus;
import jakarta.validation.constraints.NotNull;

public class LockUserForm {
    @NotNull(message = "Trạng thái không được để trống")
    private UserStatus status;

    public LockUserForm() {
    }

    public LockUserForm(UserStatus status) {
        this.status = status;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }
}
