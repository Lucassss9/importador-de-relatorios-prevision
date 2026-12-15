package com.br.dev.automacao.excel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class DownloadRelatorio {
    public Path pastaParaArquivos() {
        Path pasta = Path.of("local", "pendentes");
        boolean existe = Files.exists(pasta);

        try {
            return Files.createDirectories(pasta);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
