package vetcare.dao;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class Conexao {
    private Conexao() { }

    public static Connection abrir() throws SQLException {
        String url = System.getenv("VETCARE_DB_URL");
        String usuario = System.getenv("VETCARE_DB_USER");
        String senha = System.getenv("VETCARE_DB_PASSWORD");

        // No Docker, as três variáveis são fornecidas pelo Compose; não é
        // necessário copiar o arquivo local (que pode conter credenciais).
        // Fora do Docker, valores ausentes continuam vindo de banco.properties.
        if (url == null || usuario == null || senha == null) {
            Properties config = new Properties();
            try (Reader arquivo = Files.newBufferedReader(Path.of("banco.properties"))) {
                config.load(arquivo);
            } catch (IOException e) {
                throw new SQLException("Não foi possível ler banco.properties na pasta do projeto.", e);
            }
            if (url == null) url = config.getProperty("url");
            if (usuario == null) usuario = config.getProperty("usuario");
            if (senha == null) senha = config.getProperty("senha");
        }
        if (url == null || url.isBlank() || usuario == null || usuario.isBlank() || senha == null) {
            throw new SQLException("Configuração do banco incompleta: informe URL, usuário e senha.");
        }
        // A conexão pertence ao DAO chamador, que a abre em try-with-resources.
        return DriverManager.getConnection(url, usuario, senha);
    }
}
