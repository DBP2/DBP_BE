package controller.post.rest;

import controller.Controller;
import controller.UserSessionUtils;
import domain.Post;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import service.PostManager;
import service.exception.BadRequestException;
import service.exception.MethodNotAllowedException;

public class ListPostRestController implements Controller {
    @Override
    public String execute(HttpServletRequest request, HttpServletResponse response)
            throws Exception {

        if (request.getMethod().equals("GET")) {
            String keyword = request.getParameter("keyword");
            String classification = request.getParameter("classification");
            String college = request.getParameter("college");
            Integer minPrice = parsePrice(request.getParameter("minPrice"));
            Integer maxPrice = parsePrice(request.getParameter("maxPrice"));
            String sort = request.getParameter("sort");

            String userId = UserSessionUtils.getCurrentUserId(request);
            PostManager postMan = PostManager.getInstance();
            List<Post> postList;

            if (keyword == null
                    && classification == null
                    && college == null
                    && minPrice == null
                    && maxPrice == null
                    && sort == null) {
                postList = postMan.findPostList(userId);
            } else {
                postList =
                        postMan.searchPosts(
                                keyword, classification, college, minPrice, maxPrice, sort, userId);
            }

            List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();

            for (Post post : postList) {
                result.add(PostResponse.toMap(request, post));
            }

            request.setAttribute("result", result);
            return null;
        }

        throw new MethodNotAllowedException("지원하지 않는 요청이에요");
    }

    private Integer parsePrice(String value) throws BadRequestException {
        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            throw new BadRequestException("가격이 올바르지 않아요");
        }
    }
}
