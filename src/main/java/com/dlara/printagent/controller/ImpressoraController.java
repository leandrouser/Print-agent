package com.dlara.printagent.controller;

import com.dlara.printagent.model.CupomDTO;
import com.dlara.printagent.model.FechamentoCaixaDTO;
import com.dlara.printagent.service.ImpressoraService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import java.util.Arrays;
import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ImpressoraController {

    private final ImpressoraService impressoraService;

    @PostMapping("/imprimir")
    public ResponseEntity<String> imprimir(@RequestBody CupomDTO cupom) {
        try {
            log.info("Recebida solicitacao de impressao - Venda N.: {}", cupom.getNumeroVenda());
            impressoraService.imprimir(cupom);
            log.info("Cupom impresso com sucesso - Venda N.: {}", cupom.getNumeroVenda());
            return ResponseEntity.ok("Cupom impresso com sucesso.");
        } catch (Exception e) {
            log.error("Erro ao imprimir cupom: {}", e.getMessage());
            return ResponseEntity.internalServerError().body("Erro ao imprimir: " + e.getMessage());
        }
    }

    @PostMapping("/fechar-caixa")
    public ResponseEntity<String> fecharCaixa(@RequestBody FechamentoCaixaDTO fechamento) {
        try {
            log.info("Recebida solicitacao de impressao de fechamento - Sessao N.: {}", fechamento.getSessaoId());
            impressoraService.imprimirFechamento(fechamento);
            log.info("Relatorio de fechamento impresso com sucesso - Sessao N.: {}", fechamento.getSessaoId());
            return ResponseEntity.ok("Relatorio de fechamento impresso com sucesso.");
        } catch (Exception e) {
            log.error("Erro ao imprimir fechamento: {}", e.getMessage());
            return ResponseEntity.internalServerError().body("Erro ao imprimir fechamento: " + e.getMessage());
        }
    }

    @GetMapping("/imprimir/impressoras")
    public ResponseEntity<List<String>> listarImpressoras() {
        PrintService[] servicos = PrintServiceLookup.lookupPrintServices(null, null);
        List<String> nomes = Arrays.stream(servicos)
                .map(PrintService::getName)
                .toList();
        return ResponseEntity.ok(nomes);
    }
}