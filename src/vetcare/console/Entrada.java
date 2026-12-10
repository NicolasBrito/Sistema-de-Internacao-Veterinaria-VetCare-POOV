package vetcare.console;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Scanner;

public class Entrada {
    public static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private final Scanner scanner;

    public Entrada(Scanner scanner) { this.scanner = scanner; }

    public String texto(String mensagem) {
        System.out.print(mensagem + ": ");
        return scanner.nextLine().trim();
    }

    public String obrigatorio(String mensagem, int maximo) {
        while (true) {
            String s = texto(mensagem);
            if (!s.isBlank() && s.length() <= maximo) return s;
            System.out.println("Informe de 1 a " + maximo + " caracteres.");
        }
    }

    public String editar(String mensagem, String atual, int maximo) {
        while (true) {
            String s = texto(mensagem + " [" + atual + "] (Enter mantém)");
            if (s.isEmpty()) return atual;
            if (s.length() <= maximo) return s;
            System.out.println("Máximo de " + maximo + " caracteres.");
        }
    }

    public int opcao(int minimo, int maximo) {
        while (true) {
            try {
                int n = Integer.parseInt(texto("Opção"));
                if (n >= minimo && n <= maximo) return n;
            } catch (NumberFormatException e) { }
            System.out.println("Escolha um número entre " + minimo + " e " + maximo + ".");
        }
    }

    public long codigo() {
        while (true) {
            try {
                long n = Long.parseLong(texto("Código"));
                if (n > 0) return n;
            } catch (NumberFormatException e) { }
            System.out.println("Informe um código inteiro positivo.");
        }
    }

    public double dinheiro(String mensagem) {
        while (true) {
            try {
                BigDecimal n = new BigDecimal(texto(mensagem).replace(',', '.'));
                if (n.signum() >= 0 && n.compareTo(new BigDecimal("99999999.99")) <= 0
                        && n.stripTrailingZeros().scale() <= 2) return n.doubleValue();
            } catch (NumberFormatException e) { }
            System.out.println("Informe um valor de 0 a 99999999,99, com até duas casas decimais.");
        }
    }

    public LocalDate dataOpcional(String mensagem) {
        while (true) {
            String s = texto(mensagem + " (dd/MM/yyyy ou Enter)");
            if (s.isEmpty()) return null;
            try { return LocalDate.parse(s, DATA); }
            catch (DateTimeParseException e) { System.out.println("Data inválida."); }
        }
    }

    public <E extends Enum<E>> E escolherEnum(E[] valores, E atual, boolean aceitarZero) {
        for (int i = 0; i < valores.length; i++) System.out.println((i + 1) + " - " + valores[i]);
        if (aceitarZero) System.out.println("0 - " + (atual == null ? "Todos" : "Manter " + atual));
        int n = opcao(aceitarZero ? 0 : 1, valores.length);
        return n == 0 ? atual : valores[n - 1];
    }

    public boolean confirmar(String mensagem) {
        while (true) {
            String s = texto(mensagem + " (S/N)");
            if (s.equalsIgnoreCase("s")) return true;
            if (s.equalsIgnoreCase("n")) return false;
            System.out.println("Responda S ou N.");
        }
    }
}
