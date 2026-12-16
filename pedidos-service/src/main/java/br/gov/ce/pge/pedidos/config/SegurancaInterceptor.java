package br.gov.ce.pge.pedidos.config;

import br.gov.ce.pge.pedidos.service.AutenticacaoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@Component
public class SegurancaInterceptor implements HandlerInterceptor {

    /** Rotas que só a equipe pode usar. */
    private static final List<String> ROTAS_DA_EQUIPE = List.of(
            "/cozinha/", "/garcom/", "/pedidos/fila", "/webhook/eventos", "/webhook/historico");

    private final AutenticacaoService autenticacao;
    private final String segredoWebhook;

    public SegurancaInterceptor(AutenticacaoService autenticacao,
                                @Value("${app.webhook.secret}") String segredoWebhook) {
        this.autenticacao = autenticacao;
        this.segredoWebhook = segredoWebhook;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            return true; // pré-verificação do navegador (CORS)
        }
        String caminho = req.getRequestURI();

        // Webhook: só aceita quem conhece o segredo (comparação em tempo constante)
        if (caminho.startsWith("/webhook/status")) {
            String recebido = req.getHeader("X-Webhook-Token");
            if (recebido != null && MessageDigest.isEqual(
                    recebido.getBytes(StandardCharsets.UTF_8),
                    segredoWebhook.getBytes(StandardCharsets.UTF_8))) {
                return true;
            }
            res.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        boolean ehDaEquipe = ROTAS_DA_EQUIPE.stream().anyMatch(caminho::startsWith);
        if (!ehDaEquipe || autenticacao.tokenValido(extrairToken(req))) {
            return true;
        }
        res.sendError(HttpServletResponse.SC_UNAUTHORIZED);
        return false;
    }

    private String extrairToken(HttpServletRequest req) {
        String cabecalho = req.getHeader("Authorization");
        if (cabecalho != null && cabecalho.startsWith("Bearer ")) {
            return cabecalho.substring(7);
        }
        return req.getParameter("token"); // usado pelo canal de tempo real (SSE)
    }
}