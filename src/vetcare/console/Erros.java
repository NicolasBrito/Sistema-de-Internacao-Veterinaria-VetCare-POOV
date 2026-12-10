package vetcare.console;

import java.sql.SQLException;

public final class Erros {
    private Erros() { }

    public static void mostrar(Exception e) {
        if (e instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
            System.out.println("Erro: já existe um registro com essa identificação única.");
        } else if (e instanceof SQLException sql) {
            System.out.println("Erro de banco (SQLState " + sql.getSQLState() + "): " + sql.getMessage());
        } else {
            System.out.println("Erro: " + e.getMessage());
        }
    }
}
