package vetcare.dao;

import vetcare.modelo.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class InternacaoDAO {
    private final AnimalDAO animalDAO = new AnimalDAO();
    private final BaiaDAO baiaDAO = new BaiaDAO();
    private final ProcedimentoDAO procedimentoDAO = new ProcedimentoDAO();

    // Os aliases evitam confundir os três campos codigo e os dois campos situacao do JOIN.
    private static final String SELECT_COMPLETO = """
            SELECT i.*, a.nome, a.nome_tutor, a.cpf_tutor, a.contato_tutor, a.especie_porte,
                   a.situacao AS situacao_animal, b.identificacao, b.tipo AS tipo_baia,
                   b.ocupada, b.situacao AS situacao_baia
            FROM internacao i
            JOIN animal a ON a.codigo = i.cod_animal
            JOIN baia b ON b.codigo = i.cod_baia
            """;

    public long abrir(long codAnimal, long codBaia, String veterinario) throws SQLException {
        try (Connection c = Conexao.abrir()) {
            c.setAutoCommit(false);
            try {
                // Revalidação no banco, sob bloqueio de linha. A escolha anterior do menu pode estar desatualizada.
                Animal animal = animalDAO.buscarBloqueado(c, codAnimal);
                if (animal == null || animal.getSituacao() != SituacaoCadastro.ATIVO) {
                    throw new IllegalStateException("Animal inexistente ou inativo.");
                }
                if (animalDAO.possuiInternacaoAtiva(c, codAnimal)) {
                    throw new IllegalStateException("Animal já possui internação ativa.");
                }
                Baia baia = baiaDAO.buscarBloqueada(c, codBaia);
                if (baia == null) throw new IllegalStateException("Baia não encontrada.");
                baia.ocupar();
                Internacao i = new Internacao(animal, baia, veterinario, LocalDateTime.now());
                String sql = """
                        INSERT INTO internacao (cod_animal, cod_baia, veterinario_responsavel, data_entrada, hora_entrada, status)
                        VALUES (?, ?, ?, ?, ?, ?) RETURNING codigo
                        """;
                long codigo;
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setLong(1, codAnimal);
                    ps.setLong(2, codBaia);
                    ps.setString(3, i.getVeterinarioResponsavel());
                    ps.setObject(4, i.getDataEntrada());
                    ps.setObject(5, i.getHoraEntrada());
                    ps.setString(6, i.getStatus().name());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Não foi possível obter o código da internação.");
                        codigo = rs.getLong("codigo");
                    }
                }
                baiaDAO.atualizarOcupacao(c, baia);
                c.commit();
                return codigo;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void lancarProcedimento(long codigo, TipoProcedimento tipo, String descricao, double valorBase) throws SQLException {
        try (Connection c = Conexao.abrir()) {
            c.setAutoCommit(false);
            try {
                // Usa o mesmo bloqueio que o encerramento: não há lançamento após o fechamento da conta.
                Internacao i = buscarAtivaBloqueada(c, codigo);
                ProcedimentoRealizado p = new ProcedimentoRealizado(tipo, descricao, LocalDateTime.now(), valorBase,
                        i.getAnimal().getEspeciePorte().getFatorComplexidade());
                i.adicionarProcedimento(p);
                procedimentoDAO.inserir(c, codigo, p);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public String encerrar(long codigo, StatusInternacao desfecho) throws SQLException {
        try (Connection c = Conexao.abrir()) {
            c.setAutoCommit(false);
            try {
                Internacao i = buscarAtivaBloqueada(c, codigo);
                String fatura = i.fecharContaHospitalar(desfecho);
                String sql = """
                        UPDATE internacao SET data_saida = ?, hora_saida = ?, status = ?, valor_total_faturado = ?
                        WHERE codigo = ? AND status = 'ATIVA'
                        """;
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setObject(1, i.getDataSaida());
                    ps.setObject(2, i.getHoraSaida());
                    ps.setString(3, i.getStatus().name());
                    ps.setDouble(4, i.getValorTotalFaturado());
                    ps.setLong(5, codigo);
                    if (ps.executeUpdate() != 1) throw new IllegalStateException("Internação não está ativa.");
                }
                baiaDAO.atualizarOcupacao(c, i.getBaia());
                c.commit();
                return fatura; // A tela só recebe a fatura se as duas alterações forem confirmadas.
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public List<Internacao> buscarPorCodigo(long codigo) throws SQLException {
        return pesquisar(SELECT_COMPLETO + " WHERE i.codigo = ? ORDER BY i.codigo", codigo);
    }

    public List<Internacao> buscarPorAnimalOuTutor(String termo) throws SQLException {
        String filtro = "%" + termo + "%";
        return pesquisar(SELECT_COMPLETO + " WHERE a.nome ILIKE ? OR a.nome_tutor ILIKE ? OR a.cpf_tutor ILIKE ? ORDER BY i.codigo",
                filtro, filtro, filtro);
    }

    public List<Internacao> buscarPorEntrada(LocalDate inicio, LocalDate fim) throws SQLException {
        return pesquisar(SELECT_COMPLETO + """
                WHERE (CAST(? AS date) IS NULL OR i.data_entrada >= CAST(? AS date))
                  AND (CAST(? AS date) IS NULL OR i.data_entrada <= CAST(? AS date))
                ORDER BY i.codigo
                """, inicio, inicio, fim, fim);
    }

    public List<Internacao> buscarPorSaida(LocalDate inicio, LocalDate fim) throws SQLException {
        // Sem limites, inclui também ativas (data_saida NULL), conforme a regra de listar todas.
        return pesquisar(SELECT_COMPLETO + """
                WHERE (CAST(? AS date) IS NULL OR i.data_saida >= CAST(? AS date))
                  AND (CAST(? AS date) IS NULL OR i.data_saida <= CAST(? AS date))
                ORDER BY i.codigo
                """, inicio, inicio, fim, fim);
    }

    public List<Internacao> listarAtivas() throws SQLException {
        return pesquisar(SELECT_COMPLETO + " WHERE i.status = 'ATIVA' AND i.data_saida IS NULL ORDER BY i.codigo");
    }

    private List<Internacao> pesquisar(String sql, Object... parametros) throws SQLException {
        try (Connection c = Conexao.abrir()) {
            return consultar(c, sql, parametros);
        }
    }

    private Internacao buscarAtivaBloqueada(Connection c, long codigo) throws SQLException {
        // Bloqueia primeiro a internação, depois lê seu prontuário em uma consulta atualizada.
        try (PreparedStatement ps = c.prepareStatement("SELECT codigo FROM internacao WHERE codigo = ? AND status = 'ATIVA' AND data_saida IS NULL FOR UPDATE")) {
            ps.setLong(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Internação inexistente ou já encerrada.");
            }
        }
        return consultar(c, SELECT_COMPLETO + " WHERE i.codigo = ?", codigo).get(0);
    }

    private List<Internacao> consultar(Connection c, String sql, Object... parametros) throws SQLException {
        List<Internacao> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int n = 0; n < parametros.length; n++) ps.setObject(n + 1, parametros[n]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(c, rs));
            }
        }
        return lista;
    }

    private Internacao mapear(Connection c, ResultSet rs) throws SQLException {
        Animal animal = new Animal(rs.getLong("cod_animal"), rs.getString("nome"), rs.getString("nome_tutor"),
                rs.getString("cpf_tutor"), rs.getString("contato_tutor"), EspeciePorte.valueOf(rs.getString("especie_porte")),
                SituacaoCadastro.valueOf(rs.getString("situacao_animal")));
        Baia baia = new Baia(rs.getLong("cod_baia"), rs.getString("identificacao"), TipoBaia.valueOf(rs.getString("tipo_baia")),
                rs.getBoolean("ocupada"), SituacaoCadastro.valueOf(rs.getString("situacao_baia")));
        long codigo = rs.getLong("codigo");
        List<ProcedimentoRealizado> procedimentos = procedimentoDAO.buscarPorInternacao(c, codigo,
                animal.getEspeciePorte().getFatorComplexidade());
        return new Internacao(codigo, animal, baia, rs.getString("veterinario_responsavel"),
                rs.getObject("data_entrada", LocalDate.class), rs.getObject("hora_entrada", LocalTime.class),
                rs.getObject("data_saida", LocalDate.class), rs.getObject("hora_saida", LocalTime.class),
                StatusInternacao.valueOf(rs.getString("status")), rs.getDouble("valor_total_faturado"), procedimentos);
    }
}
