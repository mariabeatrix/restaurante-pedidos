package br.gov.ce.pge.pedidos.controller;

import br.gov.ce.pge.pedidos.service.AutenticacaoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AutenticacaoService autenticacao;

    public AuthController(AutenticacaoService autenticacao) {
        this.autenticacao = autenticacao;
    }

    /** Login da equipe. Devolve um token que deve ser enviado nas rotas protegidas. */
    @PostMapping("/funcionario")
    public Map<String, String> entrar(@Valid @RequestBody LoginRequest req) {
        return Map.of("token", autenticacao.entrar(req.numero(), req.senha()));
    }

    public record LoginRequest(@NotBlank String numero, @NotBlank String senha) {}
}