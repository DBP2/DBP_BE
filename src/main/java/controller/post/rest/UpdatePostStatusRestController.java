package controller.post.rest;

import controller.Controller;
import controller.JsonUtils;
import controller.UserSessionUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import service.PostManager;
import service.exception.MethodNotAllowedException;

public class UpdatePostStatusRestController implements Controller {
    private static final Logger log = LoggerFactory.getLogger(UpdatePostStatusRestController.class);

    @Override
    public String execute(HttpServletRequest request, HttpServletResponse response)
            throws Exception {

        if (request.getMethod().equals("PATCH")) {
            String postId = (String) request.getAttribute("postId");
            String userId = UserSessionUtils.getCurrentUserId(request);
            Map<?, ?> body = JsonUtils.readBody(request, Map.class);
            String status = body.get("status") instanceof String value ? value : null;

            PostManager.getInstance().updateStatus(JsonUtils.parseId(postId), userId, status);

            log.debug("Update Post Status : {}", postId);

            Map<String, Object> result = new LinkedHashMap<String, Object>();
            result.put("id", JsonUtils.toId(JsonUtils.parseId(postId)));
            result.put("status", status);

            request.setAttribute("result", result);
            return null;
        }

        throw new MethodNotAllowedException("지원하지 않는 요청이에요");
    }
}
