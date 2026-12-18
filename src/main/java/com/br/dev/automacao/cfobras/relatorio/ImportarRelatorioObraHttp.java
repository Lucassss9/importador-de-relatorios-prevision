package com.br.dev.automacao.cfobras.relatorio;

import com.br.dev.automacao.cfobras.login.CFObrasLoginHttp;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ImportarRelatorioObraHttp {
    private static final URI URL_PERFIL = URI.create("https://job.eng.br/api/auth/perfil");
    private static final URI URL_CONSULTA = URI.create(
            "https://firestore.googleapis.com/v1/projects/controle-e4045/databases/(default)/documents:runQuery");
    private static final String URL_IMPORTACAO = "https://job.eng.br/api/tarefas/";
    private static final Duration TEMPO_LIMITE = Duration.ofSeconds(30);
    private static final Duration TEMPO_IMPORTACAO = Duration.ofMinutes(5);
    private static final String CONSULTA_OBRAS = """
            {
              "structuredQuery": {
                "from": [{"collectionId": "apartamentos_empreendimentos"}],
                "select": {"fields": [
                  {"fieldPath": "nome"},
                  {"fieldPath": "obra"},
                  {"fieldPath": "nomesAlternativos"}
                ]}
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

            String resultado = enviar(cliente, consultaObras, "consultar o cadastro de obras");
            List<Obra> obras = new ArrayList<>();
            for (JsonElement item : JsonParser.parseString(resultado).getAsJsonArray()) {
                JsonObject documento = item.getAsJsonObject().getAsJsonObject("document");
                if (documento == null) {
                    continue;
                }

                String caminho = documento.get("name").getAsString();
                String id = caminho.substring(caminho.lastIndexOf('/') + 1);
                JsonObject campos = documento.getAsJsonObject("fields");
                if (campos == null) {
                    continue;
                }

                String nome = textoCampo(campos, "nome");
                if (nome.isBlank()) {
                    nome = textoCampo(campos, "obra");
                }

                List<String> nomes = new ArrayList<>();
                JsonObject campoAlternativos = campos.getAsJsonObject("nomesAlternativos");
                if (campoAlternativos != null) {
                    JsonObject array = campoAlternativos.getAsJsonObject("arrayValue");
                    JsonArray valores = array == null ? null : array.getAsJsonArray("values");
                    if (valores != null) {
                        for (JsonElement valor : valores) {
                            JsonElement texto = valor.getAsJsonObject().get("stringValue");
                            if (texto != null) {
                                nomes.add(texto.getAsString());
                            }
                        }
                    }
                }
                obras.add(new Obra(id, nome, List.copyOf(nomes)));
            }
            return List.copyOf(obras);
        } catch (IOException erro) {
            throw new UncheckedIOException("Falha de comunicação ao listar as obras do CF Obras.", erro);
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("A listagem de obras do CF Obras foi interrompida.", erro);
        }
    }

    public void importar(List<Path> arquivos, CFObrasLoginHttp.Sessao sessao) {
        List<Obra> obras = listarObras(sessao.idToken());
        int falhas = 0;

        try (HttpClient cliente = HttpClient.newHttpClient()) {
            for (Path arquivo : arquivos) {
                try {
                    Obra obra = localizarObra(obras, arquivo);
                    importarArquivo(cliente, sessao.idToken(), obra, arquivo);
                } catch (IOException | RuntimeException erro) {
                    falhas++;
                    System.err.println("Falha ao importar " + arquivo.getFileName() + ": " + erro.getMessage());
                    if (Thread.currentThread().isInterrupted()) {
                        throw new IllegalStateException("Importação interrompida.", erro);
                    }
                } catch (InterruptedException erro) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Importação interrompida.", erro);
                }
            }
        }

        if (falhas > 0) {
            throw new IllegalStateException(falhas + " relatório(s) não foram importados.");
        }
    }

    private Obra localizarObra(List<Obra> obras, Path arquivo) {
        String nomeArquivo = arquivo.getFileName().toString();
        if (!nomeArquivo.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new IllegalArgumentException("O relatório deve ser um arquivo .xlsx.");
        }

        String nome = normalizar(nomeArquivo.substring(0, nomeArquivo.length() - 5));
        List<Obra> correspondencias = obras.stream()
                .filter(obra -> normalizar(obra.nome()).equals(nome)
                        || obra.nomesAlternativos().stream().anyMatch(alternativo -> normalizar(alternativo).equals(nome)))
                .toList();

        if (correspondencias.isEmpty()) {
            throw new IllegalStateException("Obra não encontrada no cadastro do CF Obras.");
        }
        if (correspondencias.size() > 1) {
            throw new IllegalStateException("Mais de uma obra corresponde ao nome do relatório.");
        }
        return correspondencias.getFirst();
    }

    private void importarArquivo(HttpClient cliente, String idToken, Obra obra, Path arquivo)
            throws IOException, InterruptedException {
        String id = URLEncoder.encode(obra.id(), StandardCharsets.UTF_8).replace("+", "%20");
        URI url = URI.create(URL_IMPORTACAO + id + "/importacoes/prevision");
        String limite = UUID.randomUUID().toString();
        String nomeArquivo = Normalizer.normalize(arquivo.getFileName().toString(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^a-zA-Z0-9._ -]", "_");
        String inicio = "--" + limite + "\r\n"
                + "Content-Disposition: form-data; name=\"arquivo\"; filename=\"" + nomeArquivo + "\"\r\n"
                + "Content-Type: application/vnd.openxmlformats-officedocument.spreadsheetml.sheet\r\n\r\n";
        String fim = "\r\n--" + limite + "--\r\n";

        HttpRequest pedido = HttpRequest.newBuilder(url)
                .timeout(TEMPO_IMPORTACAO)
                .header("Authorization", "Bearer " + idToken)
                .header("Content-Type", "multipart/form-data; boundary=" + limite)
                .POST(HttpRequest.BodyPublishers.concat(
                        HttpRequest.BodyPublishers.ofString(inicio),
                        HttpRequest.BodyPublishers.ofFile(arquivo),
                        HttpRequest.BodyPublishers.ofString(fim)))
                .build();

        System.out.println("Importando " + arquivo.getFileName() + " na obra " + obra.id() + "...");
        String corpo = enviar(cliente, pedido, "importar o relatório");
        JsonObject resultado = JsonParser.parseString(corpo).getAsJsonObject();
        if (!resultado.has("ok") || !resultado.get("ok").getAsBoolean()) {
            throw new IllegalStateException("O CF Obras não confirmou a importação.");
        }

        System.out.printf("Importação concluída: %s | %d linhas | %d criados | %d atualizados | %d ignorados%n",
                resultado.get("titulo").getAsString(),
                resultado.get("linhasLidas").getAsInt(),
                resultado.get("criados").getAsInt(),
                resultado.get("atualizados").getAsInt(),
                resultado.getAsJsonObject("ignorados").get("total").getAsInt());
    }

    private String enviar(HttpClient cliente, HttpRequest pedido, String operacao)
            throws IOException, InterruptedException {
        HttpResponse<String> resposta = cliente.send(pedido, HttpResponse.BodyHandlers.ofString());
        if (resposta.statusCode() != 200) {
            String detalhe = "";
            try {
                JsonObject dados = JsonParser.parseString(resposta.body()).getAsJsonObject();
                if (dados.has("erro")) {
                    detalhe = ": " + dados.get("erro").getAsString();
                }
            } catch (JsonParseException | IllegalStateException ignorado) {
            }
            throw new IllegalStateException("Falha ao " + operacao + ". HTTP " + resposta.statusCode() + detalhe);
        }
        return resposta.body();
    }

    private static String textoCampo(JsonObject campos, String campo) {
        JsonObject valor = campos.getAsJsonObject(campo);
        return valor == null || !valor.has("stringValue") ? "" : valor.get("stringValue").getAsString();
    }

    private static String normalizar(String nome) {
        return Normalizer.normalize(nome, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .strip()
                .replaceAll("\\s+", " ")
                .toUpperCase(Locale.ROOT);
    }

    public record Obra(String id, String nome, List<String> nomesAlternativos) {
    }
}
