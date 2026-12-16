package com.br.dev.automacao;

import com.br.dev.automacao.cfobras.login.CFObrasLogin;
import com.br.dev.automacao.cfobras.relatorio.ImportarRelatorioObra;
import com.br.dev.automacao.excel.DownloadRelatorio;
import com.br.dev.automacao.navegador.PerfilChrome;
import com.br.dev.automacao.prevision.login.PrevisionLogin;
import com.br.dev.automacao.prevision.relatorio.ExportarRelatorioObra;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

public class Main {
    public static void main(String[] args) {
        PerfilChrome perfilChrome = new PerfilChrome();
        PrevisionLogin previsionLogin = new PrevisionLogin();
        ExportarRelatorioObra exportarRelatorio = new ExportarRelatorioObra();
        DownloadRelatorio relatorio = new DownloadRelatorio();
        CFObrasLogin cfObrasLogin = new CFObrasLogin();
        ImportarRelatorioObra importarRelatorioObra = new ImportarRelatorioObra();

        Playwright playwright = Playwright.create();
        BrowserContext contexto = perfilChrome.abrirChrome(playwright);

        Page aba = contexto.pages().getFirst();
        String urlPrevision = System.getenv("PREVISION_URL");
        String emailPrevision = System.getenv("EMAIL_PREVISION");
        String senhaPrevision = System.getenv("SENHA_PREVISION");

        String urlCF = System.getenv("CF_URL");
        String emailCF = System.getenv("EMAIL_CF");
        String senhaCF = System.getenv("SENHA_CF");

        relatorio.excluirArquivos();
        previsionLogin.entrarPrevision(aba, urlPrevision, emailPrevision, senhaPrevision);
        exportarRelatorio.abrirRelatorio(aba);
        cfObrasLogin.entrarCF(aba, urlCF, emailCF, senhaCF);
        importarRelatorioObra.importar(aba);
    }
}
