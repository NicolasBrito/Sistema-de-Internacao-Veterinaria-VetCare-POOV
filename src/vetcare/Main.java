package vetcare;

import vetcare.console.*;
import vetcare.dao.Conexao;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        try (Connection c = Conexao.abrir()) {
            if (!c.isValid(5)) throw new SQLException("Conexão indisponível.");
            System.out.println("Conectado ao PostgreSQL.");
        } catch (SQLException e) {
            Erros.mostrar(e);
            System.out.println("Verifique o PostgreSQL, as variáveis VETCARE_DB_* ou banco.properties e o driver JDBC.");
            return;
        }
        try (Scanner scanner = new Scanner(System.in)) {
            Entrada entrada = new Entrada(scanner);
            MenuAnimais animais = new MenuAnimais(entrada);
            MenuBaias baias = new MenuBaias(entrada);
            MenuInternacoes internacoes = new MenuInternacoes(entrada, animais, baias);
            while (true) {
                System.out.println("\n=== SISTEMA VETCARE ===\n1 - Animais\n2 - Baias (leitos)\n3 - Internações\n4 - Sair");
                switch (entrada.opcao(1, 4)) {
                    case 1 -> animais.executar();
                    case 2 -> baias.executar();
                    case 3 -> internacoes.executar();
                    case 4 -> { System.out.println("Sistema encerrado."); return; }
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println("\nEntrada encerrada.");
        }
    }
}
