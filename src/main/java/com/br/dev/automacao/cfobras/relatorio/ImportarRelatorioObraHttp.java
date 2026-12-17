package com.br.dev.automacao.cfobras.relatorio;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class ImportarRelatorioObraHttp {
    private static final URI URL_PERFIL = URI.create("https://job.eng.br/api/auth/perfil");
    private static final URI URL_CONSULTA = URI.create(
            "https://firestore.googleapis.com/v1/projects/controle-e4045/databases/(default)/documents:runQuery");
    private static final Duration TEMPO_LIMITE = Duration.ofSeconds(30);
    private static final String CONSULTA_OBRAS = """
            {
              "structuredQuery": {
                "from": [{"collectionId": "tarefas"}],
                "select": {"fields": [{"fieldPath": "title"}]},
                "orderBy": [{"field": {"fieldPath": "created"}, "direction": "DESCENDING"}]
              }
            }
            """;

    public List<Obra> listarObras(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new IllegalArgumentException("Token do CF Obras ausente.");
        }

        String autorizacao = "Bearer " + idToken;
        try (HttpClient cliente = HttpClient.newHttpClient()) {
            HttpRequest consultaPerfil = HttpRequest.newBuilder(URL_PERFIL)
                    .timeout(TEMPO_LIMITE)
                    .header("Authorization", autorizacao)
                    .GET()
                    .build();

            String perfil = enviar(cliente, consultaPerfil, "consultar o perfil do CF Obras");
            JsonObject usuario = JsonParser.parseString(perfil).getAsJsonObject().getAsJsonObject("usuario");
            JsonElement tipo = usuario == null ? null : usuario.get("tipo");
            if (tipo == null || !tipo.isJsonPrimitive() || !"Master".equals(tipo.getAsString())) {
                throw new IllegalStateException("A conta possui recorte de obras no CF Obras. "
                        + "A listagem do catálogo completo está disponível para o perfil Master.");
            }

            HttpRequest consultaObras = HttpRequest.newBuilder(URL_CONSULTA)
                    .timeout(TEMPO_LIMITE)
                    .header("Authorization", autorizacao)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(CONSULTA_OBRAS))
                    .build();

            String resultado = enviar(cliente, consultaObras, "listar as obras de Tarefas");
            List<Obra> obras = new ArrayList<>();
            for (JsonElement item : JsonParser.parseString(resultado).getAsJsonArray()) {
                JsonObject documento = item.getAsJsonObject().getAsJsonObject("document");
                if (documento == null) {
                    continue;
                }

                String caminho = documento.get("name").getAsString();
                String id = caminho.substring(caminho.lastIndexOf('/') + 1);
                JsonObject campos = documento.getAsJsonObject("fields");
                JsonObject titulo = campos == null ? null : campos.getAsJsonObject("title");
                String nome = titulo == null ? "(sem título)" : titulo.get("stringValue").getAsString();
                obras.add(new Obra(id, nome));
            }
            return List.copyOf(obras);
        } catch (IOException erro) {
            throw new UncheckedIOException("Falha de comunicação ao listar as obras do CF Obras.", erro);
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("A listagem de obras do CF Obras foi interrompida.", erro);
        }
    }

    private String enviar(HttpClient cliente, HttpRequest pedido, String operacao)
            throws IOException, InterruptedException {
        HttpResponse<String> resposta = cliente.send(pedido, HttpResponse.BodyHandlers.ofString());
        if (resposta.statusCode() != 200) {
            throw new IllegalStateException("Falha ao " + operacao + ". HTTP " + resposta.statusCode());
        }
        return resposta.body();
    }

    public record Obra(String id, String nome) {
    }
}
