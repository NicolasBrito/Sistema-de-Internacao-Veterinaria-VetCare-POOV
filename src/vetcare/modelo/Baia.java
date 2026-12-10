package vetcare.modelo;

import java.util.Objects;

public class Baia {
    private final Long codigo;
    private String identificacao;
    private TipoBaia tipo;
    private boolean ocupada;
    private SituacaoCadastro situacao;

    public Baia(String identificacao, TipoBaia tipo) {
        this(null, identificacao, tipo, false, SituacaoCadastro.ATIVO);
    }

    public Baia(Long codigo, String identificacao, TipoBaia tipo, boolean ocupada,
                SituacaoCadastro situacao) {
        this.codigo = codigo;
        this.identificacao = identificacao;
        this.tipo = Objects.requireNonNull(tipo);
        this.ocupada = ocupada;
        this.situacao = Objects.requireNonNull(situacao);
    }

    public void atualizarDados(String identificacao, TipoBaia tipo) {
        this.identificacao = identificacao;
        this.tipo = Objects.requireNonNull(tipo);
    }

    public void ocupar() {
        if (ocupada || situacao != SituacaoCadastro.ATIVO) {
            throw new IllegalStateException("A baia precisa estar livre e ativa.");
        }
        ocupada = true;
    }

    public void liberar() { ocupada = false; }

    public void inativar() {
        if (ocupada) throw new IllegalStateException("Não é possível inativar uma baia ocupada.");
        situacao = SituacaoCadastro.INATIVO;
    }

    public Long getCodigo() { return codigo; }
    public String getIdentificacao() { return identificacao; }
    public TipoBaia getTipo() { return tipo; }
    public boolean isOcupada() { return ocupada; }
    public SituacaoCadastro getSituacao() { return situacao; }
}
