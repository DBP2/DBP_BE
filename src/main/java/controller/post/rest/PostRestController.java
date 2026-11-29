package controller.post.rest;

import controller.Controller;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.exception.MethodNotAllowedException;

public class PostRestController implements Controller {
    private final ListPostRestController listController = new ListPostRestController();

    private final CreatePostRestController createController = new CreatePostRestController();

    @Override
    public String execute(HttpServletRequest request, HttpServletResponse response)
            throws Exception {

        if (request.getMethod().equals("GET")) {
            return listController.execute(request, response);
        }

        if (request.getMethod().equals("POST")) {
            return createController.execute(request, response);
        }

        throw new MethodNotAllowedException("지원하지 않는 요청이에요");
    }
}
