package com.dlara.printagent.service;

import com.dlara.printagent.model.CupomDTO;
import com.dlara.printagent.model.FechamentoCaixaDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.dlara.printagent.model.PagamentoFiadoDTO;

import javax.print.*;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class ImpressoraService {

    private static final int LARGURA = 42;

    private static final byte[] ESC_INIT      = {0x1B, 0x40};
    private static final byte[] NEGRITO_ON    = {0x1B, 0x45, 0x01};
    private static final byte[] NEGRITO_OFF   = {0x1B, 0x45, 0x00};
    private static final byte[] CENTRALIZAR   = {0x1B, 0x61, 0x01};
    private static final byte[] ESQUERDA      = {0x1B, 0x61, 0x00};
    private static final byte[] CORTE_PARCIAL = {0x1D, 0x56, 0x01};
    private static final byte[] LINHA         = "\n".getBytes();

    @Value("${printer.name}")
    private String nomeDaImpressora;

    // -------------------------------------------------------------------------
    // Públicos
    // -------------------------------------------------------------------------

    public void imprimir(CupomDTO cupom) throws Exception {
        byte[] dados = montarCupom(cupom);
        enviarParaImpressora(dados);
    }

    public void imprimirFechamento(FechamentoCaixaDTO fechamento) throws Exception {
        byte[] dados = montarFechamento(fechamento);
        enviarParaImpressora(dados);
    }

    public void imprimirPagamentoFiado(PagamentoFiadoDTO pagamento) throws Exception {
        byte[] dados = montarPagamentoFiado(pagamento);
        enviarParaImpressora(dados);
    }

    // -------------------------------------------------------------------------
    // Montagem do cupom de venda
    // -------------------------------------------------------------------------

    private byte[] montarCupom(CupomDTO cupom) {
        List<byte[]> partes = new ArrayList<>();

        partes.add(ESC_INIT);

        // Cabeçalho
        partes.add(CENTRALIZAR);
        partes.add(NEGRITO_ON);
        partes.add(linha("D'LARA ENXOVAIS"));
        partes.add(NEGRITO_OFF);
        partes.add(linha("Loja de Enxovais e Bordados"));
        partes.add(linha("CNPJ: 11.725.780/0001-53"));
        partes.add(linha("Tel: (81) 99725-0171"));
        partes.add(linha("Rua Cleto Campelo, 141 - Glória do Goitá/PE"));
        partes.add(LINHA);

        partes.add(separador('='));

        partes.add(NEGRITO_ON);
        partes.add(linha("CUPOM NAO FISCAL"));
        if (cupom.isReimpressao()) {
            partes.add(linha("*** REIMPRESSAO ***"));
        }
        partes.add(NEGRITO_OFF);

        partes.add(separador('='));
        partes.add(ESQUERDA);

        // Dados da venda
        String data = cupom.getDataHora().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String hora = cupom.getDataHora().format(DateTimeFormatter.ofPattern("HH:mm"));
        partes.add(linha(colunas("Data: " + data, "Hora: " + hora)));
        partes.add(linha("Venda N.: " + cupom.getNumeroVenda()));

        if (cupom.getCliente() != null) {
            partes.add(linha("Cliente: " + cupom.getCliente().getNome()));
            if (cupom.getCliente().getTelefone() != null) {
                partes.add(linha("Telefone: " + cupom.getCliente().getTelefone()));
            }
        }

        partes.add(separador('='));

        // Cabeçalho dos itens
        partes.add(linha(String.format("%-3s %-23s %4s %9s", "SEQ", "DESCRICAO", "QTD", "TOTAL")));
        partes.add(separador('-'));

        // Itens
        for (CupomDTO.ItemDTO item : cupom.getItens()) {
            String seq   = String.format("%03d", item.getSequencia());
            String desc  = truncar(item.getDescricao(), 23);
            String qtd   = String.format("%4d", item.getQuantidade());
            String total = formatarValor(item.getValorTotal(), 9);

            partes.add(linha(String.format("%-3s %-23s %4s %9s", seq, desc, qtd, total)));

            if (item.getNomeBordado() != null && !item.getNomeBordado().isBlank()) {
                partes.add(linha("    Bordado: " + item.getNomeBordado()));
            }
        }

        partes.add(separador('-'));

        // Totais
        partes.add(linha(colunasDireita("Subtotal:", formatarValor(cupom.getSubtotal(), 10))));
        partes.add(linha(colunasDireita("Desconto:", formatarValor(cupom.getDesconto(), 10))));
        partes.add(NEGRITO_ON);
        partes.add(linha(colunasDireita("TOTAL:", formatarValor(cupom.getTotal(), 10))));
        partes.add(NEGRITO_OFF);

        partes.add(separador('='));

        // Pagamentos
        partes.add(NEGRITO_ON);
        partes.add(linha("PAGAMENTO"));
        partes.add(NEGRITO_OFF);
        partes.add(separador('-'));

        for (CupomDTO.PagamentoDTO pag : cupom.getPagamentos()) {
            String forma = formatarFormaPagamento(pag.getForma());
            partes.add(linha(colunasDireita(forma + ":", formatarValor(pag.getValor(), 10))));
        }

        if (cupom.getTroco() != null && cupom.getTroco().compareTo(BigDecimal.ZERO) > 0) {
            partes.add(linha(colunasDireita("Troco:", formatarValor(cupom.getTroco(), 10))));
        }

        partes.add(separador('='));

        // Rodapé
        partes.add(CENTRALIZAR);
        partes.add(linha("Obrigado pela preferencia!"));
        partes.add(linha("Volte sempre a"));
        partes.add(linha("D'Lara Enxovais"));
        partes.add(LINHA);
        partes.add(LINHA);

        partes.add(CORTE_PARCIAL);

        return juntar(partes);
    }

    private byte[] montarFechamento(FechamentoCaixaDTO fechamento) {
        List<byte[]> partes = new ArrayList<>();

        partes.add(ESC_INIT);

        // Cabeçalho
        partes.add(CENTRALIZAR);
        partes.add(NEGRITO_ON);
        partes.add(linha("D'LARA ENXOVAIS"));
        partes.add(NEGRITO_OFF);
        partes.add(linha("Loja de Enxovais e Bordados"));
        partes.add(LINHA);
        partes.add(NEGRITO_ON);
        partes.add(linha("RELATORIO DE FECHAMENTO"));
        partes.add(NEGRITO_OFF);
        partes.add(separador('='));

        // Data e sessão
        partes.add(ESQUERDA);
        partes.add(linha("Data: " + formatarDataHora(fechamento.getDataHora())));
        partes.add(linha("Sessao N.: " + fechamento.getSessaoId()));
        partes.add(separador('='));

        // Cabeçalho da tabela
        partes.add(linha(String.format("%-16s %9s %9s", "FORMA", "SISTEMA", "INFORM.")));
        partes.add(separador('-'));

        // Detalhes por método
        for (FechamentoCaixaDTO.DetalheDTO detalhe : fechamento.getDetalhes()) {
            String metodo    = truncar(detalhe.getMetodoPagamento(), 16);
            String sistema   = formatarValor(detalhe.getValorSistema(), 9);
            String informado = formatarValor(detalhe.getValorInformado(), 9);
            partes.add(linha(String.format("%-16s %9s %9s", metodo, sistema, informado)));

            if (detalhe.getDiferenca().compareTo(BigDecimal.ZERO) != 0) {
                String diff = formatarValor(detalhe.getDiferenca().abs(), 9);
                String sinal = detalhe.getDiferenca().compareTo(BigDecimal.ZERO) > 0 ? "+" : "-";
                partes.add(linha("  Diferenca: " + sinal + diff.trim()));
            }
        }

        partes.add(separador('-'));

        // Totais
        partes.add(linha(colunasDireita("Total Sistema:", formatarValor(fechamento.getTotalSistema(), 10))));
        partes.add(linha(colunasDireita("Total Informado:", formatarValor(fechamento.getTotalInformado(), 10))));
        partes.add(NEGRITO_ON);
        partes.add(linha(colunasDireita("Diferenca:", formatarValor(fechamento.getTotalDiferenca().abs(), 10))));
        partes.add(NEGRITO_OFF);

        partes.add(separador('='));

        // Rodapé
        partes.add(CENTRALIZAR);
        partes.add(NEGRITO_ON);
        partes.add(linha("CAIXA FECHADO COM SUCESSO"));
        partes.add(NEGRITO_OFF);
        partes.add(LINHA);
        partes.add(LINHA);
        partes.add(LINHA);

        partes.add(CORTE_PARCIAL);

        return juntar(partes);
    }

    // -------------------------------------------------------------------------
    // Montagem do recibo de pagamento de fiado
    // -------------------------------------------------------------------------

    private byte[] montarPagamentoFiado(PagamentoFiadoDTO pagamento) {
        List<byte[]> partes = new ArrayList<>();

        partes.add(ESC_INIT);

        // Cabeçalho
        partes.add(CENTRALIZAR);
        partes.add(NEGRITO_ON);
        partes.add(linha("D'LARA ENXOVAIS"));
        partes.add(NEGRITO_OFF);
        partes.add(linha("Loja de Enxovais e Bordados"));
        partes.add(linha("CNPJ: 11.725.780/0001-53"));
        partes.add(linha("Tel: (81) 99725-0171"));
        partes.add(LINHA);

        partes.add(separador('='));
        partes.add(NEGRITO_ON);
        partes.add(linha("RECIBO DE PAGAMENTO"));
        partes.add(linha("CREDITO / FIADO"));
        partes.add(NEGRITO_OFF);
        partes.add(separador('='));

        partes.add(ESQUERDA);

        String data = pagamento.getPaymentDateTime().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String hora = pagamento.getPaymentDateTime().format(DateTimeFormatter.ofPattern("HH:mm"));
        partes.add(linha(colunas("Data: " + data, "Hora: " + hora)));

        partes.add(linha("Cliente: " + pagamento.getCustomerName()));
        partes.add(linha("Operador: " + pagamento.getOperatorName()));

        partes.add(separador('-'));

        // Formas de pagamento (suporta split - múltiplas formas)
        if (pagamento.getPayments() != null) {
            for (PagamentoFiadoDTO.PaymentSplitDTO split : pagamento.getPayments()) {
                String forma = formatarFormaPagamento(split.getPaymentMethodName());
                partes.add(linha(colunasDireita(forma + ":", formatarValor(split.getAmountPaid(), 10))));
            }
        }

        partes.add(separador('-'));

        partes.add(linha(colunasDireita("Saldo anterior:", formatarValor(pagamento.getPreviousBalance(), 10))));
        partes.add(NEGRITO_ON);
        partes.add(linha(colunasDireita("Valor pago:", formatarValor(pagamento.getTotalPaid(), 10))));
        partes.add(NEGRITO_OFF);
        partes.add(linha(colunasDireita("Saldo restante:", formatarValor(pagamento.getRemainingBalance(), 10))));

        if (pagamento.getTotalChange() != null && pagamento.getTotalChange().compareTo(BigDecimal.ZERO) > 0) {
            partes.add(linha(colunasDireita("Troco:", formatarValor(pagamento.getTotalChange(), 10))));
        }

        partes.add(separador('='));

        partes.add(CENTRALIZAR);
        partes.add(linha("Obrigado pela preferencia!"));
        partes.add(linha("D'Lara Enxovais"));
        partes.add(LINHA);
        partes.add(LINHA);

        partes.add(CORTE_PARCIAL);

        return juntar(partes);
    }

    // -------------------------------------------------------------------------
    // Utilitários
    // -------------------------------------------------------------------------

    private byte[] linha(String texto) {
        return (texto + "\n").getBytes(Charset.forName("CP850"));
    }

    private byte[] separador(char c) {
        return linha(String.valueOf(c).repeat(LARGURA));
    }

    private String truncar(String texto, int max) {
        if (texto == null) return "";
        return texto.length() > max ? texto.substring(0, max) : texto;
    }

    private String formatarValor(BigDecimal valor, int largura) {
        if (valor == null) valor = BigDecimal.ZERO;
        String formatado = String.format("R$%.2f", valor);
        return String.format("%" + largura + "s", formatado);
    }

    private String colunas(String esquerda, String direita) {
        int espaco = LARGURA - esquerda.length() - direita.length();
        if (espaco < 1) espaco = 1;
        return esquerda + " ".repeat(espaco) + direita;
    }

    private String colunasDireita(String label, String valor) {
        return colunas(label, valor);
    }

    private String formatarFormaPagamento(String forma) {
        if (forma == null) return "N/A";
        return switch (forma.toUpperCase()) {
            case "CASH", "DINHEIRO"                -> "Dinheiro";
            case "PIX"                             -> "PIX";
            case "CARD", "CARTAO", "CREDIT_CARD",
                 "CARTAO_CREDITO"                  -> "Cartao Credito";
            case "DEBIT_CARD", "CARTAO_DEBITO"     -> "Cartao Debito";
            default                                -> forma;
        };
    }

    private String formatarDataHora(String dataHora) {
        try {
            LocalDateTime dt = LocalDateTime.parse(dataHora);
            return dt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        } catch (Exception e) {
            return dataHora;
        }
    }

    private byte[] juntar(List<byte[]> partes) {
        int total = partes.stream().mapToInt(b -> b.length).sum();
        byte[] resultado = new byte[total];
        int pos = 0;
        for (byte[] parte : partes) {
            System.arraycopy(parte, 0, resultado, pos, parte.length);
            pos += parte.length;
        }
        return resultado;
    }

    private void enviarParaImpressora(byte[] dados) throws Exception {
        DocFlavor flavor = DocFlavor.INPUT_STREAM.AUTOSENSE;
        PrintRequestAttributeSet atributos = new HashPrintRequestAttributeSet();

        PrintService[] servicos = PrintServiceLookup.lookupPrintServices(flavor, atributos);

        PrintService impressora = null;
        for (PrintService servico : servicos) {
            if (servico.getName().equalsIgnoreCase(nomeDaImpressora)) {
                impressora = servico;
                break;
            }
        }

        if (impressora == null) {
            throw new Exception("Impressora nao encontrada: " + nomeDaImpressora
                    + ". Impressoras disponiveis: " + listarImpressoras(servicos));
        }

        InputStream input = new ByteArrayInputStream(dados);
        Doc doc = new SimpleDoc(input, flavor, null);

        DocPrintJob job = impressora.createPrintJob();
        job.print(doc, atributos);
    }

    private String listarImpressoras(PrintService[] servicos) {
        StringBuilder sb = new StringBuilder();
        for (PrintService s : servicos) {
            sb.append("[").append(s.getName()).append("] ");
        }
        return sb.toString().trim();
    }
}