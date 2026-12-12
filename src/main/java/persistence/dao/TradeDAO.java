package persistence.dao;

import domain.Trade;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import persistence.util.JDBCUtil;

public class TradeDAO {

    public Long applyTrade(Long postId, String buyerId, String sellerId) throws Exception {
        String seqSql = "SELECT SEQ_TRADE.NEXTVAL FROM DUAL";
        JDBCUtil seqUtil = new JDBCUtil(seqSql, null);
        Long tradeId = null;
        try {
            ResultSet rs = seqUtil.executeQuery();
            if (rs.next()) {
                tradeId = rs.getLong(1);
            }
        } finally {
            seqUtil.close();
        }

        String sql =
                "INSERT INTO TRADE (TRADE_ID, POST_ID, BUYER_ID, SELLER_ID, STATUS, UPDATE_DATE) "
                        + "VALUES (?, ?, ?, ?, 'REQUESTED', SYSDATE)";
        Object[] parameters = new Object[] {tradeId, postId, buyerId, sellerId};

        JDBCUtil util = new JDBCUtil(sql, parameters);
        try {
            int result = util.executeUpdate();
            util.commit();
            return result > 0 ? tradeId : null;
        } catch (Exception e) {
            util.rollback();
            throw e;
        } finally {
            util.close();
        }
    }

    public int acceptTrade(Long tradeId, String sellerId) throws Exception {
        String sql =
                "UPDATE TRADE SET STATUS = 'ACCEPTED', UPDATE_DATE = SYSDATE "
                        + "WHERE TRADE_ID = ? AND STATUS = 'REQUESTED' AND SELLER_ID = ?";
        Object[] parameters = new Object[] {tradeId, sellerId};

        JDBCUtil util = new JDBCUtil(sql, parameters);
        try {
            int result = util.executeUpdate();
            util.commit();
            return result;
        } catch (Exception e) {
            util.rollback();
            throw e;
        } finally {
            util.close();
        }
    }

    public int completeTrade(Long tradeId) throws Exception {
        String sql =
                "UPDATE TRADE SET STATUS = 'DONE', UPDATE_DATE = SYSDATE "
                        + "WHERE TRADE_ID = ? AND STATUS = 'ACCEPTED'";
        Object[] parameters = new Object[] {tradeId};

        JDBCUtil util = new JDBCUtil(sql, parameters);
        try {
            int result = util.executeUpdate();
            util.commit();
            return result;
        } catch (Exception e) {
            util.rollback();
            throw e;
        } finally {
            util.close();
        }
    }

    public int cancelTrade(Long tradeId) throws Exception {
        String sql = "DELETE FROM TRADE WHERE TRADE_ID = ? AND STATUS = 'REQUESTED'";
        Object[] parameters = new Object[] {tradeId};

        JDBCUtil util = new JDBCUtil(sql, parameters);
        try {
            int result = util.executeUpdate();
            util.commit();
            return result;
        } catch (Exception e) {
            util.rollback();
            throw e;
        } finally {
            util.close();
        }
    }

    public Trade findTradeById(Long tradeId) throws Exception {
        String sql =
                "SELECT TRADE_ID, POST_ID, BUYER_ID, SELLER_ID, STATUS, UPDATE_DATE "
                        + "FROM TRADE WHERE TRADE_ID = ?";
        Object[] parameters = new Object[] {tradeId};

        JDBCUtil util = new JDBCUtil(sql, parameters);
        try {
            ResultSet rs = util.executeQuery();
            if (rs.next()) {
                return mapRowToTrade(rs);
            }
            return null;
        } finally {
            util.close();
        }
    }

    public List<Trade> findTradesByUserId(String userId) throws Exception {
        String sql =
                "SELECT TRADE_ID, POST_ID, BUYER_ID, SELLER_ID, STATUS, UPDATE_DATE "
                        + "FROM TRADE WHERE BUYER_ID = ? OR SELLER_ID = ? "
                        + "ORDER BY UPDATE_DATE DESC";
        Object[] parameters = new Object[] {userId, userId};

        JDBCUtil util = new JDBCUtil(sql, parameters);
        List<Trade> tradeList = new ArrayList<>();
        try {
            ResultSet rs = util.executeQuery();
            while (rs.next()) {
                tradeList.add(mapRowToTrade(rs));
            }
            return tradeList;
        } finally {
            util.close();
        }
    }

    public Trade findActiveTrade(Long postId, String buyerId) throws Exception {
        String sql =
                "SELECT TRADE_ID, POST_ID, BUYER_ID, SELLER_ID, STATUS, UPDATE_DATE "
                        + "FROM TRADE WHERE POST_ID = ? AND BUYER_ID = ? "
                        + "AND STATUS IN ('REQUESTED', 'ACCEPTED')";
        Object[] parameters = new Object[] {postId, buyerId};

        JDBCUtil util = new JDBCUtil(sql, parameters);
        try {
            ResultSet rs = util.executeQuery();
            if (rs.next()) {
                return mapRowToTrade(rs);
            }
            return null;
        } finally {
            util.close();
        }
    }

    public int countTradesByPost(Long postId) throws Exception {
        String sql = "SELECT COUNT(*) AS CNT FROM TRADE WHERE POST_ID = ?";
        Object[] parameters = new Object[] {postId};

        JDBCUtil util = new JDBCUtil(sql, parameters);
        try {
            ResultSet rs = util.executeQuery();
            if (rs.next()) {
                return rs.getInt("CNT");
            }
            return 0;
        } finally {
            util.close();
        }
    }

    private Trade mapRowToTrade(ResultSet rs) throws Exception {
        Trade trade = new Trade();
        trade.setTradeId(rs.getLong("TRADE_ID"));
        trade.setPostId(rs.getLong("POST_ID"));
        trade.setBuyerId(rs.getString("BUYER_ID"));
        trade.setSellerId(rs.getString("SELLER_ID"));
        trade.setStatus(rs.getString("STATUS"));
        java.sql.Timestamp updateTs = rs.getTimestamp("UPDATE_DATE");
        if (updateTs != null) {
            trade.setUpdateDate(updateTs.toLocalDateTime());
        }
        return trade;
    }
}
