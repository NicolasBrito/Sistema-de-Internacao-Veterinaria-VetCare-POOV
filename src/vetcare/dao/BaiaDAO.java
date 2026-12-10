package vetcare.dao;

import vetcare.modelo.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BaiaDAO {
    public void cadastrar(Baia b) throws SQLException {
        String sql = "INSERT INTO baia (identificacao, tipo) VALUES (?, ?)";
        try (Connection c = Conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, b.getIdentificacao());
            ps.setString(2, b.getTipo().name());
            ps.executeUpdate();
        }
    }

    public void alterar(Baia b) throws SQLException {
        String sql = "UPDATE baia SET identificacao = ?, tipo = ? WHERE codigo = ?";
        try (Connection c = Conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, b.getIdentificacao());
            ps.setString(2, b.getTipo().name());
            ps.setLong(3, b.getCodigo());
            if (ps.executeUpdate() != 1) throw new IllegalStateException("Baia não encontrada.");
        }
    }

    public void inativar(long codigo) throws SQLException {
        // O WHERE condicional protege a regra mesmo se a ocupação mudar após a seleção no menu.
        String sql = "UPDATE baia SET situacao = 'INATIVO' WHERE codigo = ? AND ocupada = FALSE";
        try (Connection c = Conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, codigo);
            if (ps.executeUpdate() != 1) throw new IllegalStateException("Baia ocupada ou não encontrada.");
        }
    }

    public List<Baia> buscarPorCodigo(long codigo) throws SQLException {
        return pesquisar("SELECT * FROM baia WHERE codigo = ? ORDER BY codigo", codigo);
    }

    public List<Baia> buscarPorIdentificacao(String identificacao) throws SQLException {
        return pesquisar("SELECT * FROM baia WHERE identificacao ILIKE ? ORDER BY codigo", "%" + identificacao + "%");
    }

    public List<Baia> buscarLivres(TipoBaia tipo) throws SQLException {
        if (tipo == null) return pesquisar("SELECT * FROM baia WHERE ocupada = FALSE AND situacao = 'ATIVO' ORDER BY codigo");
        return pesquisar("SELECT * FROM baia WHERE ocupada = FALSE AND situacao = 'ATIVO' AND tipo = ? ORDER BY codigo", tipo.name());
    }

    private List<Baia> pesquisar(String sql, Object... parametros) throws SQLException {
        List<Baia> lista = new ArrayList<>();
        try (Connection c = Conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) ps.setObject(i + 1, parametros[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        }
        return lista;
    }

    Baia buscarBloqueada(Connection c, long codigo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM baia WHERE codigo = ? FOR UPDATE")) {
            ps.setLong(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    void atualizarOcupacao(Connection c, Baia b) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE baia SET ocupada = ? WHERE codigo = ?")) {
            ps.setBoolean(1, b.isOcupada());
            ps.setLong(2, b.getCodigo());
            if (ps.executeUpdate() != 1) throw new IllegalStateException("Baia não encontrada.");
        }
    }

    private Baia mapear(ResultSet rs) throws SQLException {
        return new Baia(rs.getLong("codigo"), rs.getString("identificacao"), TipoBaia.valueOf(rs.getString("tipo")),
                rs.getBoolean("ocupada"), SituacaoCadastro.valueOf(rs.getString("situacao")));
    }
}
