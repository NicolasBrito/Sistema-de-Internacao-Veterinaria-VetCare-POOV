package vetcare.modelo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

public class ProcedimentoRealizado implements Faturavel {
    private final Long codigo;
    private final TipoProcedimento tipo;
    private final String descricao;
    private final LocalDateTime dataHora;
    private final double valorBase;
    private final double fatorAnimal;

    public ProcedimentoRealizado(TipoProcedimento tipo, String descricao,
                                  LocalDateTime dataHora, double valorBase, double fatorAnimal) {
        this(null, tipo, descricao, dataHora, valorBase, fatorAnimal);
    }

    public ProcedimentoRealizado(Long codigo, TipoProcedimento tipo, String descricao,
                                  LocalDateTime dataHora, double valorBase, double fatorAnimal) {
        if (!Double.isFinite(valorBase) || valorBase < 0 || !Double.isFinite(fatorAnimal) || fatorAnimal <= 0) {
            throw new IllegalArgumentException("Valor base ou fator inválido.");
        }
        this.codigo = codigo;
        this.tipo = Objects.requireNonNull(tipo);
        this.descricao = descricao;
        this.dataHora = Objects.requireNonNull(dataHora);
        this.valorBase = valorBase;
        this.fatorAnimal = fatorAnimal;
    }

    @Override
    public double calcularCusto() {
        return (valorBase * fatorAnimal) + tipo.getTaxaInsumosFixa();
    }

    @Override
    public String gerarLinhaFatura() {
        return String.format(Locale.forLanguageTag("pt-BR"), "%s | %s | %s | R$ %.2f",
                dataHora.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), tipo, descricao, calcularCusto());
    }

    public Long getCodigo() { return codigo; }
    public TipoProcedimento getTipo() { return tipo; }
    public String getDescricao() { return descricao; }
    public LocalDateTime getDataHora() { return dataHora; }
    public double getValorBase() { return valorBase; }
    public double getFatorAnimal() { return fatorAnimal; }
}
