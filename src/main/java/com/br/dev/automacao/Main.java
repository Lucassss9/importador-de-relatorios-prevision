package com.br.dev.automacao;

import com.br.dev.automacao.navegador.PerfilChrome;
import com.microsoft.playwright.Playwright;

public class Main {
    public static void main(String[] args) {
        PerfilChrome perfilChrome = new PerfilChrome();
        Playwright playwright = Playwright.create();

        perfilChrome.abrirChrome(playwright);
    }
}
