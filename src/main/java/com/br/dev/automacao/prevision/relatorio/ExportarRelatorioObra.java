package com.br.dev.automacao.prevision.relatorio;

import com.br.dev.automacao.excel.DownloadRelatorio;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.TimeoutError;
import com.microsoft.playwright.options.AriaRole;

import java.nio.file.Path;

public class ExportarRelatorioObra {
    public void abrirRelatorio(Page aba) {
        DownloadRelatorio downloadRelatorio = new DownloadRelatorio();

        boolean apareceu;

        Locator obraRelatorio = aba.locator("span.project-name")
                .filter(new Locator.FilterOptions().setHasText("SP - 6054 -"));
        Locator botaoMenu = aba.locator("button:has(i.mdi-menu)");
        Locator exportar = aba.locator("[data-cy='feature-newActivitiesExport']");
        Locator dataReferencia = aba.getByLabel("Data de referência");
        Locator botaoExportar = aba.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Exportar").setExact(true));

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
                        Path destino = downloadRelatorio.pastaParaArquivos().resolve(download.suggestedFilename());
                        download.saveAs(destino);
                        aba.pause();
                    }
                }
            }
        }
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