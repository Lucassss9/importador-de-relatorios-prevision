package com.br.dev.automacao.prevision.login;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.TimeoutError;

public class PrevisionLogin {
    public void entrarPrevision(Page aba, String url, String email, String senha) {
        aba.navigate(url);

        Locator inputEmail = aba.locator("#input-24");
        Locator inputSenha = aba.locator("input[data-cy='login-password']");
        Locator botaoAvancar = aba.locator("button:has-text('Avançar')");
        Locator botaoEntrar = aba.locator("button:has-text('Entrar')");

        Locator areaLogada = aba.locator("span.project-name").first();

        aba.waitForCondition(() ->
                areaLogada.isVisible() || inputEmail.isVisible() || inputSenha.isVisible()
        );

        if (areaLogada.isVisible()) {
            return;
        }

        boolean apareceu;

        try {
            inputEmail.waitFor(new Locator.WaitForOptions().setTimeout(15_000));
            apareceu = true;
        } catch (TimeoutError error) {
            apareceu = false;
            throw new TimeoutError("Input do Email não encontrado.", error);
        }

        if (apareceu) {
            inputEmail.fill(email);
            botaoAvancar.click();
        }

        try {
            inputSenha.waitFor(new Locator.WaitForOptions().setTimeout(15_000));
            apareceu = true;
        } catch (TimeoutError error) {
            apareceu = false;
            throw new TimeoutError("Input da senha não encontrado.", error);
        }

        if (apareceu) {
            inputSenha.fill(senha);
            botaoEntrar.click();
        }
    }
}
