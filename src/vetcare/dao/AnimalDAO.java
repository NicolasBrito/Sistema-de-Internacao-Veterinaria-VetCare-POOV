package vetcare.dao;

import vetcare.modelo.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AnimalDAO {
    public void cadastrar(Animal a) throws SQLException {
        String sql = "INSERT INTO animal (nome, nome_tutor, cpf_tutor, contato_tutor, especie_porte) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = Conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            preencherDados(ps, a);
            ps.executeUpdate();
        }
    }

    public void alterar(Animal a) throws SQLException {
        String sql = "UPDATE animal SET nome = ?, nome_tutor = ?, cpf_tutor = ?, contato_tutor = ?, especie_porte = ? WHERE codigo = ?";
        try (Connection c = Conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            preencherDados(ps, a);
            ps.setLong(6, a.getCodigo());
            if (ps.executeUpdate() != 1) throw new IllegalStateException("Animal não encontrado.");
        }
    }

    private void preencherDados(PreparedStatement ps, Animal a) throws SQLException {
        ps.setString(1, a.getNome());
        ps.setString(2, a.getNomeTutor());
        ps.setString(3, a.getCpfTutor());
        ps.setString(4, a.getContatoTutor());
        ps.setString(5, a.getEspeciePorte().name());
    }

    public void inativar(long codigo) throws SQLException {
        try (Connection c = Conexao.abrir()) {
            c.setAutoCommit(false);
            try {
                // A abertura de internação também bloqueia esta linha: impede a corrida entre abrir e inativar.
                Animal a = buscarBloqueado(c, codigo);
                if (a == null) throw new IllegalStateException("Animal não encontrado.");
                if (possuiInternacaoAtiva(c, codigo)) throw new IllegalStateException("Animal possui internação ativa.");
                a.inativar();
                try (PreparedStatement ps = c.prepareStatement("UPDATE animal SET situacao = ? WHERE codigo = ?")) {
                    ps.setString(1, a.getSituacao().name());
                    ps.setLong(2, codigo);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public List<Animal> buscarPorCodigo(long codigo) throws SQLException {
        return pesquisar("SELECT * FROM animal WHERE codigo = ? ORDER BY codigo", codigo);
    }

    public List<Animal> buscarPorNome(String nome) throws SQLException {
        return pesquisar("SELECT * FROM animal WHERE nome ILIKE ? ORDER BY codigo", "%" + nome + "%");
    }

    public List<Animal> buscarPorTutor(String termo) throws SQLException {
        String filtro = "%" + termo + "%";
        return pesquisar("SELECT * FROM animal WHERE nome_tutor ILIKE ? OR cpf_tutor ILIKE ? ORDER BY codigo", filtro, filtro);
    }

    private List<Animal> pesquisar(String sql, Object... parametros) throws SQLException {
        List<Animal> lista = new ArrayList<>();
        try (Connection c = Conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) ps.setObject(i + 1, parametros[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        }
        return lista;
    }

    // Métodos internos recebem a conexão do DAO chamador, sem abrir uma segunda transação.
    Animal buscarBloqueado(Connection c, long codigo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM animal WHERE codigo = ? FOR UPDATE")) {
            ps.setLong(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    boolean possuiInternacaoAtiva(Connection c, long codigo) throws SQLException {
        String sql = "SELECT 1 FROM internacao WHERE cod_animal = ? AND status = 'ATIVA'";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Animal mapear(ResultSet rs) throws SQLException {
        return new Animal(rs.getLong("codigo"), rs.getString("nome"), rs.getString("nome_tutor"),
                rs.getString("cpf_tutor"), rs.getString("contato_tutor"),
                EspeciePorte.valueOf(rs.getString("especie_porte")), SituacaoCadastro.valueOf(rs.getString("situacao")));
    }
}
