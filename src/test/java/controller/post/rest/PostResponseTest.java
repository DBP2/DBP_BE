package controller.post.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import domain.Post;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PostResponseTest {

    private Post createPost() {
        Post post = new Post();

        post.setPostId(1L);
        post.setWriterId("testuser");
        post.setCategoryId(4L);
        post.setTitle("데이터베이스 교재");
        post.setSubject("데이터베이스");
        post.setDescription("교재 판매 테스트");
        post.setPrice(2000);
        post.setAvailableTime("평일 오후 3시 이후");
        post.setStatus("ON_SALE");
        post.setViewCount(0);
        post.setFavoriteCount(0);
        post.setCreatedAt(LocalDateTime.of(2026, 11, 29, 10, 0));

        return post;
    }

    @Test
    void postResponseContainsPostInformation() {
        Post post = createPost();

        Map<String, Object> map = PostResponse.toMap(null, post);

        assertEquals("1", map.get("id"));
        assertEquals("testuser", map.get("writerId"));
        assertEquals("4", map.get("categoryId"));
        assertEquals("데이터베이스 교재", map.get("title"));
        assertEquals("데이터베이스", map.get("subject"));
        assertEquals("교재 판매 테스트", map.get("description"));
        assertEquals(2000, map.get("price"));
        assertNull(map.get("available"));
        assertEquals("평일 오후 3시 이후", map.get("availableTime"));
        assertEquals("ON_SALE", map.get("status"));
        assertEquals(0, map.get("viewCount"));
        assertEquals(0, map.get("favoriteCount"));
        assertEquals(List.of(), map.get("images"));
        assertEquals(14, map.size());
    }

    @Test
    void postResponseContainsSoldOutStatus() {
        Post post = createPost();
        post.setStatus("SOLD_OUT");

        Map<String, Object> map = PostResponse.toMap(null, post);

        assertEquals("SOLD_OUT", map.get("status"));
    }

    @Test
    void postResponseContainsUpdatedPrice() {
        Post post = createPost();
        post.setPrice(5000);

        Map<String, Object> map = PostResponse.toMap(null, post);

        assertEquals(5000, map.get("price"));
    }
}
