package com.demo.ss6_b4;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record TransferRequest(
        @NotBlank(message = "ID tài khoản nguồn không được để trống")
        String senderAccountId,

        @NotBlank(message = "Số tài khoản nhận không được để trống")
        @Pattern(regexp = "^[0-9]{6,15}$", message = "Số tài khoản nhận phải từ 6 đến 15 chữ số")
        String receiverAccountNumber,

        @NotBlank(message = "Mã ngân hàng không được để trống")
        @Pattern(regexp = "^(VCB|TCB|MB|ACB|BIDV|CTG)$", message = "Mã ngân hàng không hợp lệ (chấp nhận: VCB, TCB, MB, ACB, BIDV, CTG)")
        String bankCode,

        @NotNull(message = "Số tiền chuyển khoản không được để trống")
        @DecimalMin(value = "10000.00", message = "Số tiền chuyển khoản tối thiểu là 10,000 VND")
        BigDecimal amount,

        @Size(max = 255, message = "Nội dung chuyển khoản không được vượt quá 255 ký tự")
        String description
) {}
