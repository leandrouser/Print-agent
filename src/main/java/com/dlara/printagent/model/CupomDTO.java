package com.dlara.printagent.model;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class CupomDTO {

    private Long numeroVenda;
    private LocalDateTime dataHora;
    private ClienteDTO cliente;
    private List<ItemDTO> itens;
    private BigDecimal subtotal;
    private BigDecimal desconto;
    private BigDecimal total;
    private List<PagamentoDTO> pagamentos;
    private BigDecimal troco;

    @Data
    public static class ClienteDTO {
        private String nome;
        private String telefone;
    }

    @Data
    public static class ItemDTO {
        private Integer sequencia;
        private String descricao;
        private String nomeBordado;
        private Integer quantidade;
        private BigDecimal valorTotal;
    }

    @Data
    public static class PagamentoDTO {
        private String forma;
        private BigDecimal valor;
    }
}