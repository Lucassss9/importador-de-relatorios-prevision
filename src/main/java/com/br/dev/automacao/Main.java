package com.br.dev.automacao;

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
        Playwright playwright = Playwright.create();
        BrowserContext contexto = perfilChrome.abrirChrome(playwright);

        Page aba = contexto.pages().getFirst();
        String urlPrevision = System.getenv("PREVISION_URL");
        String email = System.getenv("EMAIL_PREVISION");
        String senha = System.getenv("SENHA_PREVISION");

        relatorio.excluirArquivos();
        previsionLogin.entrarPrevision(aba, urlPrevision, email, senha);
        exportarRelatorio.abrirRelatorio(aba);
    }
}
