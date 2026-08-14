package com.dlara.printagent.model;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class PagamentoFiadoDTO {
    private String paymentGroupId;
    private Long customerId;
    private String customerName;
    private LocalDateTime paymentDateTime;
    private BigDecimal previousBalance;
    private BigDecimal totalPaid;
    private BigDecimal remainingBalance;
    private BigDecimal totalChange;
    private List<PaymentSplitDTO> payments;
    private String operatorName;

    @Data
    public static class PaymentSplitDTO {
        private Long paymentMethodId;
        private String paymentMethodName;
        private BigDecimal amountPaid;
    }
}