package service;

import domain.Post;
import domain.PostImage;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import persistence.dao.CategoryDAO;
import persistence.dao.PostDAO;
import persistence.dao.PostImageDAO;
import persistence.dao.SafeZoneDAO;
import persistence.dao.TradeDAO;
import persistence.dao.UserDAO;
import persistence.util.JDBCUtil;
import service.exception.BadRequestException;
import service.exception.ConflictException;
import service.exception.ForbiddenException;
import service.exception.NotFoundException;

public class PostManager {
    public static final int MAX_PHOTO_COUNT = 10;

    private static PostManager postMan = new PostManager();
    private PostDAO postDAO;
    private PostImageDAO postImageDAO;
    private CategoryDAO categoryDAO;
    private SafeZoneDAO safeZoneDAO;
    private TradeDAO tradeDAO;
    private UserDAO userDAO;

    private PostManager() {
        try {
            postDAO = new PostDAO();
            postImageDAO = new PostImageDAO();
            categoryDAO = new CategoryDAO();
            safeZoneDAO = new SafeZoneDAO();
            tradeDAO = new TradeDAO();
            userDAO = new UserDAO();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static PostManager getInstance() {
        return postMan;
    }

    public List<Post> findPostList() throws SQLException {
        List<Post> posts = postDAO.findOnSale();

        for (Post post : posts) {
            post.setImages(postImageDAO.findByPostId(post.getPostId()));
        }

        return posts;
    }

    public List<Post> findPostList(String userId) throws SQLException {
        List<Post> posts = postDAO.findOnSale(userId);

        for (Post post : posts) {
            post.setImages(postImageDAO.findByPostId(post.getPostId()));
        }

        return posts;
    }

    public Post findPost(Long postId, String userId) throws SQLException, NotFoundException {
        Post post = postDAO.findById(postId);
        if (post == null || userDAO.isSameSchool(userId, post.getWriterId()) == false) {
            throw new NotFoundException("게시글을 찾을 수 없어요");
        }
        return findPost(postId);
    }

    public Post findPost(Long postId) throws SQLException, NotFoundException {
        Post post = postDAO.findById(postId);

        if (post == null) {
            throw new NotFoundException("게시글을 찾을 수 없어요");
        }

        postDAO.increaseViewCount(postId);
        post = postDAO.findById(postId);

        if (post == null) {
            throw new NotFoundException("게시글을 찾을 수 없어요");
        }

        post.setImages(postImageDAO.findByPostId(postId));
        post.setSafeZones(safeZoneDAO.getSafeZoneListByPost(postId));

        return post;
    }

    public List<Post> searchPosts(
            String keyword,
            String classification,
            String college,
            Integer minPrice,
            Integer maxPrice,
            String sort,
            String userId)
            throws SQLException, BadRequestException {

        if ((minPrice != null && minPrice < 0)
                || (maxPrice != null && maxPrice < 0)
                || (minPrice != null && maxPrice != null && minPrice > maxPrice)) {
            throw new BadRequestException("가격 범위가 올바르지 않아요");
        }

        List<Post> posts =
                postDAO.search(keyword, classification, college, minPrice, maxPrice, sort, userId);

        for (Post post : posts) {
            post.setImages(postImageDAO.findByPostId(post.getPostId()));
        }

        return posts;
    }

    public Long createPost(Post post) throws SQLException, BadRequestException {

        validatePost(post);

        if (post.getWriterId() == null || post.getWriterId().isBlank()) {
            throw new BadRequestException("작성자 정보가 올바르지 않아요");
        }

        if (post.getSafeZoneIds() == null) {
            throw new BadRequestException("거래 장소를 한 곳 선택해 주세요");
        }

        try (Connection conn = new JDBCUtil().getConnection()) {
            conn.setAutoCommit(false);

            try {
                if (postDAO.insert(conn, post) != 1) {
                    throw new SQLException("게시글을 저장하지 못했어요");
                }

                int imageCount = postImageDAO.insertAll(conn, post.getPostId(), post.getImages());

                if (imageCount != post.getImages().size()) {
                    throw new SQLException("사진을 저장하지 못했어요");
                }

                if (post.getSafeZoneIds() != null
                        && safeZoneDAO.insertPostSafeZones(
                                        conn, post.getPostId(), post.getSafeZoneIds())
                                != post.getSafeZoneIds().size()) {
                    throw new SQLException("거래 장소를 저장하지 못했어요");
                }

                conn.commit();

                return post.getPostId();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void updatePost(Post post)
            throws SQLException, NotFoundException, ForbiddenException, BadRequestException {

        checkWriter(post.getPostId(), post.getWriterId());
        validatePost(post);

        try (Connection conn = new JDBCUtil().getConnection()) {
            conn.setAutoCommit(false);

            try {
                if (postDAO.update(conn, post) != 1) {
                    throw new SQLException("게시글을 수정하지 못했어요");
                }

                postImageDAO.deleteByPostId(conn, post.getPostId());

                int imageCount = postImageDAO.insertAll(conn, post.getPostId(), post.getImages());

                if (imageCount != post.getImages().size()) {
                    throw new SQLException("사진을 저장하지 못했어요");
                }

                if (post.getSafeZoneIds() != null) {
                    safeZoneDAO.deletePostSafeZones(conn, post.getPostId());
                    if (safeZoneDAO.insertPostSafeZones(
                                    conn, post.getPostId(), post.getSafeZoneIds())
                            != post.getSafeZoneIds().size()) {
                        throw new SQLException("거래 장소를 저장하지 못했어요");
                    }
                }

                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void deletePost(Long postId, String writerId) throws Exception {

        checkWriter(postId, writerId);

        if (tradeDAO.countTradesByPost(postId) > 0
                || ChatManager.getInstance().hasChatRoom(postId)) {
            throw new ConflictException("거래나 채팅이 있는 게시글은 삭제할 수 없어요");
        }

        try (Connection conn = new JDBCUtil().getConnection()) {
            conn.setAutoCommit(false);

            try {
                safeZoneDAO.deletePostSafeZones(conn, postId);
                postImageDAO.deleteByPostId(conn, postId);

                if (postDAO.delete(conn, postId, writerId) != 1) {
                    throw new SQLException("게시글을 삭제하지 못했어요");
                }

                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void updateStatus(Long postId, String writerId, String status)
            throws SQLException, NotFoundException, ForbiddenException, BadRequestException {

        checkWriter(postId, writerId);

        if (!"ON_SALE".equals(status) && !"SOLD_OUT".equals(status)) {
            throw new BadRequestException("판매 상태가 올바르지 않아요");
        }

        if (postDAO.updateStatus(postId, writerId, status) != 1) {
            throw new SQLException("판매 상태를 변경하지 못했어요");
        }
    }

    private void validatePost(Post post) throws SQLException, BadRequestException {

        if (post == null) {
            throw new BadRequestException("게시글 정보가 없어요");
        }

        if (post.getTitle() == null || post.getTitle().isBlank()) {
            throw new BadRequestException("제목을 입력해 주세요");
        }

        if (post.getSubject() == null || post.getSubject().isBlank()) {
            throw new BadRequestException("과목명을 입력해 주세요");
        }

        if (post.getDescription() == null || post.getDescription().isBlank()) {
            throw new BadRequestException("설명을 입력해 주세요");
        }

        if (post.getPrice() == null || post.getPrice() < 0) {
            throw new BadRequestException("가격이 올바르지 않아요");
        }

        if (post.getCategoryId() == null || categoryDAO.findById(post.getCategoryId()) == null) {
            throw new BadRequestException("카테고리 정보가 올바르지 않아요");
        }

        // 거래 장소는 한 곳만: 등록할 때는 필수, 수정할 때 보내지 않으면(null) 기존 장소 유지
        if (post.getSafeZoneIds() != null && post.getSafeZoneIds().size() != 1) {
            throw new BadRequestException("거래 장소를 한 곳 선택해 주세요");
        }

        if (post.getSafeZoneIds() != null) {
            for (Long safeZoneId : post.getSafeZoneIds()) {
                if (safeZoneId == null
                        || safeZoneDAO.isSchoolSafeZone(safeZoneId, post.getWriterId()) == false) {
                    throw new BadRequestException("거래 장소 정보가 올바르지 않아요");
                }
            }
        }

        if (post.getImages() == null
                || post.getImages().isEmpty()
                || post.getImages().size() > MAX_PHOTO_COUNT) {
            throw new BadRequestException("사진은 1~10장 올려 주세요");
        }

        for (PostImage image : post.getImages()) {
            if (image == null || image.getUrl() == null || image.getUrl().isBlank()) {
                throw new BadRequestException("사진 정보가 올바르지 않아요");
            }
        }
    }

    private void checkWriter(Long postId, String writerId)
            throws SQLException, NotFoundException, ForbiddenException {

        Post post = postDAO.findById(postId);

        if (post == null) {
            throw new NotFoundException("게시글을 찾을 수 없어요");
        }

        if (writerId == null || !writerId.equals(post.getWriterId())) {
            throw new ForbiddenException("본인의 게시글만 변경할 수 있어요");
        }
    }
}
