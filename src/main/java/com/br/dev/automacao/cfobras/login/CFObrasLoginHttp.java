package com.br.dev.automacao.cfobras.login;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

public class CFObrasLoginHttp {
    private static final String URL_LOGIN = "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=";
    private static final String URL_RENOVACAO = "https://securetoken.googleapis.com/v1/token?key=";
    private static final Duration TEMPO_LIMITE = Duration.ofSeconds(30);

    public String entrarCF(String apiKey, String email, String senha) {
        return iniciarSessao(apiKey, email, senha).idToken();
    }

    public Sessao iniciarSessao(String apiKey, String email, String senha) {
        conferirVariavel(apiKey, "API_KEY_FIREBASE");
        conferirVariavel(email, "EMAIL_CF");
        conferirVariavel(senha, "SENHA_CF");
        JsonObject dados = new JsonObject();
        dados.addProperty("email", email);
        dados.addProperty("password", senha);
        dados.addProperty("returnSecureToken", true);

        JsonObject resposta = enviar(URL_LOGIN + codificar(apiKey), "application/json", dados.toString(),
                "entrar no CF Obras");
        Sessao sessao = new Sessao(apiKey);
        sessao.atualizar(resposta, "idToken", "refreshToken", "expiresIn");
        return sessao;
    }

    private static void conferirVariavel(String valor, String nome) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Variável de ambiente ausente: " + nome);
        }
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }

    private static JsonObject enviar(String url, String tipo, String corpo, String operacao) {
        try (HttpClient cliente = HttpClient.newHttpClient()) {
            HttpRequest pedido = HttpRequest.newBuilder(URI.create(url))
                    .timeout(TEMPO_LIMITE).header("Content-Type", tipo)
                    .POST(HttpRequest.BodyPublishers.ofString(corpo)).build();
            HttpResponse<String> resposta = cliente.send(pedido, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() != 200) {
                throw new IllegalStateException("Falha ao " + operacao + ". HTTP " + resposta.statusCode() + ".");
            }
            return JsonParser.parseString(resposta.body()).getAsJsonObject();
        } catch (IOException erro) {
            throw new UncheckedIOException("Falha de comunicação ao " + operacao + ".", erro);
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("A operação de " + operacao + " foi interrompida.", erro);
        }
    }

    public static final class Sessao {
        private final String apiKey;
        private String idToken;
        private String refreshToken;
        private Instant expiraEm;

        private Sessao(String apiKey) {
            this.apiKey = apiKey;
        }

        public synchronized String idToken() {
            if (!Instant.now().isBefore(expiraEm.minusSeconds(60))) {
                String corpo = "grant_type=refresh_token&refresh_token=" + codificar(refreshToken);
                JsonObject renovacao = enviar(URL_RENOVACAO + codificar(apiKey), "application/x-www-form-urlencoded",
                        corpo, "renovar a sessão do CF Obras");
                atualizar(renovacao, "id_token", "refresh_token", "expires_in");
            }
            return idToken;
        }

        private void atualizar(JsonObject resposta, String campoId, String campoRefresh, String campoExpira) {
            if (!resposta.has(campoId) || !resposta.has(campoRefresh) || !resposta.has(campoExpira)) {
                throw new IllegalStateException("O Firebase não retornou todos os dados da sessão do CF Obras.");
            }
            idToken = resposta.get(campoId).getAsString();
            refreshToken = resposta.get(campoRefresh).getAsString();
            expiraEm = Instant.now().plusSeconds(resposta.get(campoExpira).getAsLong());
        }
    }
}
