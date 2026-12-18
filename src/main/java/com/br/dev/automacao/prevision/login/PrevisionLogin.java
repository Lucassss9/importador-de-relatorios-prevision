package com.br.dev.automacao.prevision.login;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class PrevisionLogin {
    public void entrarPrevision(Page aba, String url, String email, String senha) {
        aba.navigate(url);

        Locator inputEmail = aba.locator("input[data-cy='login-email']");
        Locator inputSenha = aba.locator("input[data-cy='login-password']");
        Locator botaoAvancar = aba.locator("button:has-text('Avançar')");
        Locator botaoEntrar = aba.locator("button:has-text('Entrar')");
        Locator areaLogada = aba.locator("span.custom-card-title")
                .filter(new Locator.FilterOptions().setHasText("Obra")).first();

        aba.waitForCondition(() ->
                areaLogada.isVisible() || inputEmail.isVisible() || inputSenha.isVisible());

        if (areaLogada.isVisible()) {
            return;
        }

        if (inputEmail.isVisible()) {
            inputEmail.fill(email);
            botaoAvancar.click();
        }

        aba.waitForCondition(() -> areaLogada.isVisible() || inputSenha.isVisible());

        if (areaLogada.isVisible()) {
            return;
        }

        inputSenha.fill(senha);
        botaoEntrar.click();
        areaLogada.waitFor();
    }
}
