package com.br.dev.automacao.cfobras.login;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.TimeoutError;

public class CFObrasLogin {
    public void entrarCF(Page aba, String url, String email, String senha) {
        aba.navigate(url);

        Locator inputEmail = aba.locator("#loginEmail");
        Locator inputSenha = aba.locator("#loginSenha");
        Locator botaoEntrar = aba.locator("button:has-text('Entrar')");

        Locator areaLogada = aba.locator("#home-card-tarefas");

        aba.waitForCondition(() ->
                areaLogada.isVisible() || inputEmail.isVisible() || inputSenha.isVisible()
        );

        if(areaLogada.isVisible()) {
            return;
        }

        boolean apareceu;

        try {
            inputEmail.waitFor(new Locator.WaitForOptions().setTimeout(20_000));
            apareceu = true;
        } catch (TimeoutError error) {
            apareceu = false;
            throw new TimeoutError("Área do email não encontrada.", error);
        }

        if (apareceu) {
            inputEmail.fill(email);
            inputSenha.fill(senha);
            botaoEntrar.click();
        }
    }
}
