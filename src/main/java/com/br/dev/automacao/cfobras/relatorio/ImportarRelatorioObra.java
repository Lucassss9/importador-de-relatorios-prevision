package com.br.dev.automacao.cfobras.relatorio;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class ImportarRelatorioObra {
    public void importar(Page aba) {
        Locator cardTarefas = aba.locator("#home-card-tarefas");

        Path pasta = Path.of("local", "pendentes");

        boolean apareceu;

        try {
            cardTarefas.waitFor(new Locator.WaitForOptions().setTimeout(25_000));
            apareceu = true;
        } catch (TimeoutError error) {
            apareceu = false;
            throw new TimeoutError("Card de tarefas não encontrado.", error);
        }

        if (apareceu) {
            cardTarefas.click();

            FrameLocator tarefas = aba.frameLocator("iframe[src*='tarefas.html']");
            Locator selecionarObra = tarefas.locator("#obraSelect");
            Locator opcaoDeObras = tarefas.locator("#obraSelect option");
            Locator botaoImportar = tarefas.locator("#btnImport");
            Locator importarArquivo = tarefas.locator("#importFile");
            Locator botaoDoImport = tarefas.locator("#btnDoImport");

            try {
                opcaoDeObras.first().waitFor(new Locator.WaitForOptions()
                        .setState(WaitForSelectorState.ATTACHED));
            } catch (TimeoutError error) {
                apareceu = false;
                throw new TimeoutError("Seletor de obras não encontrado.", error);
            }

            if (apareceu) {
                List<String> obras = opcaoDeObras.allTextContents();

                try (DirectoryStream<Path> arquivos = Files.newDirectoryStream(pasta, "*.xlsx")) {
                    for (Path arquivo : arquivos) {
                        String nomeObra = arquivo.getFileName().toString().replaceFirst("\\.xlsx$", "");
                        if (obras.contains(nomeObra)) {
                            selecionarObra.selectOption(nomeObra);
                            botaoImportar.click();

                            try {
                                importarArquivo.waitFor(new Locator.WaitForOptions().setTimeout(25_000));
                            } catch (TimeoutError error) {
                                apareceu = false;
                                throw new TimeoutError("Botão para importar relatórios não encontrado.", error);
                            }

                            if (apareceu) {
                                AtomicReference<String> mensagem = new AtomicReference<>();

                                aba.onceDialog(alerta -> {
                                    mensagem.set(alerta.message());
                                    alerta.accept();
                                });

                                importarArquivo.setInputFiles(arquivo);
                                botaoDoImport.click();

                                aba.waitForCondition(() -> mensagem.get() != null,
                                        new Page.WaitForConditionOptions().setTimeout(0));
                            }
                        }
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }
}
