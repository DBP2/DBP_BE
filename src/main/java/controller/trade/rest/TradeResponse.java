package controller.trade.rest;

import controller.FileUploadUtils;
import domain.Post;
import domain.PostImage;
import domain.Report;
import domain.Review;
import domain.SafeZone;
import domain.SafeZoneRecord;
import domain.Trade;
import domain.User;
import jakarta.servlet.http.HttpServletRequest;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import persistence.dao.PostDAO;
import persistence.dao.PostImageDAO;
import persistence.dao.ReviewDAO;
import persistence.dao.SafeZoneDAO;
import persistence.dao.SafeZoneRecordDAO;
import persistence.dao.UserDAO;

public class TradeResponse {

    private static final PostDAO postDAO = new PostDAO();
    private static final PostImageDAO postImageDAO = new PostImageDAO();
    private static final UserDAO userDAO = new UserDAO();
    private static final ReviewDAO reviewDAO = new ReviewDAO();
    private static final SafeZoneRecordDAO safeZoneRecordDAO = new SafeZoneRecordDAO();
    private static final SafeZoneDAO safeZoneDAO = new SafeZoneDAO();

    public static Map<String, Object> toTradeSummaryMap(
            HttpServletRequest request, Trade trade, String currentUserId) {
        Map<String, Object> map = new LinkedHashMap<>();
        boolean isBuyer = currentUserId != null && currentUserId.equals(trade.getBuyerId());
        String partnerId = isBuyer ? trade.getSellerId() : trade.getBuyerId();

        map.put("id", trade.getTradeId());
        map.put("postId", trade.getPostId());
        map.put("type", "SALE");
        map.put("status", trade.getStatus());
        map.put("myRole", isBuyer ? "BUYER" : "SELLER");
        map.put("buyerId", trade.getBuyerId());
        map.put("sellerId", trade.getSellerId());
        map.put("partnerId", partnerId);
        map.put(
                "requestedAt",
                trade.getUpdateDate() != null ? trade.getUpdateDate().toString() : null);
        map.put("hasReviewed", checkHasReviewed(trade.getTradeId(), currentUserId));
        map.put("isSafeZoneStored", checkIsSafeZoneStored(trade.getTradeId()));

        appendPostInfo(request, map, trade.getPostId());
        User partner = findUserSafely(partnerId);
        if (partner != null) {
            map.put("partnerNickname", partner.getNickname());
            map.put("partnerTrustGrade", partner.getTrustGrade());
            map.put("partnerTrustScore", partner.getTrustScore());
        }

        return map;
    }

    private static final DateTimeFormatter RECORD_TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");

    public static Map<String, Object> toTradeDetailMap(
            HttpServletRequest request, Trade trade, String currentUserId) {
        Map<String, Object> map = toTradeSummaryMap(request, trade, currentUserId);
        map.put(
                "createdAt",
                trade.getUpdateDate() != null ? trade.getUpdateDate().toString() : null);
        map.put("buyer", toUserSummaryMap(findUserSafely(trade.getBuyerId())));
        map.put("seller", toUserSummaryMap(findUserSafely(trade.getSellerId())));

        try {
            SafeZoneRecord dropOff =
                    safeZoneRecordDAO.getRecordByTradeAndAction(trade.getTradeId(), "DROP_OFF");
            if (dropOff != null && dropOff.getRecordedAt() != null) {
                map.put("dropOffAt", dropOff.getRecordedAt().format(RECORD_TIME_FMT));
            }

            SafeZoneRecord pickUp =
                    safeZoneRecordDAO.getRecordByTradeAndAction(trade.getTradeId(), "PICK_UP");
            if (pickUp != null && pickUp.getRecordedAt() != null) {
                map.put("pickUpAt", pickUp.getRecordedAt().format(RECORD_TIME_FMT));
            }

            if (dropOff != null && dropOff.getSafeZone() != null) {
                map.put("location", dropOff.getSafeZone().getZoneName());
            } else {
                List<SafeZone> safeZones = safeZoneDAO.getSafeZoneListByPost(trade.getPostId());
                if (safeZones != null && !safeZones.isEmpty()) {
                    map.put("location", "Safe Zone · 후보 " + safeZones.size() + "곳");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return map;
    }

    private static boolean checkHasReviewed(Long tradeId, String userId) {
        if (tradeId == null || userId == null) {
            return false;
        }
        try {
            return reviewDAO.existsByTradeIdAndWriterId(tradeId, userId);
        } catch (Exception ignored) {
            return false;
        }
    }

    private static boolean checkIsSafeZoneStored(Long tradeId) {
        if (tradeId == null) {
            return false;
        }
        try {
            return safeZoneRecordDAO.getRecordByTradeAndAction(tradeId, "DROP_OFF") != null;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static void appendPostInfo(
            HttpServletRequest request, Map<String, Object> map, Long postId) {
        if (postId == null) {
            return;
        }
        try {
            Post post = postDAO.findById(postId);
            if (post != null) {
                map.put("postTitle", post.getTitle());
                map.put("postPrice", post.getPrice());
                map.put("postDescription", post.getDescription());
                map.put("postSubject", post.getSubject());
                map.put("postStatus", post.getStatus());
                map.put(
                        "postCreatedAt",
                        post.getCreatedAt() != null ? post.getCreatedAt().toString() : null);
            }
            List<PostImage> images = postImageDAO.findByPostId(postId);
            if (images != null && !images.isEmpty()) {
                map.put("postThumbnail", FileUploadUtils.toUrl(request, images.get(0).getUrl()));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static User findUserSafely(String userId) {
        if (userId == null) {
            return null;
        }
        try {
            return userDAO.findUser(userId);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static Map<String, Object> toUserSummaryMap(User user) {
        if (user == null) {
            return null;
        }
        Map<String, Object> u = new LinkedHashMap<>();
        u.put("userId", user.getUserId());
        u.put("nickname", user.getNickname());
        u.put("profileImage", user.getProfileImage());
        u.put("trustScore", user.getTrustScore());
        u.put("trustGrade", user.getTrustGrade());
        u.put("schoolVerified", user.isSchoolVerified());
        if (user.getStudent() != null) {
            u.put("department", user.getStudent().getDepartment());
        }
        return u;
    }

    public static Map<String, Object> toReviewMap(Review review) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", review.getReviewId());
        map.put("tradeId", review.getTradeId());
        map.put("writerId", review.getWriterId());
        map.put("targetId", review.getTargetId());
        map.put("rating", review.getRating());
        map.put("tags", review.getTags());
        map.put("createdAt", review.getRegDate() != null ? review.getRegDate().toString() : null);
        return map;
    }

    public static Map<String, Object> toReportMap(Report report) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", report.getReportId());
        map.put("targetId", report.getTargetId());
        map.put("reporterId", report.getReporterId());
        map.put("tradeId", report.getTradeId());
        map.put("type", report.getType());
        map.put("reason", report.getReason());
        map.put(
                "createdAt",
                report.getCreatedAt() != null ? report.getCreatedAt().toString() : null);
        return map;
    }

    public static String toStr(Object obj) {
        return obj == null ? null : String.valueOf(obj);
    }

    public static Long toLong(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof Number) {
            return ((Number) obj).longValue();
        }
        return Long.parseLong(String.valueOf(obj));
    }
}
