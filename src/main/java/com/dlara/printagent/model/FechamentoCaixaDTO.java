package com.dlara.printagent.model;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class FechamentoCaixaDTO {

    private Long sessaoId;
    private String dataHora;
    private List<DetalheDTO> detalhes;
    private BigDecimal totalSistema;
    private BigDecimal totalInformado;
    private BigDecimal totalDiferenca;

    @Data
    public static class DetalheDTO {
        private String metodoPagamento;
        private BigDecimal valorSistema;
        private BigDecimal valorInformado;
        private BigDecimal diferenca;
    }
}