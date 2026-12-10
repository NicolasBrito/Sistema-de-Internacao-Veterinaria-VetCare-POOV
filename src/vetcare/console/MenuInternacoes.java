package vetcare.console;

import vetcare.dao.InternacaoDAO;
import vetcare.modelo.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class MenuInternacoes {
    private final Entrada entrada;
    private final MenuAnimais menuAnimais;
    private final MenuBaias menuBaias;
    private final InternacaoDAO dao = new InternacaoDAO();

    public MenuInternacoes(Entrada entrada, MenuAnimais menuAnimais, MenuBaias menuBaias) {
        this.entrada = entrada;
        this.menuAnimais = menuAnimais;
        this.menuBaias = menuBaias;
    }

    public void executar() {
        while (true) {
            System.out.println("\n=== INTERNAÇÕES ===\n1 - Abrir internação\n2 - Lançar procedimento\n3 - Encerrar internação (alta/óbito + fatura)\n4 - Pesquisar internações / prontuários\n5 - Voltar");
            int op = entrada.opcao(1, 5);
            if (op == 5) return;
            try {
                switch (op) {
                    case 1 -> abrir();
                    case 2 -> lancarProcedimento();
                    case 3 -> encerrar();
                    case 4 -> pesquisar();
                }
            } catch (SQLException | IllegalStateException | IllegalArgumentException e) {
                Erros.mostrar(e);
            }
        }
    }

    private void abrir() throws SQLException {
        Animal animal = null;
        Baia baia = null;
        while (true) {
            System.out.println("\n=== ABRIR INTERNAÇÃO ===");
            System.out.println("Animal: " + (animal == null ? "não selecionado" : animal.getNome()));
            System.out.println("Baia: " + (baia == null ? "não selecionada" : baia.getIdentificacao()));
            System.out.println("1 - Pesquisar e escolher animal\n2 - Pesquisar e escolher baia livre\n3 - Informar veterinário e confirmar\n4 - Voltar");
            switch (entrada.opcao(1, 4)) {
                case 1 -> animal = menuAnimais.escolher(true);
                case 2 -> baia = menuBaias.escolher(true);
                case 3 -> {
                    if (animal == null || baia == null) {
                        System.out.println("Selecione o animal e a baia antes de confirmar.");
                        continue;
                    }
                    String vet = entrada.obrigatorio("Veterinário responsável", 120);
                    if (entrada.confirmar("Confirmar internação?")) {
                        try {
                            long codigo = dao.abrir(animal.getCodigo(), baia.getCodigo(), vet);
                            System.out.println("Internação aberta. Código: " + codigo);
                            return;
                        } catch (SQLException | IllegalStateException | IllegalArgumentException e) {
                            Erros.mostrar(e);
                            // Mantém o submenu para que o usuário possa trocar o paciente ou leito.
                        }
                    }
                }
                case 4 -> { return; }
            }
        }
    }

    private void lancarProcedimento() throws SQLException {
        Internacao i = escolher(dao.listarAtivas());
        if (i == null) return;
        TipoProcedimento tipo = entrada.escolherEnum(TipoProcedimento.values(), null, false);
        String descricao = entrada.obrigatorio("Descrição detalhada", 200);
        double valor = entrada.dinheiro("Valor base (R$)");
        dao.lancarProcedimento(i.getCodigo(), tipo, descricao, valor);
        System.out.println("Procedimento registrado.");
    }

    private void encerrar() throws SQLException {
        Internacao i = escolher(dao.listarAtivas());
        if (i == null) return;
        System.out.println("1 - Alta médica\n2 - Óbito\n3 - Cancelar");
        int op = entrada.opcao(1, 3);
        if (op == 3) return;
        StatusInternacao desfecho = op == 1 ? StatusInternacao.ALTA_MEDICA : StatusInternacao.OBITO;
        if (entrada.confirmar("Encerrar definitivamente a internação?")) {
            System.out.println(dao.encerrar(i.getCodigo(), desfecho));
        }
    }

    private void pesquisar() throws SQLException {
        while (true) {
            System.out.println("\n=== PESQUISAR INTERNAÇÕES ===\n1 - Por código, animal ou CPF/nome do tutor\n2 - Por período de data de entrada\n3 - Por período de data de saída\n4 - Voltar");
            int op = entrada.opcao(1, 4);
            if (op == 4) return;
            List<Internacao> lista;
            if (op == 1) {
                System.out.println("1 - Código exato\n2 - Nome do animal ou nome/CPF do tutor\n3 - Voltar");
                int filtro = entrada.opcao(1, 3);
                if (filtro == 3) continue;
                lista = filtro == 1 ? dao.buscarPorCodigo(entrada.codigo())
                        : dao.buscarPorAnimalOuTutor(entrada.texto("Termo de pesquisa"));
            } else {
                LocalDate inicio = entrada.dataOpcional("Data inicial");
                LocalDate fim = entrada.dataOpcional("Data final");
                if (inicio != null && fim != null && inicio.isAfter(fim)) {
                    System.out.println("A data inicial não pode ser posterior à final.");
                    continue;
                }
                lista = op == 2 ? dao.buscarPorEntrada(inicio, fim) : dao.buscarPorSaida(inicio, fim);
            }
            Internacao i = escolher(lista);
            if (i != null) detalhar(i);
        }
    }

    private Internacao escolher(List<Internacao> lista) {
        if (lista.isEmpty()) {
            System.out.println("Nenhuma internação encontrada.");
            return null;
        }
        for (Internacao i : lista) {
            System.out.printf("%d | Animal: %s | Tutor: %s | Baia: %s | Entrada: %s | %s%n",
                    i.getCodigo(), i.getAnimal().getNome(), i.getAnimal().getNomeTutor(), i.getBaia().getIdentificacao(),
                    i.getDataEntrada().format(Entrada.DATA), i.getStatus());
        }
        while (true) {
            String s = entrada.texto("Código mostrado acima (0 cancela)");
            if (s.equals("0")) return null;
            for (Internacao i : lista) if (i.getCodigo().toString().equals(s)) return i;
            System.out.println("Código não pertence aos resultados.");
        }
    }

    private String dataHora(LocalDate data, LocalTime hora) {
        return data == null ? "-" : data.format(Entrada.DATA) + " " + hora.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    private void detalhar(Internacao i) {
        Animal a = i.getAnimal();
        Baia b = i.getBaia();
        System.out.println("\n=== PRONTUÁRIO " + i.getCodigo() + " ===");
        System.out.println("Animal: " + a.getNome() + " (" + a.getCodigo() + ") | " + a.getEspeciePorte());
        System.out.println("Tutor: " + a.getNomeTutor() + " | CPF: " + a.getCpfTutor() + " | Contato: " + a.getContatoTutor());
        System.out.println("Baia: " + b.getIdentificacao() + " (" + b.getCodigo() + ") | " + b.getTipo());
        System.out.println("Veterinário: " + i.getVeterinarioResponsavel());
        System.out.println("Entrada: " + dataHora(i.getDataEntrada(), i.getHoraEntrada()));
        System.out.println("Saída: " + dataHora(i.getDataSaida(), i.getHoraSaida()));
        System.out.println("Status: " + i.getStatus());
        System.out.printf(Locale.forLanguageTag("pt-BR"), "Total faturado: R$ %.2f%n", i.getValorTotalFaturado());
        System.out.println("--- PROCEDIMENTOS ---");
        if (i.getProcedimentos().isEmpty()) System.out.println("Nenhum procedimento registrado.");
        for (ProcedimentoRealizado p : i.getProcedimentos()) {
            // Exibe o valor base persistido, não uma reconstituição potencialmente diferente de uma fatura antiga.
            System.out.printf(Locale.forLanguageTag("pt-BR"), "%d | %s | %s | %s | Base R$ %.2f%n",
                    p.getCodigo(), p.getDataHora().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                    p.getTipo(), p.getDescricao(), p.getValorBase());
        }
    }
}
