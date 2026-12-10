package vetcare.modelo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class Internacao implements Faturavel {
    private final Long codigo;
    private final Animal animal;
    private final Baia baia;
    private final String veterinarioResponsavel;
    private final LocalDate dataEntrada;
    private final LocalTime horaEntrada;
    private LocalDate dataSaida;
    private LocalTime horaSaida;
    private StatusInternacao status;
    private double valorTotalFaturado;
    private final List<ProcedimentoRealizado> procedimentos;

    public Internacao(Animal animal, Baia baia, String veterinarioResponsavel, LocalDateTime entrada) {
        this(null, animal, baia, veterinarioResponsavel, entrada.toLocalDate(), entrada.toLocalTime(),
                null, null, StatusInternacao.ATIVA, 0.0, List.of());
    }

    // Reconstrução de uma internação inclusive encerrada, sem permitir setters de estado.
    public Internacao(Long codigo, Animal animal, Baia baia, String veterinarioResponsavel,
                      LocalDate dataEntrada, LocalTime horaEntrada, LocalDate dataSaida, LocalTime horaSaida,
                      StatusInternacao status, double valorTotalFaturado, List<ProcedimentoRealizado> procedimentos) {
        this.codigo = codigo;
        this.animal = Objects.requireNonNull(animal);
        this.baia = Objects.requireNonNull(baia);
        this.veterinarioResponsavel = veterinarioResponsavel;
        this.dataEntrada = Objects.requireNonNull(dataEntrada);
        this.horaEntrada = Objects.requireNonNull(horaEntrada);
        this.dataSaida = dataSaida;
        this.horaSaida = horaSaida;
        this.status = Objects.requireNonNull(status);
        this.valorTotalFaturado = valorTotalFaturado;
        this.procedimentos = new ArrayList<>(procedimentos);
    }

    public void adicionarProcedimento(ProcedimentoRealizado p) {
        exigirAtiva();
        procedimentos.add(Objects.requireNonNull(p));
    }

    private void exigirAtiva() {
        if (status != StatusInternacao.ATIVA) throw new IllegalStateException("Internação já encerrada.");
    }

    public int calcularDiasInternado() {
        LocalDate fim = dataSaida == null ? LocalDate.now() : dataSaida;
        return Math.toIntExact(Math.max(1, ChronoUnit.DAYS.between(dataEntrada, fim)));
    }

    @Override
    public double calcularCusto() {
        return calcularDiasInternado() * baia.getTipo().getValorDiariaBase();
    }

    @Override
    public String gerarLinhaFatura() {
        return String.format(Locale.forLanguageTag("pt-BR"), "Estadia | %s | %d diária(s) | R$ %.2f",
                baia.getIdentificacao(), calcularDiasInternado(), calcularCusto());
    }

    public String fecharContaHospitalar(StatusInternacao desfecho) {
        exigirAtiva();
        if (desfecho != StatusInternacao.ALTA_MEDICA && desfecho != StatusInternacao.OBITO) {
            throw new IllegalArgumentException("Desfecho deve ser alta médica ou óbito.");
        }
        LocalDateTime agora = LocalDateTime.now();
        if (agora.isBefore(LocalDateTime.of(dataEntrada, horaEntrada))) {
            throw new IllegalStateException("Saída anterior à entrada.");
        }
        dataSaida = agora.toLocalDate();
        horaSaida = agora.toLocalTime();

        // O mesmo contrato permite faturar a estadia e os procedimentos sem testar seus tipos.
        List<Faturavel> itensConta = new ArrayList<>();
        itensConta.add(this);
        itensConta.addAll(procedimentos);
        double total = 0;
        StringBuilder fatura = new StringBuilder("\n=== DEMONSTRATIVO DA FATURA ===\n");
        fatura.append("Internação: ").append(codigo).append(" | Animal: ").append(animal.getNome()).append('\n');
        for (Faturavel item : itensConta) {
            fatura.append(item.gerarLinhaFatura()).append('\n');
            total += item.calcularCusto();
        }
        valorTotalFaturado = Math.round(total * 100.0) / 100.0;
        status = desfecho;
        baia.liberar();
        fatura.append(String.format(Locale.forLanguageTag("pt-BR"), "Desfecho: %s%nTOTAL: R$ %.2f%n", status, valorTotalFaturado));
        return fatura.toString();
    }

    public Long getCodigo() { return codigo; }
    public Animal getAnimal() { return animal; }
    public Baia getBaia() { return baia; }
    public String getVeterinarioResponsavel() { return veterinarioResponsavel; }
    public LocalDate getDataEntrada() { return dataEntrada; }
    public LocalTime getHoraEntrada() { return horaEntrada; }
    public LocalDate getDataSaida() { return dataSaida; }
    public LocalTime getHoraSaida() { return horaSaida; }
    public StatusInternacao getStatus() { return status; }
    public double getValorTotalFaturado() { return valorTotalFaturado; }
    public List<ProcedimentoRealizado> getProcedimentos() { return List.copyOf(procedimentos); }
}
