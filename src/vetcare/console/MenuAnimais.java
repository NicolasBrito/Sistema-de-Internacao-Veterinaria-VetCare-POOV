package vetcare.console;

import vetcare.dao.AnimalDAO;
import vetcare.modelo.*;
import java.sql.SQLException;
import java.util.List;

public class MenuAnimais {
    private final Entrada entrada;
    private final AnimalDAO dao = new AnimalDAO();

    public MenuAnimais(Entrada entrada) { this.entrada = entrada; }

    public void executar() {
        while (true) {
            System.out.println("\n=== ANIMAIS ===\n1 - Cadastrar\n2 - Pesquisar\n3 - Alterar\n4 - Inativar\n5 - Voltar");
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
        String nome = entrada.obrigatorio("Nome do animal", 100);
        String tutor = entrada.obrigatorio("Nome do tutor", 120);
        String cpf = entrada.obrigatorio("CPF do tutor", 14);
        String contato = entrada.obrigatorio("Contato do tutor", 30);
        EspeciePorte especie = entrada.escolherEnum(EspeciePorte.values(), null, false);
        dao.cadastrar(new Animal(nome, tutor, cpf, contato, especie));
        System.out.println("Animal cadastrado.");
    }

    public List<Animal> pesquisar() throws SQLException {
        System.out.println("\n=== PESQUISAR ANIMAL ===\n1 - Pelo código\n2 - Pelo nome do animal\n3 - Pelo nome/CPF do tutor\n4 - Voltar");
        return switch (entrada.opcao(1, 4)) {
            case 1 -> dao.buscarPorCodigo(entrada.codigo());
            case 2 -> dao.buscarPorNome(entrada.texto("Parte do nome (Enter lista todos)"));
            case 3 -> dao.buscarPorTutor(entrada.texto("Parte do nome ou CPF do tutor"));
            default -> null;
        };
    }

    private void mostrar(List<Animal> lista) {
        if (lista == null) return;
        if (lista.isEmpty()) System.out.println("Nenhum animal encontrado.");
        for (Animal a : lista) {
            System.out.printf("%d | %s | Tutor: %s | CPF: %s | Contato: %s | %s | %s%n",
                    a.getCodigo(), a.getNome(), a.getNomeTutor(), a.getCpfTutor(), a.getContatoTutor(), a.getEspeciePorte(), a.getSituacao());
        }
    }

    public Animal escolher(boolean apenasAtivos) throws SQLException {
        List<Animal> lista = pesquisar();
        if (lista == null) return null;
        if (apenasAtivos) lista = lista.stream().filter(a -> a.getSituacao() == SituacaoCadastro.ATIVO).toList();
        mostrar(lista);
        if (lista.isEmpty()) return null;
        while (true) {
            System.out.println("Escolha um código mostrado acima (0 cancela).");
            String s = entrada.texto("Código");
            if (s.equals("0")) return null;
            for (Animal a : lista) if (a.getCodigo().toString().equals(s)) return a;
            System.out.println("Código não pertence aos resultados.");
        }
    }

    private void alterar() throws SQLException {
        Animal a = escolher(false);
        if (a == null) return;
        String nome = entrada.editar("Nome", a.getNome(), 100);
        String tutor = entrada.editar("Tutor", a.getNomeTutor(), 120);
        String cpf = entrada.editar("CPF", a.getCpfTutor(), 14);
        String contato = entrada.editar("Contato", a.getContatoTutor(), 30);
        EspeciePorte especie = entrada.escolherEnum(EspeciePorte.values(), a.getEspeciePorte(), true);
        a.atualizarDados(nome, tutor, cpf, contato, especie);
        dao.alterar(a);
        System.out.println("Animal alterado.");
    }

    private void inativar() throws SQLException {
        Animal a = escolher(false);
        if (a != null && entrada.confirmar("Inativar " + a.getNome() + "?")) {
            dao.inativar(a.getCodigo());
            System.out.println("Animal inativado.");
        }
    }
}
