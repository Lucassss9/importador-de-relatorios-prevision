package com.br.dev.automacao.prevision.relatorio;

import com.br.dev.automacao.excel.DownloadRelatorio;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.TimeoutError;
import com.microsoft.playwright.options.AriaRole;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ExportarRelatorioObra {
    public List<Path> abrirRelatorio(Page aba) {
        List<Path> relatorios = new ArrayList<>();
        DownloadRelatorio downloadRelatorio = new DownloadRelatorio();

        boolean apareceu;

        Locator obraRelatorio = aba.locator("span.custom-card-title").filter(new Locator.FilterOptions().setHasText("Obra"));
        Locator obraLocator = aba.locator("span[data-cy='project-card-name']");
        Locator botaoMenu = aba.locator("button:has(i.mdi-menu)");
        Locator exportar = aba.locator("[data-cy='feature-newActivitiesExport']");
        Locator dataReferencia = aba.getByLabel("Data de referência");
        Locator botaoExportar = aba.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Exportar").setExact(true));
        Locator botaoVoltar = aba.locator("button:has(i.mdi-backburger)");
        Locator botaoFechar = aba.locator("button.v-app-bar__nav-icon:has(i.mdi-close)");
        Locator voltarHome = aba.locator("div.row.pt-1.flex-column > a[href='/app/home']");

        try {
            obraRelatorio.waitFor(new Locator.WaitForOptions().setTimeout(25_000));
            apareceu = true;
        } catch (TimeoutError error) {
            apareceu = false;
            throw new TimeoutError("Obra não encontrada.", error);
        }

        if (apareceu) {
            obraRelatorio.click();

            try {
                obraLocator.first().waitFor(new Locator.WaitForOptions().setTimeout(25_000));
                apareceu = true;
            } catch (TimeoutError error) {
                apareceu = false;
                throw new TimeoutError("Card da obra não localizado.", error);
            }

            if (apareceu) {
                List<Locator> obras = aba.locator("span[data-cy='project-card-name']").all();
                Iterator<Locator> iterator = obras.iterator();

                while (iterator.hasNext()) {
                    Locator obra = iterator.next();
                    String nomeObra = obra.innerText().split(" - ", 3)[2].toUpperCase();
                    obra.click();

                    try {
                        botaoMenu.waitFor(new Locator.WaitForOptions().setTimeout(25_000));
                        apareceu = true;
                    } catch (TimeoutError error) {
                        apareceu = false;
                        throw new TimeoutError("Botão do menu não encontrado.", error);
                    }

                    if (apareceu) {
                        botaoMenu.click();

                        try {
                            exportar.waitFor(new Locator.WaitForOptions().setTimeout(25_000));
                            apareceu = true;
                        } catch (TimeoutError error) {
                            apareceu = false;
                            throw new TimeoutError("Botão exportar não encontrado.", error);
                        }

                        if (apareceu) {
                            exportar.click();

                            try {
                                dataReferencia.waitFor(new Locator.WaitForOptions().setTimeout(25_000));
                                apareceu = true;
                            } catch (TimeoutError error) {
                                apareceu = false;
                                throw new TimeoutError("Data de referencia não encontrado.", error);
                            }

                            if (apareceu) {
                                ajustarCaixa(aba, "Pacote de trabalho", true);
                                ajustarCaixa(aba, "Serviço", false);
                                ajustarCaixa(aba, "Grupo de replicação", true);
                                ajustarCaixa(aba, "Lote", true);
                                ajustarCaixa(aba, "Nível de atividade", false);
                                ajustarCaixa(aba, "Avanço físico (%)", true);
                                ajustarCaixa(aba, "Datas atuais", true);
                                ajustarCaixa(aba, "Custo vinculado", true);

                                Download download = aba.waitForDownload(() -> botaoExportar.click());
                                Path destino = downloadRelatorio.pastaParaArquivos().resolve(nomeObra + ".xlsx");
                                download.saveAs(destino);
                                relatorios.add(destino);

                                if (iterator.hasNext()) {
                                    botaoVoltar.click();
                                    botaoFechar.click();

                                    try {
                                        voltarHome.waitFor(new Locator.WaitForOptions().setTimeout(25_000));
                                        apareceu = true;
                                    } catch (TimeoutError error) {
                                        apareceu = false;
                                        throw new TimeoutError("Voltar para home não encontrado", error);
                                    }

                                    if (apareceu) {
                                        voltarHome.click();
                                    }

                                    try {
                                        obraRelatorio.waitFor(new Locator.WaitForOptions().setTimeout(25_000));
                                        apareceu = true;
                                    } catch (TimeoutError error) {
                                        apareceu = false;
                                        throw new TimeoutError("Obra não encontrada.", error);
                                    }

                                    if (apareceu) {
                                        obraRelatorio.click();

                                        try {
                                            obraLocator.first().waitFor(new Locator.WaitForOptions().setTimeout(25_000));
                                            apareceu = true;
                                        } catch (TimeoutError error) {
                                            apareceu = false;
                                            throw new TimeoutError("Card da obra não localizado.", error);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return List.copyOf(relatorios);
    }

    private void ajustarCaixa(Page aba, String nome, boolean marcar) {
        Locator caixa = aba.getByLabel(nome,
                new Page.GetByLabelOptions().setExact(true));

        if (caixa.isChecked() != marcar) {
            aba.locator("label")
                    .and(aba.getByText(nome, new Page.GetByTextOptions().setExact(true)))
                    .click();
        }

        aba.waitForCondition(() -> caixa.isChecked() == marcar);
    }
}