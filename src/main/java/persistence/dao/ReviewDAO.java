package persistence.dao;

import domain.Review;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import persistence.util.JDBCUtil;

public class ReviewDAO {

    private JDBCUtil jdbcUtil = null;

    public ReviewDAO() {
        jdbcUtil = new JDBCUtil();
    }

    public Long insertReviewWithTrustScore(Review review, int trustDelta) {
        Connection conn = null;
        PreparedStatement pStmt = null;
        Long reviewId = null;
        try {
            conn = jdbcUtil.getConnection();
            conn.setAutoCommit(false);

            String sql1 = "SELECT SEQ_REVIEW.NEXTVAL FROM DUAL";
            pStmt = conn.prepareStatement(sql1);
            ResultSet rs = pStmt.executeQuery();
            if (rs.next()) {
                reviewId = rs.getLong(1);
            }
            rs.close();
            pStmt.close();

            String sql2 =
                    "INSERT INTO REVIEW "
                            + "(REVIEW_ID, TRADE_ID, WRITER_ID, TARGET_ID, "
                            + "RATING, TAGS, CREATED_AT) "
                            + "VALUES (?, ?, ?, ?, ?, ?, SYSDATE)";
            pStmt = conn.prepareStatement(sql2);
            pStmt.setLong(1, reviewId);
            pStmt.setLong(2, review.getTradeId());
            pStmt.setString(3, review.getWriterId());
            pStmt.setString(4, review.getTargetId());
            pStmt.setDouble(5, review.getRating());
            pStmt.setString(6, review.getTagsAsString());
            if (pStmt.executeUpdate() != 1) {
                throw new ReviewException();
            }
            pStmt.close();

            String sql3 = "UPDATE MEMBER SET TRUST_SCORE = TRUST_SCORE + ? WHERE USER_ID = ?";
            pStmt = conn.prepareStatement(sql3);
            pStmt.setInt(1, trustDelta);
            pStmt.setString(2, review.getTargetId());
            if (pStmt.executeUpdate() != 1) {
                throw new ReviewException();
            }
            conn.commit();
            review.setReviewId(reviewId);
            return reviewId;
        } catch (Exception ex) {
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            ex.printStackTrace();
        } finally {
            try {
                if (conn != null) {
                    conn.setAutoCommit(true);
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            if (pStmt != null) {
                try {
                    pStmt.close();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
        }
        return null;
    }

    public Long createReview(Review review) throws Exception {
        Long reviewId = null;

        String insertQuery =
                "INSERT INTO REVIEW (REVIEW_ID, TRADE_ID, WRITER_ID, TARGET_ID, RATING, TAGS, CREATED_AT) "
                        + "SELECT SEQ_REVIEW.NEXTVAL, ?, ?, ?, ?, ?, SYSDATE "
                        + "FROM TRADE "
                        + "WHERE TRADE_ID = ? "
                        + "  AND STATUS = 'DONE' "
                        + "  AND NOT EXISTS (SELECT 1 FROM REVIEW WHERE TRADE_ID = ? AND WRITER_ID = ?)";

        String seqQuery = "SELECT SEQ_REVIEW.NEXTVAL AS REVIEW_ID FROM DUAL";

        JDBCUtil seqUtil = new JDBCUtil(seqQuery, null);
        try {
            ResultSet rs = seqUtil.executeQuery();
            if (rs != null && rs.next()) {
                reviewId = rs.getLong("REVIEW_ID");
            }
            seqUtil.commit();
        } catch (Exception e) {
            seqUtil.rollback();
            throw e;
        } finally {
            seqUtil.close();
        }

        Object[] parameters =
                new Object[] {
                    review.getTradeId(),
                    review.getWriterId(),
                    review.getTargetId(),
                    review.getRating(),
                    review.getTagsAsString(),
                    review.getTradeId(),
                    review.getTradeId(),
                    review.getWriterId()
                };

        JDBCUtil insertUtil = new JDBCUtil(insertQuery, parameters);
        try {
            int affectedRows = insertUtil.executeUpdate();

            if (affectedRows == 0) {
                insertUtil.rollback();
                return null;
            }

            insertUtil.commit();
            review.setReviewId(reviewId);
            return reviewId;
        } catch (Exception e) {
            insertUtil.rollback();
            throw e;
        } finally {
            insertUtil.close();
        }
    }

    public boolean existsByTradeIdAndWriterId(Long tradeId, String writerId) throws Exception {
        if (tradeId == null || writerId == null) {
            return false;
        }
        String sql = "SELECT 1 FROM REVIEW WHERE TRADE_ID = ? AND WRITER_ID = ?";
        JDBCUtil util = new JDBCUtil(sql, new Object[] {tradeId, writerId});
        try {
            ResultSet rs = util.executeQuery();
            return rs != null && rs.next();
        } finally {
            util.close();
        }
    }
}
