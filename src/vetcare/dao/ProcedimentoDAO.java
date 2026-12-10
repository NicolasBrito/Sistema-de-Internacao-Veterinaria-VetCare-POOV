package vetcare.dao;

import vetcare.modelo.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ProcedimentoDAO {
    // O fator não é uma coluna do esquema oficial: é obtido do animal ao reconstruir o prontuário.
    List<ProcedimentoRealizado> buscarPorInternacao(Connection c, long codigo, double fator) throws SQLException {
        String sql = "SELECT * FROM procedimento_realizado WHERE cod_internacao = ? ORDER BY data_hora, codigo";
        List<ProcedimentoRealizado> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new ProcedimentoRealizado(rs.getLong("codigo"), TipoProcedimento.valueOf(rs.getString("tipo")),
                            rs.getString("descricao"), rs.getObject("data_hora", LocalDateTime.class),
                            rs.getDouble("valor_base"), fator));
                }
            }
        }
        return lista;
    }

    void inserir(Connection c, long codigoInternacao, ProcedimentoRealizado p) throws SQLException {
        String sql = "INSERT INTO procedimento_realizado (cod_internacao, tipo, descricao, data_hora, valor_base) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, codigoInternacao);
            ps.setString(2, p.getTipo().name());
            ps.setString(3, p.getDescricao());
            ps.setObject(4, p.getDataHora());
            ps.setDouble(5, p.getValorBase());
            ps.executeUpdate();
        }
    }
}
