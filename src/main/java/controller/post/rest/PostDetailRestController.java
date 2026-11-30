package controller.post.rest;

import controller.Controller;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.exception.MethodNotAllowedException;

public class PostDetailRestController implements Controller {
    private final ViewPostRestController viewController = new ViewPostRestController();

    private final UpdatePostRestController updateController = new UpdatePostRestController();

    private final DeletePostRestController deleteController = new DeletePostRestController();

    @Override
    public String execute(HttpServletRequest request, HttpServletResponse response)
            throws Exception {

        if (request.getMethod().equals("GET")) {
            return viewController.execute(request, response);
        }

        if (request.getMethod().equals("PUT")) {
            return updateController.execute(request, response);
        }

        if (request.getMethod().equals("DELETE")) {
            return deleteController.execute(request, response);
        }

        throw new MethodNotAllowedException("지원하지 않는 요청이에요");
    }
}
