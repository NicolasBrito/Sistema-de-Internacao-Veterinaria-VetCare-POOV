package vetcare.console;

import vetcare.dao.BaiaDAO;
import vetcare.modelo.*;
import java.sql.SQLException;
import java.util.List;

public class MenuBaias {
    private final Entrada entrada;
    private final BaiaDAO dao = new BaiaDAO();

    public MenuBaias(Entrada entrada) { this.entrada = entrada; }

    public void executar() {
        while (true) {
            System.out.println("\n=== BAIAS ===\n1 - Cadastrar baia\n2 - Pesquisar baias\n3 - Alterar baia\n4 - Inativar baia\n5 - Voltar");
            int op = entrada.opcao(1, 5);
            if (op == 5) return;
            try {
                switch (op) {
                    case 1 -> cadastrar();
                    case 2 -> mostrar(pesquisar());
                    case 3 -> alterar();
                    case 4 -> inativar();
                }
            } catch (SQLException | IllegalStateException | IllegalArgumentException e) {
                Erros.mostrar(e);
            }
        }
    }

    private void cadastrar() throws SQLException {
        String id = entrada.obrigatorio("Identificação", 30);
        TipoBaia tipo = entrada.escolherEnum(TipoBaia.values(), null, false);
        dao.cadastrar(new Baia(id, tipo));
        System.out.println("Baia cadastrada.");
    }

    private List<Baia> pesquisar() throws SQLException {
        System.out.println("\n=== PESQUISAR BAIA ===\n1 - Pelo código\n2 - Pela identificação\n3 - Baias livres (com filtro de tipo)\n4 - Voltar");
        return switch (entrada.opcao(1, 4)) {
            case 1 -> dao.buscarPorCodigo(entrada.codigo());
            case 2 -> dao.buscarPorIdentificacao(entrada.texto("Parte da identificação (Enter lista todas)"));
            case 3 -> dao.buscarLivres(entrada.escolherEnum(TipoBaia.values(), null, true));
            default -> null;
        };
    }

    private void mostrar(List<Baia> lista) {
        if (lista == null) return;
        if (lista.isEmpty()) System.out.println("Nenhuma baia encontrada.");
        for (Baia b : lista) {
            System.out.printf("%d | %s | %s | %s | %s%n", b.getCodigo(), b.getIdentificacao(), b.getTipo(),
                    b.isOcupada() ? "OCUPADA" : "LIVRE", b.getSituacao());
        }
    }

    public Baia escolher(boolean apenasLivres) throws SQLException {
        List<Baia> lista = pesquisar();
        if (lista == null) return null;
        if (apenasLivres) lista = lista.stream().filter(b -> !b.isOcupada() && b.getSituacao() == SituacaoCadastro.ATIVO).toList();
        mostrar(lista);
        if (lista.isEmpty()) return null;
        while (true) {
            String s = entrada.texto("Código mostrado acima (0 cancela)");
            if (s.equals("0")) return null;
            for (Baia b : lista) if (b.getCodigo().toString().equals(s)) return b;
            System.out.println("Código não pertence aos resultados.");
        }
    }

    private void alterar() throws SQLException {
        Baia b = escolher(false);
        if (b == null) return;
        String id = entrada.editar("Identificação", b.getIdentificacao(), 30);
        TipoBaia tipo = entrada.escolherEnum(TipoBaia.values(), b.getTipo(), true);
        b.atualizarDados(id, tipo);
        dao.alterar(b);
        System.out.println("Baia alterada.");
    }

    private void inativar() throws SQLException {
        Baia b = escolher(false);
        if (b != null && entrada.confirmar("Inativar " + b.getIdentificacao() + "?")) {
            b.inativar();
            dao.inativar(b.getCodigo());
            System.out.println("Baia inativada.");
        }
    }
}
