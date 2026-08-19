package com.demo.ss6_b4;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Configuration
public class BankingToolConfig {

    private static final BigDecimal MOCK_BALANCE = new BigDecimal("1000000.00");

    @Bean
    public ToolCallback bankTransferTool() {
        return FunctionToolCallback
                .builder("bankTransferTool", (TransferRequest request) -> {
                    System.out.println("[Core Banking] bankTransferTool được kích hoạt");

                    List<String> missingFields = findMissingRequiredFields(request);
                    if (!missingFields.isEmpty()) {
                        System.out.println("[Core Banking] Từ chối giao dịch do thiếu: " + missingFields);
                        return new TransferResponse(
                                null,
                                "FAILED",
                                "Giao dịch bị từ chối: thiếu thông tin bắt buộc " + missingFields
                        );
                    }

                    System.out.println("[Core Banking] senderAccountId = " + request.senderAccountId());
                    System.out.println("[Core Banking] receiverAccountNumber = " + request.receiverAccountNumber());
                    System.out.println("[Core Banking] bankCode = " + request.bankCode());
                    System.out.println("[Core Banking] amount = " + request.amount());

                    if (request.amount().compareTo(MOCK_BALANCE) > 0) {
                        return new TransferResponse(
                                null,
                                "FAILED",
                                "Giao dịch thất bại: Số dư không đủ (Số dư hiện tại: " + MOCK_BALANCE + " VND)"
                        );
                    }

                    String transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

                    return new TransferResponse(
                            transactionId,
                            "SUCCESS",
                            "Chuyển khoản thành công " + request.amount() + " VND tới STK " +
                                    request.receiverAccountNumber() + " (" + request.bankCode() + ")"
                    );
                })
                .description("Thực hiện chuyển khoản ngân hàng tự động. " +
                        "Input bắt buộc gồm senderAccountId, receiverAccountNumber, bankCode, amount; " +
                        "description là tùy chọn. Chỉ dùng tool khi đã có đủ thông tin bắt buộc.")
                .inputType(TransferRequest.class)
                .build();
    }

    private List<String> findMissingRequiredFields(TransferRequest request) {
        List<String> missingFields = new ArrayList<>();

        if (request == null) {
            return List.of("senderAccountId", "receiverAccountNumber", "bankCode", "amount");
        }
        if (isBlank(request.senderAccountId())) {
            missingFields.add("senderAccountId");
        }
        if (isBlank(request.receiverAccountNumber())) {
            missingFields.add("receiverAccountNumber");
        }
        if (isBlank(request.bankCode())) {
            missingFields.add("bankCode");
        }
        if (request.amount() == null) {
            missingFields.add("amount");
        }

        return missingFields;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
