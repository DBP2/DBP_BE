package controller.post.rest;

import controller.Controller;
import controller.JsonUtils;
import controller.UserSessionUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import service.PostManager;
import service.exception.MethodNotAllowedException;

public class DeletePostRestController implements Controller {
    private static final Logger log = LoggerFactory.getLogger(DeletePostRestController.class);

    @Override
    public String execute(HttpServletRequest request, HttpServletResponse response)
            throws Exception {

        if (request.getMethod().equals("DELETE")) {
            String postId = (String) request.getAttribute("postId");
            String userId = UserSessionUtils.getCurrentUserId(request);

            PostManager.getInstance().deletePost(JsonUtils.parseId(postId), userId);

            log.debug("Delete Post : {}", postId);

            request.setAttribute("status", HttpServletResponse.SC_NO_CONTENT);
            return null;
        }

        throw new MethodNotAllowedException("지원하지 않는 요청이에요");
    }
}
