package controller.post.rest;

import controller.Controller;
import controller.JsonUtils;
import controller.UserSessionUtils;
import domain.Post;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.PostManager;
import service.exception.MethodNotAllowedException;

public class ViewPostRestController implements Controller {
    @Override
    public String execute(HttpServletRequest request, HttpServletResponse response)
            throws Exception {

        if (request.getMethod().equals("GET")) {
            String postId = (String) request.getAttribute("postId");

            String userId = UserSessionUtils.getCurrentUserId(request);
            Post post = PostManager.getInstance().findPost(JsonUtils.parseId(postId), userId);

            request.setAttribute("result", PostResponse.toMap(request, post));
            return null;
        }

        throw new MethodNotAllowedException("지원하지 않는 요청이에요");
    }
}
