package br.gov.ce.pge.pedidos.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Login da equipe: guarda só o hash da senha, limita tentativas e emite tokens com validade. */
@Service
public class AutenticacaoService {

    private static final int MAX_TENTATIVAS = 5;
    private static final Duration BLOQUEIO = Duration.ofMinutes(1);
    private static final Duration VALIDADE_TOKEN = Duration.ofHours(8);

    private final String numeroFuncionario;
    private final String hashSenha;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final Map<String, Instant> tokens = new ConcurrentHashMap<>();
    private final Map<String, Tentativas> tentativas = new ConcurrentHashMap<>();

    private record Tentativas(int falhas, Instant bloqueadoAte) {}

    public AutenticacaoService(@Value("${app.seguranca.funcionario.numero}") String numero,
                               @Value("${app.seguranca.funcionario.senha}") String senha) {
        this.numeroFuncionario = numero;
        this.hashSenha = encoder.encode(senha); // a senha em texto não fica guardada
    }

    public String entrar(String numero, String senha) {
        Instant agora = Instant.now();
        Tentativas t = tentativas.getOrDefault(numero, new Tentativas(0, Instant.EPOCH));
        if (t.bloqueadoAte().isAfter(agora)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Muitas tentativas. Aguarde um minuto.");
        }

        boolean valido = numeroFuncionario.equals(numero) && encoder.matches(senha, hashSenha);
        if (!valido) {
            int falhas = t.falhas() + 1;
            if (falhas >= MAX_TENTATIVAS) {
                tentativas.put(numero, new Tentativas(0, agora.plus(BLOQUEIO)));
            } else {
                tentativas.put(numero, new Tentativas(falhas, Instant.EPOCH));
            }
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Número ou senha inválidos");
        }

        tentativas.remove(numero);
        String token = UUID.randomUUID().toString();
        tokens.put(token, agora.plus(VALIDADE_TOKEN));
        return token;
    }

    public boolean tokenValido(String token) {
        if (token == null) {
            return false;
        }
        Instant validade = tokens.get(token);
        if (validade == null) {
            return false;
        }
        if (validade.isBefore(Instant.now())) {
            tokens.remove(token);
            return false;
        }
        return true;
    }
}