package com.br.dev.automacao;

import com.br.dev.automacao.cfobras.login.CFObrasLoginHttp;
import com.br.dev.automacao.cfobras.relatorio.ImportarRelatorioObraHttp;
import com.br.dev.automacao.excel.DownloadRelatorio;
import com.br.dev.automacao.navegador.PerfilChrome;
import com.br.dev.automacao.prevision.login.PrevisionLogin;
import com.br.dev.automacao.prevision.relatorio.ExportarRelatorioObra;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

import java.nio.file.Path;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        if (args.length != 0) {
            throw new IllegalArgumentException("Execute sem argumentos enquanto o endpoint de importação está pendente.");
        }

        List<Path> arquivos = baixar(new DownloadRelatorio());
        if (arquivos.isEmpty()) {
            throw new IllegalStateException("Nenhum relatório .xlsx foi baixado do Prevision.");
        }
        for (Path arquivo : arquivos) {
            System.out.println("Relatório baixado: " + arquivo.getFileName());
        }

        String idToken = new CFObrasLoginHttp().entrarCF(
                System.getenv("API_KEY_FIREBASE"), System.getenv("EMAIL_CF"), System.getenv("SENHA_CF"));
        ImportarRelatorioObraHttp consulta = new ImportarRelatorioObraHttp();
        for (ImportarRelatorioObraHttp.Obra obra : consulta.listarObras(idToken)) {
            System.out.printf("%s (%s)%n", obra.nome(), obra.id());
        }
    }

    private static List<Path> baixar(DownloadRelatorio relatorio) {
        relatorio.pastaParaArquivos();
        relatorio.excluirArquivos();

        PerfilChrome perfilChrome = new PerfilChrome();
        try (Playwright playwright = Playwright.create();
             BrowserContext contexto = perfilChrome.abrirChrome(playwright)) {
            Page aba = contexto.pages().getFirst();
            new PrevisionLogin().entrarPrevision(aba, System.getenv("PREVISION_URL"),
                    System.getenv("EMAIL_PREVISION"), System.getenv("SENHA_PREVISION"));
            return new ExportarRelatorioObra().abrirRelatorio(aba);
        }
    }
}
