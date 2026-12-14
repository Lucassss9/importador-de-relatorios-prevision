package com.br.dev.automacao.navegador;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;

import java.nio.file.Path;
import java.util.List;

public class PerfilChrome {
    public BrowserContext abrirChrome(Playwright playwright) {
        Path pastaPerfil = Path.of("local", "perfil-chrome");
        BrowserType.LaunchPersistentContextOptions opcoes =
                new BrowserType.LaunchPersistentContextOptions()
                        .setChannel("chrome")
                        .setHeadless(false)
                        .setArgs(List.of("--start-maximized"))
                        .setViewportSize(null);

        return playwright.chromium().launchPersistentContext(pastaPerfil, opcoes);
    }
}
