package vetcare.modelo;

import java.util.Objects;

public class Animal {
    private final Long codigo;
    private String nome;
    private String nomeTutor;
    private String cpfTutor;
    private String contatoTutor;
    private EspeciePorte especiePorte;
    private SituacaoCadastro situacao;

    public Animal(String nome, String nomeTutor, String cpfTutor, String contatoTutor,
                  EspeciePorte especiePorte) {
        this(null, nome, nomeTutor, cpfTutor, contatoTutor, especiePorte, SituacaoCadastro.ATIVO);
    }

    // O DAO usa este construtor para restaurar a identidade e a situação já persistidas.
    public Animal(Long codigo, String nome, String nomeTutor, String cpfTutor,
                  String contatoTutor, EspeciePorte especiePorte, SituacaoCadastro situacao) {
        this.codigo = codigo;
        this.nome = nome;
        this.nomeTutor = nomeTutor;
        this.cpfTutor = cpfTutor;
        this.contatoTutor = contatoTutor;
        this.especiePorte = Objects.requireNonNull(especiePorte);
        this.situacao = Objects.requireNonNull(situacao);
    }

    public void atualizarDados(String nome, String nomeTutor, String cpfTutor,
                                String contatoTutor, EspeciePorte especiePorte) {
        this.nome = nome;
        this.nomeTutor = nomeTutor;
        this.cpfTutor = cpfTutor;
        this.contatoTutor = contatoTutor;
        this.especiePorte = Objects.requireNonNull(especiePorte);
    }

    public void inativar() { situacao = SituacaoCadastro.INATIVO; }

    public Long getCodigo() { return codigo; }
    public String getNome() { return nome; }
    public String getNomeTutor() { return nomeTutor; }
    public String getCpfTutor() { return cpfTutor; }
    public String getContatoTutor() { return contatoTutor; }
    public EspeciePorte getEspeciePorte() { return especiePorte; }
    public SituacaoCadastro getSituacao() { return situacao; }
}
