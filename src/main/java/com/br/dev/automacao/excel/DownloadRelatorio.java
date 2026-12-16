package com.br.dev.automacao.excel;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class DownloadRelatorio {
    public Path pastaParaArquivos() {
        Path pasta = Path.of("local", "pendentes");

        try {
            return Files.createDirectories(pasta);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void excluirArquivos() {
        Path pasta = Path.of("local", "pendentes");

        try {
            DirectoryStream<Path> arquivos =  Files.newDirectoryStream(pasta, "cronograma_*.xlsx");

            for (Path arquivo : arquivos) {
                Files.isRegularFile(pasta);
                Files.deleteIfExists(arquivo);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
