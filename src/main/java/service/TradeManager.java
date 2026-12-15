package service;

import domain.Post;
import domain.Report;
import domain.Review;
import domain.Trade;
import domain.User;
import java.util.List;
import persistence.dao.PostDAO;
import persistence.dao.ReportDAO;
import persistence.dao.ReviewDAO;
import persistence.dao.TradeDAO;
import persistence.dao.UserDAO;
import service.exception.BadRequestException;
import service.exception.ConflictException;
import service.exception.ForbiddenException;
import service.exception.NotFoundException;

public class TradeManager {
    private static TradeManager tradeMan = new TradeManager();
    private TradeDAO tradeDAO;
    private ReviewDAO reviewDAO;
    private ReportDAO reportDAO;
    private PostDAO postDAO;
    private UserDAO userDAO;

    private TradeManager() {
        try {
            tradeDAO = new TradeDAO();
            reviewDAO = new ReviewDAO();
            reportDAO = new ReportDAO();
            postDAO = new PostDAO();
            userDAO = new UserDAO();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static TradeManager getInstance() {
        return tradeMan;
    }

    public Trade applyTrade(Long postId, String buyerId) throws Exception {
        if (buyerId == null || buyerId.isBlank()) {
            throw new BadRequestException("로그인이 필요해요");
        }
        if (postId == null) {
            throw new BadRequestException("게시글 정보를 입력해 주세요");
        }

        Post post = postDAO.findById(postId);
        if (post == null || userDAO.isSameSchool(buyerId, post.getWriterId()) == false) {
            throw new NotFoundException("게시글을 찾을 수 없어요");
        }
        if (!"ON_SALE".equals(post.getStatus())) {
            throw new ConflictException("판매 중인 게시글만 거래를 신청할 수 있어요");
        }

        String sellerId = post.getWriterId();
        if (buyerId.equals(sellerId)) {
            throw new BadRequestException("내 게시글에는 거래를 신청할 수 없어요");
        }
        if (tradeDAO.findActiveTrade(postId, buyerId) != null) {
            throw new ConflictException("이미 신청한 거래가 있어요");
        }

        Long tradeId = tradeDAO.applyTrade(postId, buyerId, sellerId);
        if (tradeId == null) {
            throw new Exception("거래 신청을 등록하지 못했어요");
        }
        ChatManager.getInstance().linkTrade(postId, buyerId, tradeId);
        return tradeDAO.findTradeById(tradeId);
    }

    public Trade acceptTrade(Long tradeId, String sellerId) throws Exception {
        Trade trade = getTradeOrThrow(tradeId);
        if (!trade.getSellerId().equals(sellerId)) {
            throw new ForbiddenException("판매자만 거래를 수락할 수 있어요");
        }
        if (!"REQUESTED".equals(trade.getStatus())) {
            throw new ConflictException("신청 상태인 거래만 수락할 수 있어요");
        }

        int updated = tradeDAO.acceptTrade(tradeId, sellerId);
        if (updated == 0) {
            throw new ConflictException("거래를 수락하지 못했어요");
        }

        try {
            ChatManager.getInstance().addSystemMessage(tradeId, "TRADE_ACCEPTED", null);
        } catch (Exception e) {
            e.printStackTrace();
        }

        return tradeDAO.findTradeById(tradeId);
    }

    public Trade completeTrade(Long tradeId, String userId) throws Exception {
        Trade trade = getTradeOrThrow(tradeId);
        if (!trade.getBuyerId().equals(userId) && !trade.getSellerId().equals(userId)) {
            throw new ForbiddenException("거래 당사자만 완료 처리할 수 있어요");
        }
        if (!"ACCEPTED".equals(trade.getStatus())) {
            throw new ConflictException("수락된 거래만 완료할 수 있어요");
        }
        if (!SafeZoneManager.getInstance().isPickedUp(tradeId)) {
            throw new BadRequestException("물품 수령(QR/코드) 인증 후 거래를 완료할 수 있어요");
        }

        int updated = tradeDAO.completeTrade(tradeId);
        if (updated == 0) {
            throw new ConflictException("거래를 완료하지 못했어요");
        }
        postDAO.updateStatus(trade.getPostId(), trade.getSellerId(), "SOLD_OUT");

        try {
            ChatManager.getInstance().addSystemMessage(tradeId, "TRADE_COMPLETED", null);
        } catch (Exception e) {
            e.printStackTrace();
        }

        return tradeDAO.findTradeById(tradeId);
    }

    public void cancelTrade(Long tradeId, String userId) throws Exception {
        Trade trade = getTradeOrThrow(tradeId);
        if (!trade.getBuyerId().equals(userId) && !trade.getSellerId().equals(userId)) {
            throw new ForbiddenException("거래 당사자만 취소할 수 있어요");
        }
        if (!"REQUESTED".equals(trade.getStatus())) {
            throw new ConflictException("수락 전 거래만 취소할 수 있어요");
        }

        ChatManager.getInstance().unlinkTrade(tradeId);
        int deleted = tradeDAO.cancelTrade(tradeId);
        if (deleted == 0) {
            throw new ConflictException("거래를 취소하지 못했어요");
        }
    }

    public Trade findTrade(Long tradeId, String userId) throws Exception {
        Trade trade = getTradeOrThrow(tradeId);
        if (!trade.getBuyerId().equals(userId) && !trade.getSellerId().equals(userId)) {
            throw new ForbiddenException("참여하지 않은 거래예요");
        }
        return trade;
    }

    public List<Trade> findMyTradeList(String userId) throws Exception {
        if (userId == null || userId.isBlank()) {
            throw new BadRequestException("로그인이 필요해요");
        }
        return tradeDAO.findTradesByUserId(userId);
    }

    public Review createReview(Long tradeId, String writerId, double rating, List<String> tags)
            throws Exception {
        Trade trade = getTradeOrThrow(tradeId);
        if (!"DONE".equals(trade.getStatus())) {
            throw new BadRequestException("거래 완료(DONE) 상태에서만 후기를 작성할 수 있어요");
        }
        if (!trade.getBuyerId().equals(writerId)) {
            throw new ForbiddenException("구매자만 후기를 작성할 수 있어요");
        }
        if (rating < 0.5 || rating > 5.0) {
            throw new BadRequestException("별점은 0.5점에서 5.0점 사이로 입력해 주세요");
        }
        if (reviewDAO.existsByTradeIdAndWriterId(tradeId, writerId)) {
            throw new ConflictException("이미 후기를 작성했어요");
        }

        Review review = new Review();
        review.setTradeId(tradeId);
        review.setWriterId(writerId);
        review.setTargetId(trade.getSellerId());
        review.setRating(rating);
        review.setTags(tags);

        int tagCount = tags == null ? 0 : tags.size();
        int trustDelta = getTrustDelta(rating, tagCount, writerId);
        Long reviewId = reviewDAO.insertReviewWithTrustScore(review, trustDelta);
        if (reviewId == null) {
            throw new ConflictException("후기를 저장하지 못했어요");
        }
        return review;
    }

    public int getTrustDelta(double rating, int tagCount, String writerId) {
        double point = getRatingPoint(rating) + getTagPoint(rating, tagCount);
        return (int) Math.round(point * getWriterWeight(writerId));
    }

    private double getRatingPoint(double rating) {
        if (rating >= 4.5) {
            return 3;
        }
        if (rating >= 3.5) {
            return 2;
        }
        if (rating >= 2.5) {
            return 0;
        }
        return -2;
    }

    private double getTagPoint(double rating, int tagCount) {
        int count = Math.min(tagCount, 2);
        if (rating >= 3.5) {
            return count * 0.5;
        }
        return -count * 0.5;
    }

    private double getWriterWeight(String writerId) {
        User writer = userDAO.findUser(writerId);
        if (writer == null) {
            return 1.0;
        }
        String grade = writer.getTrustGrade();
        if ("A".equals(grade)) {
            return 1.5;
        }
        if ("B".equals(grade)) {
            return 1.2;
        }
        if ("D".equals(grade)) {
            return 0.5;
        }
        return 1.0;
    }

    public Report createReport(
            String reporterId, String targetId, Long tradeId, String reportType, String reason)
            throws Exception {
        if (reporterId == null || reporterId.isBlank()) {
            throw new BadRequestException("로그인이 필요해요");
        }
        if (targetId == null || targetId.isBlank()) {
            throw new BadRequestException("신고 대상을 입력해 주세요");
        }
        if (reporterId.equals(targetId)) {
            throw new BadRequestException("자기 자신은 신고할 수 없어요");
        }
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException("신고 사유를 입력해 주세요");
        }
        // REPORT_TYPE_CK 와 같은 값만 허용 (예전 화면 값 MANNER 는 기타로 저장)
        if ("MANNER".equals(reportType)) {
            reportType = "ETC";
        }
        if (!List.of("NO_SHOW", "NO_DELIVERY", "FRAUD", "ABUSE", "ETC").contains(reportType)) {
            throw new BadRequestException("신고 유형이 올바르지 않아요");
        }

        Report report = new Report();
        report.setReporterId(reporterId);
        report.setTargetId(targetId);
        report.setTradeId(tradeId);
        report.setType(reportType);
        report.setReason(reason);

        reportDAO.createReport(report);
        return report;
    }

    private Trade getTradeOrThrow(Long tradeId) throws Exception {
        if (tradeId == null) {
            throw new BadRequestException("거래 번호가 올바르지 않아요");
        }
        Trade trade = tradeDAO.findTradeById(tradeId);
        if (trade == null) {
            throw new NotFoundException("거래를 찾을 수 없어요");
        }
        return trade;
    }
}
