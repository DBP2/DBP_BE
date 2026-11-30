package controller.post.rest;

import controller.FileUploadUtils;
import controller.JsonUtils;
import domain.Post;
import domain.PostImage;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PostResponse {

    public static Map<String, Object> toMap(HttpServletRequest request, Post post) {
        List<String> images = new ArrayList<String>();

        if (post.getImages() != null) {
            for (PostImage image : post.getImages()) {
                images.add(FileUploadUtils.toUrl(request, image.getUrl()));
            }
        }

        Map<String, Object> map = new LinkedHashMap<String, Object>();

        map.put("id", JsonUtils.toId(post.getPostId()));
        map.put("writerId", post.getWriterId());
        map.put("categoryId", JsonUtils.toId(post.getCategoryId()));
        map.put("title", post.getTitle());
        map.put("subject", post.getSubject());
        map.put("description", post.getDescription());
        map.put("price", post.getPrice());
        map.put("available", post.getAvailable());
        map.put("availableTime", post.getAvailableTime());
        map.put("status", post.getStatus());
        map.put("viewCount", post.getViewCount());
        map.put("favoriteCount", post.getFavoriteCount());
        map.put("createdAt", JsonUtils.formatDateTime(post.getCreatedAt()));
        map.put("images", images);

        return map;
    }
}
